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
    
    // Get Y values
    double[] yValues = getYValues(intervalDataset, series, item);
    if (yValues == null || Double.isNaN(yValues[0]) || Double.isNaN(yValues[1])) {
        return;
    }
    
    // Check Y range intersection
    if (!isRangeValid(rangeAxis, yValues[0], yValues[1])) {
        return;
    }

    // Translate Y values
    double[] translatedY = translateYValues(rangeAxis, dataArea, plot, yValues);
    double bottom = Math.min(translatedY[0], translatedY[1]);
    double top = Math.max(translatedY[0], translatedY[1]);

    // Get X values
    double[] xValues = getXValues(intervalDataset, series, item);
    if (xValues == null || Double.isNaN(xValues[0]) || Double.isNaN(xValues[1])) {
        return;
    }
    
    // Check X range intersection
    if (!isDomainValid(domainAxis, xValues[0], xValues[1])) {
        return;
    }

    // Apply bar alignment factor
    double[] adjustedX = adjustXValues(intervalDataset, series, item, xValues);

    // Translate X values
    double[] translatedX = translateXValues(domainAxis, dataArea, plot, adjustedX);
    double translatedWidth = Math.max(1, Math.abs(translatedX[1] - translatedX[0]));
    double left = Math.min(translatedX[0], translatedX[1]);

    // Apply margin
    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        translatedWidth = translatedWidth - cut;
        left = left + cut / 2;
    }

    // Create bar rectangle
    Rectangle2D bar = createBarRectangle(plot.getOrientation(), dataArea, 
                                       left, bottom, top, translatedWidth);

    if (bar == null) {
        return;
    }

    // Determine bar base edge
    RectangleEdge barBase = determineBarBaseEdge(plot.getOrientation(), 
                                               yValues[1], rangeAxis.isInverted());

    // Paint bar
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, series, item, bar, barBase,
                                      !this.useYInterval);
    }
    this.barPainter.paintBar(g2, this, series, item, bar, barBase);

    // Draw item label
    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar,
                      yValues[1] < 0.0);
    }

    // Update crosshair values
    updateCrosshair(dataset, domainAxis, rangeAxis, plot, crosshairState,
                   xValues, yValues, series, item, dataArea);

    // Add entity
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, bar, dataset, series, item, 0.0, 0.0);
    }
}

private double[] getYValues(IntervalXYDataset dataset, int series, int item) {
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

private boolean isRangeValid(ValueAxis rangeAxis, double value0, double value1) {
    if (value0 <= value1) {
        return rangeAxis.getRange().intersects(value0, value1);
    } else {
        return rangeAxis.getRange().intersects(value1, value0);
    }
}

private double[] translateYValues(ValueAxis rangeAxis, Rectangle2D dataArea, 
                                  XYPlot plot, double[] yValues) {
    double translatedValue0 = rangeAxis.valueToJava2D(yValues[0], dataArea,
            plot.getRangeAxisEdge());
    double translatedValue1 = rangeAxis.valueToJava2D(yValues[1], dataArea,
            plot.getRangeAxisEdge());
    return new double[]{translatedValue0, translatedValue1};
}

private double[] getXValues(IntervalXYDataset dataset, int series, int item) {
    double startX = dataset.getStartXValue(series, item);
    double endX = dataset.getEndXValue(series, item);
    return new double[]{startX, endX};
}

private boolean isDomainValid(ValueAxis domainAxis, double startX, double endX) {
    if (startX <= endX) {
        return domainAxis.getRange().intersects(startX, endX);
    } else {
        return domainAxis.getRange().intersects(endX, startX);
    }
}

private double[] adjustXValues(IntervalXYDataset dataset, int series, int item, 
                              double[] xValues) {
    double startX = xValues[0];
    double endX = xValues[1];
    
    if (this.barAlignmentFactor >= 0.0 && this.barAlignmentFactor <= 1.0) {
        double x = dataset.getXValue(series, item);
        double interval = endX - startX;
        startX = x - interval * this.barAlignmentFactor;
        endX = startX + interval;
    }
    return new double[]{startX, endX};
}

private double[] translateXValues(ValueAxis domainAxis, Rectangle2D dataArea, 
                                  XYPlot plot, double[] xValues) {
    RectangleEdge location = plot.getDomainAxisEdge();
    double translatedStartX = domainAxis.valueToJava2D(xValues[0], dataArea, location);
    double translatedEndX = domainAxis.valueToJava2D(xValues[1], dataArea, location);
    return new double[]{translatedStartX, translatedEndX};
}

private Rectangle2D createBarRectangle(PlotOrientation orientation, 
                                      Rectangle2D dataArea, double left, 
                                      double bottom, double top, double width) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        bottom = Math.max(bottom, dataArea.getMinX());
        top = Math.min(top, dataArea.getMaxX());
        return new Rectangle2D.Double(bottom, left, top - bottom, width);
    } else if (orientation == PlotOrientation.VERTICAL) {
        bottom = Math.max(bottom, dataArea.getMinY());
        top = Math.min(top, dataArea.getMaxY());
        return new Rectangle2D.Double(left, bottom, width, top - bottom);
    }
    return null;
}

private RectangleEdge determineBarBaseEdge(PlotOrientation orientation, 
                                          double yValue, boolean inverted) {
    boolean positive = (yValue > 0.0);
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

private void updateCrosshair(XYDataset dataset, ValueAxis domainAxis, 
                            ValueAxis rangeAxis, XYPlot plot, 
                            CrosshairState crosshairState, double[] xValues, 
                            double[] yValues, int series, int item, 
                            Rectangle2D dataArea) {
    double x1 = (xValues[0] + xValues[1]) / 2.0;
    double y1 = dataset.getYValue(series, item);
    RectangleEdge location = plot.getDomainAxisEdge();
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, location);
    double transY1 = rangeAxis.valueToJava2D(y1, dataArea, plot.getRangeAxisEdge());
    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, x1, y1, domainAxisIndex,
                         rangeAxisIndex, transX1, transY1, plot.getOrientation());
}