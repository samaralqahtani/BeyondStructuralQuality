public void drawItem(Graphics2D g2,
                     XYItemRendererState state,
                     Rectangle2D dataArea,
                     PlotRenderingInfo info,
                     XYPlot plot,
                     ValueAxis domainAxis,
                     ValueAxis rangeAxis,
                     XYDataset dataset,
                     int series,
                     int item,
                     CrosshairState crosshairState,
                     int pass) {

    if (!getItemVisible(series, item)) {
        return;
    }

    IntervalXYDataset intervalDataset = (IntervalXYDataset) dataset;
    
    // Calculate Y values
    double[] yValues = calculateYValues(intervalDataset, series, item);
    if (yValues == null) {
        return;
    }
    double value0 = yValues[0];
    double value1 = yValues[1];

    // Check Y range intersection
    if (!isRangeValid(rangeAxis, value0, value1)) {
        return;
    }

    // Transform Y values to Java2D coordinates
    double translatedValue0 = rangeAxis.valueToJava2D(value0, dataArea, plot.getRangeAxisEdge());
    double translatedValue1 = rangeAxis.valueToJava2D(value1, dataArea, plot.getRangeAxisEdge());
    double bottom = Math.min(translatedValue0, translatedValue1);
    double top = Math.max(translatedValue0, translatedValue1);

    // Calculate X values
    double[] xValues = calculateXValues(intervalDataset, series, item);
    if (xValues == null) {
        return;
    }
    double startX = xValues[0];
    double endX = xValues[1];

    // Check X range intersection
    if (!isDomainValid(domainAxis, startX, endX)) {
        return;
    }

    // Apply bar alignment factor if needed
    double[] alignedX = applyBarAlignment(startX, endX, intervalDataset, series, item);
    startX = alignedX[0];
    endX = alignedX[1];

    // Transform X values to Java2D coordinates
    RectangleEdge location = plot.getDomainAxisEdge();
    double translatedStartX = domainAxis.valueToJava2D(startX, dataArea, location);
    double translatedEndX = domainAxis.valueToJava2D(endX, dataArea, location);

    // Calculate bar dimensions
    double translatedWidth = Math.max(1, Math.abs(translatedEndX - translatedStartX));
    double left = Math.min(translatedStartX, translatedEndX);
    
    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        translatedWidth = translatedWidth - cut;
        left = left + cut / 2;
    }

    // Create the bar rectangle
    Rectangle2D bar = createBarRectangle(plot.getOrientation(), dataArea, bottom, top, left, translatedWidth);

    // Determine bar base edge
    RectangleEdge barBase = determineBarBase(plot.getOrientation(), value1, rangeAxis.isInverted());

    // Paint the bar
    paintBar(g2, series, item, bar, barBase);

    // Draw item label if visible
    drawItemLabelIfVisible(g2, series, item, dataset, plot, bar, value1);

    // Update crosshair values
    updateCrosshair(crosshairState, intervalDataset, domainAxis, rangeAxis, 
                   dataArea, plot, series, item);

    // Add entity if needed
    addEntityIfRequired(state, bar, dataset, series, item);
}

private double[] calculateYValues(IntervalXYDataset dataset, int series, int item) {
    double value0, value1;
    if (this.useYInterval) {
        value0 = dataset.getStartYValue(series, item);
        value1 = dataset.getEndYValue(series, item);
    } else {
        value0 = this.base;
        value1 = dataset.getYValue(series, item);
    }
    
    if (Double.isNaN(value0) || Double.isNaN(value1)) {
        return null;
    }
    
    return new double[]{value0, value1};
}

private boolean isRangeValid(ValueAxis rangeAxis, double value0, double value1) {
    if (value0 <= value1) {
        return rangeAxis.getRange().intersects(value0, value1);
    } else {
        return rangeAxis.getRange().intersects(value1, value0);
    }
}

private double[] calculateXValues(IntervalXYDataset dataset, int series, int item) {
    double startX = dataset.getStartXValue(series, item);
    if (Double.isNaN(startX)) {
        return null;
    }
    
    double endX = dataset.getEndXValue(series, item);
    if (Double.isNaN(endX)) {
        return null;
    }
    
    return new double[]{startX, endX};
}

private boolean isDomainValid(ValueAxis domainAxis, double startX, double endX) {
    if (startX <= endX) {
        return domainAxis.getRange().intersects(startX, endX);
    } else {
        return domainAxis.getRange().intersects(endX, startX);
    }
}

private double[] applyBarAlignment(double startX, double endX, 
                                  IntervalXYDataset dataset, int series, int item) {
    if (this.barAlignmentFactor >= 0.0 && this.barAlignmentFactor <= 1.0) {
        double x = dataset.getXValue(series, item);
        double interval = endX - startX;
        startX = x - interval * this.barAlignmentFactor;
        endX = startX + interval;
    }
    return new double[]{startX, endX};
}

private Rectangle2D createBarRectangle(PlotOrientation orientation, 
                                      Rectangle2D dataArea, 
                                      double bottom, double top, 
                                      double left, double width) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        bottom = Math.max(bottom, dataArea.getMinX());
        top = Math.min(top, dataArea.getMaxX());
        return new Rectangle2D.Double(bottom, left, top - bottom, width);
    } else {
        bottom = Math.max(bottom, dataArea.getMinY());
        top = Math.min(top, dataArea.getMaxY());
        return new Rectangle2D.Double(left, bottom, width, top - bottom);
    }
}

private RectangleEdge determineBarBase(PlotOrientation orientation, 
                                      double value1, boolean inverted) {
    boolean positive = (value1 > 0.0);
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        if (positive && inverted || !positive && !inverted) {
            return RectangleEdge.RIGHT;
        } else {
            return RectangleEdge.LEFT;
        }
    } else {
        if (positive && !inverted || !positive && inverted) {
            return RectangleEdge.BOTTOM;
        } else {
            return RectangleEdge.TOP;
        }
    }
}

private void paintBar(Graphics2D g2, int series, int item, 
                     Rectangle2D bar, RectangleEdge barBase) {
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, series, item, bar, barBase,
            !this.useYInterval);
    }
    this.barPainter.paintBar(g2, this, series, item, bar, barBase);
}

private void drawItemLabelIfVisible(Graphics2D g2, int series, int item,
                                   XYDataset dataset, XYPlot plot,
                                   Rectangle2D bar, double value1) {
    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar, value1 < 0.0);
    }
}

private void updateCrosshair(CrosshairState crosshairState,
                            IntervalXYDataset dataset,
                            ValueAxis domainAxis,
                            ValueAxis rangeAxis,
                            Rectangle2D dataArea,
                            XYPlot plot,
                            int series, int item) {
    double startX = dataset.getStartXValue(series, item);
    double endX = dataset.getEndXValue(series, item);
    double x1 = (startX + endX) / 2.0;
    double y1 = dataset.getYValue(series, item);
    
    RectangleEdge location = plot.getDomainAxisEdge();
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, location);
    double transY1 = rangeAxis.valueToJava2D(y1, dataArea, plot.getRangeAxisEdge());
    
    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    
    updateCrosshairValues(crosshairState, x1, y1, domainAxisIndex,
            rangeAxisIndex, transX1, transY1, plot.getOrientation());
}

private void addEntityIfRequired(XYItemRendererState state, 
                               Rectangle2D bar,
                               XYDataset dataset,
                               int series, int item) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, bar, dataset, series, item, 0.0, 0.0);
    }
}