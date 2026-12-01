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
    if (yValues == null || !isValidRange(rangeAxis, yValues[0], yValues[1])) {
        return;
    }
    
    // Translate Y values to Java2D coordinates
    double[] translatedY = translateYValues(rangeAxis, dataArea, yValues);
    double bottom = Math.min(translatedY[0], translatedY[1]);
    double top = Math.max(translatedY[0], translatedY[1]);

    // Calculate X values
    double[] xValues = calculateXValues(intervalDataset, series, item);
    if (xValues == null || !isValidDomain(domainAxis, xValues[0], xValues[1])) {
        return;
    }

    // Apply bar alignment factor if needed
    xValues = adjustForBarAlignment(intervalDataset, series, item, xValues);

    // Translate X values to Java2D coordinates
    double[] translatedX = translateXValues(domainAxis, dataArea, plot, xValues);
    double translatedWidth = Math.max(1, Math.abs(translatedX[1] - translatedX[0]));
    double left = Math.min(translatedX[0], translatedX[1]);

    // Apply margin
    double[] marginAdjusted = applyMargin(translatedWidth, left);
    left = marginAdjusted[0];
    translatedWidth = marginAdjusted[1];

    // Create bar rectangle
    Rectangle2D bar = createBarRectangle(plot.getOrientation(), dataArea, 
                                         left, bottom, top, translatedWidth);

    // Draw the bar
    drawBar(g2, series, item, bar, rangeAxis, plot, yValues[1]);

    // Handle labels
    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar, yValues[1] < 0.0);
    }

    // Update crosshair
    updateCrosshair(crosshairState, plot, domainAxis, rangeAxis, 
                    intervalDataset, dataset, series, item, dataArea, 
                    xValues[0], xValues[1]);

    // Add entity
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, bar, dataset, series, item, 0.0, 0.0);
    }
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

private boolean isValidRange(ValueAxis rangeAxis, double value0, double value1) {
    if (value0 <= value1) {
        return rangeAxis.getRange().intersects(value0, value1);
    } else {
        return rangeAxis.getRange().intersects(value1, value0);
    }
}

private double[] translateYValues(ValueAxis rangeAxis, Rectangle2D dataArea, double[] yValues) {
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();
    double translatedValue0 = rangeAxis.valueToJava2D(yValues[0], dataArea, rangeEdge);
    double translatedValue1 = rangeAxis.valueToJava2D(yValues[1], dataArea, rangeEdge);
    return new double[]{translatedValue0, translatedValue1};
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

private boolean isValidDomain(ValueAxis domainAxis, double startX, double endX) {
    if (startX <= endX) {
        return domainAxis.getRange().intersects(startX, endX);
    } else {
        return domainAxis.getRange().intersects(endX, startX);
    }
}

private double[] adjustForBarAlignment(IntervalXYDataset dataset, int series, 
                                      int item, double[] xValues) {
    if (this.barAlignmentFactor >= 0.0 && this.barAlignmentFactor <= 1.0) {
        double x = dataset.getXValue(series, item);
        double interval = xValues[1] - xValues[0];
        xValues[0] = x - interval * this.barAlignmentFactor;
        xValues[1] = xValues[0] + interval;
    }
    return xValues;
}

private double[] translateXValues(ValueAxis domainAxis, Rectangle2D dataArea, 
                                 XYPlot plot, double[] xValues) {
    RectangleEdge location = plot.getDomainAxisEdge();
    double translatedStartX = domainAxis.valueToJava2D(xValues[0], dataArea, location);
    double translatedEndX = domainAxis.valueToJava2D(xValues[1], dataArea, location);
    return new double[]{translatedStartX, translatedEndX};
}

private double[] applyMargin(double translatedWidth, double left) {
    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        translatedWidth = translatedWidth - cut;
        left = left + cut / 2;
    }
    return new double[]{left, translatedWidth};
}

private Rectangle2D createBarRectangle(PlotOrientation orientation, 
                                      Rectangle2D dataArea, double left, 
                                      double bottom, double top, double width) {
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
                    ValueAxis rangeAxis, XYPlot plot, double yValue) {
    boolean positive = (yValue > 0.0);
    boolean inverted = rangeAxis.isInverted();
    RectangleEdge barBase = determineBarBase(plot.getOrientation(), positive, inverted);
    
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, series, item, bar, barBase,
            !this.useYInterval);
    }
    this.barPainter.paintBar(g2, this, series, item, bar, barBase);
}

private RectangleEdge determineBarBase(PlotOrientation orientation, 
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

private void updateCrosshair(CrosshairState crosshairState, XYPlot plot, 
                            ValueAxis domainAxis, ValueAxis rangeAxis,
                            IntervalXYDataset intervalDataset, XYDataset dataset,
                            int series, int item, Rectangle2D dataArea,
                            double startX, double endX) {
    double x1 = (startX + endX) / 2.0;
    double y1 = dataset.getYValue(series, item);
    RectangleEdge domainAxisEdge = plot.getDomainAxisEdge();
    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, domainAxisEdge);
    double transY1 = rangeAxis.valueToJava2D(y1, dataArea, rangeAxisEdge);
    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, x1, y1, domainAxisIndex,
            rangeAxisIndex, transX1, transY1, plot.getOrientation());
}