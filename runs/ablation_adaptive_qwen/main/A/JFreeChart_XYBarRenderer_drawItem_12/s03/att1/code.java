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

    if (!shouldDrawItem(dataset, series, item, rangeAxis, domainAxis)) {
        return;
    }

    IntervalXYDataset intervalDataset = (IntervalXYDataset) dataset;
    
    // Calculate Y values
    double[] yValues = calculateYValues(intervalDataset, series, item);
    double value0 = yValues[0];
    double value1 = yValues[1];
    
    if (!isValidRange(rangeAxis, value0, value1)) {
        return;
    }

    // Translate Y coordinates
    double translatedValue0 = rangeAxis.valueToJava2D(value0, dataArea, plot.getRangeAxisEdge());
    double translatedValue1 = rangeAxis.valueToJava2D(value1, dataArea, plot.getRangeAxisEdge());
    double bottom = Math.min(translatedValue0, translatedValue1);
    double top = Math.max(translatedValue0, translatedValue1);

    // Calculate X values
    double[] xValues = calculateXValues(intervalDataset, series, item);
    double startX = xValues[0];
    double endX = xValues[1];
    
    if (!isValidDomain(domainAxis, startX, endX)) {
        return;
    }

    // Apply bar alignment
    double[] alignedX = applyBarAlignment(intervalDataset, series, item, startX, endX);
    startX = alignedX[0];
    endX = alignedX[1];

    // Translate X coordinates
    RectangleEdge location = plot.getDomainAxisEdge();
    double translatedStartX = domainAxis.valueToJava2D(startX, dataArea, location);
    double translatedEndX = domainAxis.valueToJava2D(endX, dataArea, location);
    double translatedWidth = Math.max(1, Math.abs(translatedEndX - translatedStartX));
    double left = Math.min(translatedStartX, translatedEndX);

    // Apply margin
    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        translatedWidth = translatedWidth - cut;
        left = left + cut / 2;
    }

    // Create bar rectangle
    Rectangle2D bar = createBarRectangle(plot, dataArea, bottom, top, left, translatedWidth);

    // Draw bar
    RectangleEdge barBase = determineBarBase(plot, rangeAxis, value1);
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, series, item, bar, barBase, !this.useYInterval);
    }
    this.barPainter.paintBar(g2, this, series, item, bar, barBase);

    // Draw label
    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar, value1 < 0.0);
    }

    // Update crosshair
    updateCrosshair(dataset, series, item, domainAxis, rangeAxis, plot, crosshairState, 
                   startX, endX, location, dataArea);

    // Add entity
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, bar, dataset, series, item, 0.0, 0.0);
    }
}

private boolean shouldDrawItem(XYDataset dataset, int series, int item, 
                               ValueAxis rangeAxis, ValueAxis domainAxis) {
    if (!getItemVisible(series, item)) {
        return false;
    }
    
    IntervalXYDataset intervalDataset = (IntervalXYDataset) dataset;
    
    // Check start X value
    double startX = intervalDataset.getStartXValue(series, item);
    if (Double.isNaN(startX)) {
        return false;
    }
    
    // Check end X value
    double endX = intervalDataset.getEndXValue(series, item);
    if (Double.isNaN(endX)) {
        return false;
    }
    
    return true;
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
    return new double[]{value0, value1};
}

private boolean isValidRange(ValueAxis rangeAxis, double value0, double value1) {
    if (Double.isNaN(value0) || Double.isNaN(value1)) {
        return false;
    }
    
    if (value0 <= value1) {
        return rangeAxis.getRange().intersects(value0, value1);
    } else {
        return rangeAxis.getRange().intersects(value1, value0);
    }
}

private double[] calculateXValues(IntervalXYDataset dataset, int series, int item) {
    double startX = dataset.getStartXValue(series, item);
    double endX = dataset.getEndXValue(series, item);
    return new double[]{startX, endX};
}

private boolean isValidDomain(ValueAxis domainAxis, double startX, double endX) {
    if (Double.isNaN(startX) || Double.isNaN(endX)) {
        return false;
    }
    
    if (startX <= endX) {
        return domainAxis.getRange().intersects(startX, endX);
    } else {
        return domainAxis.getRange().intersects(endX, startX);
    }
}

private double[] applyBarAlignment(IntervalXYDataset dataset, int series, int item, 
                                  double startX, double endX) {
    if (this.barAlignmentFactor >= 0.0 && this.barAlignmentFactor <= 1.0) {
        double x = dataset.getXValue(series, item);
        double interval = endX - startX;
        startX = x - interval * this.barAlignmentFactor;
        endX = startX + interval;
    }
    return new double[]{startX, endX};
}

private Rectangle2D createBarRectangle(XYPlot plot, Rectangle2D dataArea, 
                                      double bottom, double top, double left, double width) {
    PlotOrientation orientation = plot.getOrientation();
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

private RectangleEdge determineBarBase(XYPlot plot, ValueAxis rangeAxis, double value1) {
    boolean positive = (value1 > 0.0);
    boolean inverted = rangeAxis.isInverted();
    PlotOrientation orientation = plot.getOrientation();
    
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

private void updateCrosshair(XYDataset dataset, int series, int item,
                            ValueAxis domainAxis, ValueAxis rangeAxis, 
                            XYPlot plot, CrosshairState crosshairState,
                            double startX, double endX, RectangleEdge location,
                            Rectangle2D dataArea) {
    double x1 = (startX + endX) / 2.0;
    double y1 = dataset.getYValue(series, item);
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, location);
    double transY1 = rangeAxis.valueToJava2D(y1, dataArea, plot.getRangeAxisEdge());
    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, x1, y1, domainAxisIndex,
            rangeAxisIndex, transX1, transY1, plot.getOrientation());
}