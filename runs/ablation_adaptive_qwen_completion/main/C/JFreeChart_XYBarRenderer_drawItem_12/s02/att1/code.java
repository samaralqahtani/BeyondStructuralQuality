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
    if (!isYRangeValid(rangeAxis, value0, value1)) {
        return;
    }

    double translatedValue0 = rangeAxis.valueToJava2D(value0, dataArea,
            plot.getRangeAxisEdge());
    double translatedValue1 = rangeAxis.valueToJava2D(value1, dataArea,
            plot.getRangeAxisEdge());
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
    if (!isXRangeValid(domainAxis, startX, endX)) {
        return;
    }

    // Apply bar alignment factor
    applyBarAlignment(intervalDataset, series, item);

    // Translate X coordinates
    RectangleEdge location = plot.getDomainAxisEdge();
    double translatedStartX = domainAxis.valueToJava2D(startX, dataArea,
            location);
    double translatedEndX = domainAxis.valueToJava2D(endX, dataArea,
            location);

    double translatedWidth = Math.max(1, Math.abs(translatedEndX
            - translatedStartX));
    double left = Math.min(translatedStartX, translatedEndX);

    // Apply margin
    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        translatedWidth = translatedWidth - cut;
        left = left + cut / 2;
    }

    // Create bar rectangle
    Rectangle2D bar = createBarRectangle(plot, dataArea, bottom, top, left, 
            translatedWidth);

    // Paint bar
    paintBar(g2, plot, series, item, bar, value1);

    // Draw item label
    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar,
                value1 < 0.0);
    }

    // Update crosshair values
    updateCrosshair(point, plot, domainAxis, rangeAxis, crosshairState, 
            dataset, series, item, startX, endX, location, dataArea);

    // Add entity
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, bar, dataset, series, item, 0.0, 0.0);
    }
}

private double[] calculateYValues(IntervalXYDataset intervalDataset, 
                                  int series, int item) {
    double value0, value1;
    if (this.useYInterval) {
        value0 = intervalDataset.getStartYValue(series, item);
        value1 = intervalDataset.getEndYValue(series, item);
    } else {
        value0 = this.base;
        value1 = intervalDataset.getYValue(series, item);
    }
    
    if (Double.isNaN(value0) || Double.isNaN(value1)) {
        return null;
    }
    
    return new double[]{value0, value1};
}

private boolean isYRangeValid(ValueAxis rangeAxis, double value0, double value1) {
    if (value0 <= value1) {
        return rangeAxis.getRange().intersects(value0, value1);
    } else {
        return rangeAxis.getRange().intersects(value1, value0);
    }
}

private double[] calculateXValues(IntervalXYDataset intervalDataset, 
                                   int series, int item) {
    double startX = intervalDataset.getStartXValue(series, item);
    if (Double.isNaN(startX)) {
        return null;
    }
    
    double endX = intervalDataset.getEndXValue(series, item);
    if (Double.isNaN(endX)) {
        return null;
    }
    
    return new double[]{startX, endX};
}

private boolean isXRangeValid(ValueAxis domainAxis, double startX, double endX) {
    if (startX <= endX) {
        return domainAxis.getRange().intersects(startX, endX);
    } else {
        return domainAxis.getRange().intersects(endX, startX);
    }
}

private void applyBarAlignment(IntervalXYDataset intervalDataset, 
                               int series, int item) {
    if (this.barAlignmentFactor >= 0.0 && this.barAlignmentFactor <= 1.0) {
        double x = intervalDataset.getXValue(series, item);
        double interval = endX - startX;
        startX = x - interval * this.barAlignmentFactor;
        endX = startX + interval;
    }
}

private Rectangle2D createBarRectangle(XYPlot plot, Rectangle2D dataArea,
                                        double bottom, double top, 
                                        double left, double translatedWidth) {
    PlotOrientation orientation = plot.getOrientation();
    if (orientation == PlotOrientation.HORIZONTAL) {
        bottom = Math.max(bottom, dataArea.getMinX());
        top = Math.min(top, dataArea.getMaxX());
        return new Rectangle2D.Double(bottom, left, top - bottom, translatedWidth);
    } else {
        bottom = Math.max(bottom, dataArea.getMinY());
        top = Math.min(top, dataArea.getMaxY());
        return new Rectangle2D.Double(left, bottom, translatedWidth, top - bottom);
    }
}

private void paintBar(Graphics2D g2, XYPlot plot, int series, int item,
                      Rectangle2D bar, double value1) {
    boolean positive = (value1 > 0.0);
    boolean inverted = plot.getRangeAxis().isInverted();
    RectangleEdge barBase = calculateBarBase(plot.getOrientation(), positive, inverted);
    
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, series, item, bar, barBase,
            !this.useYInterval);
    }
    this.barPainter.paintBar(g2, this, series, item, bar, barBase);
}

private RectangleEdge calculateBarBase(PlotOrientation orientation, 
                                       boolean positive, boolean inverted) {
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

private void updateCrosshair(Point2D point, XYPlot plot, ValueAxis domainAxis,
                             ValueAxis rangeAxis, CrosshairState crosshairState,
                             XYDataset dataset, int series, int item,
                             double startX, double endX, RectangleEdge location,
                             Rectangle2D dataArea) {
    double x1 = (startX + endX) / 2.0;
    double y1 = dataset.getYValue(series, item);
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, location);
    double transY1 = rangeAxis.valueToJava2D(y1, dataArea,
            plot.getRangeAxisEdge());
    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, x1, y1, domainAxisIndex,
            rangeAxisIndex, transX1, transY1, plot.getOrientation());
}