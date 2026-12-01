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

    if (!shouldDrawItem(series, item, dataset, rangeAxis, domainAxis)) {
        return;
    }

    IntervalXYDataset intervalDataset = (IntervalXYDataset) dataset;
    
    // Calculate Y values
    double[] yValues = calculateYValues(intervalDataset, series, item);
    double value0 = yValues[0];
    double value1 = yValues[1];
    
    // Translate Y coordinates
    double[] translatedY = translateYCoordinates(value0, value1, rangeAxis, dataArea, plot);
    double bottom = translatedY[0];
    double top = translatedY[1];

    // Calculate X values
    double[] xValues = calculateXValues(intervalDataset, series, item);
    double startX = xValues[0];
    double endX = xValues[1];
    
    // Apply bar alignment if needed
    if (shouldApplyBarAlignment()) {
        xValues = applyBarAlignment(intervalDataset, series, item, startX, endX);
        startX = xValues[0];
        endX = xValues[1];
    }

    // Translate X coordinates
    double[] translatedX = translateXCoordinates(startX, endX, domainAxis, dataArea, plot);
    double translatedWidth = Math.max(1, Math.abs(translatedX[1] - translatedX[0]));
    double left = Math.min(translatedX[0], translatedX[1]);
    
    // Apply margin
    double[] marginAdjusted = applyMargin(left, translatedWidth);
    left = marginAdjusted[0];
    translatedWidth = marginAdjusted[1];

    // Create bar rectangle
    Rectangle2D bar = createBarRectangle(left, bottom, translatedWidth, top, 
                                         dataArea, plot.getOrientation());

    // Draw bar
    drawBar(g2, series, item, bar, value1, rangeAxis, plot, dataset);

    // Handle labels
    if (isItemLabelVisible(series, item)) {
        drawItemLabel(g2, dataset, series, item, plot, 
                      getItemLabelGenerator(series, item), bar, value1 < 0.0);
    }

    // Update crosshair
    updateCrosshair(crosshairState, intervalDataset, series, item, 
                    domainAxis, rangeAxis, dataArea, plot, startX, endX);

    // Add entity
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, bar, dataset, series, item, 0.0, 0.0);
    }
}

private boolean shouldDrawItem(int series, int item, XYDataset dataset, 
                              ValueAxis rangeAxis, ValueAxis domainAxis) {
    if (!getItemVisible(series, item)) {
        return false;
    }
    
    IntervalXYDataset intervalDataset = (IntervalXYDataset) dataset;
    
    // Check Y values
    double value0, value1;
    if (this.useYInterval) {
        value0 = intervalDataset.getStartYValue(series, item);
        value1 = intervalDataset.getEndYValue(series, item);
    } else {
        value0 = this.base;
        value1 = intervalDataset.getYValue(series, item);
    }
    
    if (Double.isNaN(value0) || Double.isNaN(value1)) {
        return false;
    }
    
    if ((value0 <= value1 && !rangeAxis.getRange().intersects(value0, value1)) ||
        (value0 > value1 && !rangeAxis.getRange().intersects(value1, value0))) {
        return false;
    }
    
    // Check X values
    double startX = intervalDataset.getStartXValue(series, item);
    double endX = intervalDataset.getEndXValue(series, item);
    
    if (Double.isNaN(startX) || Double.isNaN(endX)) {
        return false;
    }
    
    if ((startX <= endX && !domainAxis.getRange().intersects(startX, endX)) ||
        (startX > endX && !domainAxis.getRange().intersects(endX, startX))) {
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

private double[] translateYCoordinates(double value0, double value1, 
                                     ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    double translatedValue0 = rangeAxis.valueToJava2D(value0, dataArea, plot.getRangeAxisEdge());
    double translatedValue1 = rangeAxis.valueToJava2D(value1, dataArea, plot.getRangeAxisEdge());
    double bottom = Math.min(translatedValue0, translatedValue1);
    double top = Math.max(translatedValue0, translatedValue1);
    return new double[]{bottom, top};
}

private double[] calculateXValues(IntervalXYDataset dataset, int series, int item) {
    double startX = dataset.getStartXValue(series, item);
    double endX = dataset.getEndXValue(series, item);
    return new double[]{startX, endX};
}

private boolean shouldApplyBarAlignment() {
    return this.barAlignmentFactor >= 0.0 && this.barAlignmentFactor <= 1.0;
}

private double[] applyBarAlignment(IntervalXYDataset dataset, int series, int item, 
                                  double startX, double endX) {
    double x = dataset.getXValue(series, item);
    double interval = endX - startX;
    startX = x - interval * this.barAlignmentFactor;
    endX = startX + interval;
    return new double[]{startX, endX};
}

private double[] translateXCoordinates(double startX, double endX, 
                                      ValueAxis domainAxis, Rectangle2D dataArea, XYPlot plot) {
    RectangleEdge location = plot.getDomainAxisEdge();
    double translatedStartX = domainAxis.valueToJava2D(startX, dataArea, location);
    double translatedEndX = domainAxis.valueToJava2D(endX, dataArea, location);
    return new double[]{translatedStartX, translatedEndX};
}

private double[] applyMargin(double left, double width) {
    if (getMargin() > 0.0) {
        double cut = width * getMargin();
        width = width - cut;
        left = left + cut / 2;
    }
    return new double[]{left, width};
}

private Rectangle2D createBarRectangle(double left, double bottom, double width, double top,
                                      Rectangle2D dataArea, PlotOrientation orientation) {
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

private void drawBar(Graphics2D g2, int series, int item, Rectangle2D bar, 
                     double value1, ValueAxis rangeAxis, XYPlot plot, XYDataset dataset) {
    boolean positive = (value1 > 0.0);
    boolean inverted = rangeAxis.isInverted();
    RectangleEdge barBase = determineBarBase(positive, inverted, plot.getOrientation());
    
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, series, item, bar, barBase, !this.useYInterval);
    }
    this.barPainter.paintBar(g2, this, series, item, bar, barBase);
}

private RectangleEdge determineBarBase(boolean positive, boolean inverted, 
                                       PlotOrientation orientation) {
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

private void updateCrosshair(CrosshairState crosshairState, IntervalXYDataset dataset,
                            int series, int item, ValueAxis domainAxis, ValueAxis rangeAxis,
                            Rectangle2D dataArea, XYPlot plot, double startX, double endX) {
    double x1 = (startX + endX) / 2.0;
    double y1 = dataset.getYValue(series, item);
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, plot.getDomainAxisEdge());
    double transY1 = rangeAxis.valueToJava2D(y1, dataArea, plot.getRangeAxisEdge());
    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, x1, y1, domainAxisIndex, rangeAxisIndex,
                          transX1, transY1, plot.getOrientation());
}