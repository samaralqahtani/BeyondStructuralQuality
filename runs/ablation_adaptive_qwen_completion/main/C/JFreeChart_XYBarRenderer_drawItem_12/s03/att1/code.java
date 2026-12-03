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
    
    // Calculate X values
    double[] xValues = calculateXValues(intervalDataset, series, item);
    if (xValues == null || !isValidDomain(domainAxis, xValues[0], xValues[1])) {
        return;
    }
    
    // Apply bar alignment if needed
    if (this.barAlignmentFactor >= 0.0 && this.barAlignmentFactor <= 1.0) {
        xValues = applyBarAlignment(intervalDataset, series, item, xValues);
    }

    // Translate coordinates to Java2D space
    double[] translatedY = translateYValues(rangeAxis, dataArea, plot, yValues);
    double[] translatedX = translateXValues(domainAxis, dataArea, plot, xValues);
    
    // Calculate bar dimensions
    Rectangle2D bar = createBarRectangle(dataArea, plot, translatedX, translatedY);
    
    // Draw the bar
    RectangleEdge barBase = determineBarBase(plot, rangeAxis, yValues[1]);
    drawBar(g2, series, item, bar, barBase);
    
    // Handle labels
    if (isItemLabelVisible(series, item)) {
        handleItemLabel(g2, dataset, series, item, plot, bar, yValues[1]);
    }
    
    // Update crosshair
    updateCrosshair(crosshairState, domainAxis, rangeAxis, dataset, series, 
                   item, plot, dataArea, xValues, yValues);
    
    // Add entity if needed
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

private double[] calculateXValues(IntervalXYDataset dataset, int series, int item) {
    double startX = dataset.getStartXValue(series, item);
    double endX = dataset.getEndXValue(series, item);
    
    if (Double.isNaN(startX) || Double.isNaN(endX)) {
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

private double[] applyBarAlignment(IntervalXYDataset dataset, int series, 
                                 int item, double[] xValues) {
    double startX = xValues[0];
    double endX = xValues[1];
    double x = dataset.getXValue(series, item);
    double interval = endX - startX;
    startX = x - interval * this.barAlignmentFactor;
    endX = startX + interval;
    return new double[]{startX, endX};
}

private double[] translateYValues(ValueAxis rangeAxis, Rectangle2D dataArea, 
                                XYPlot plot, double[] yValues) {
    double translatedValue0 = rangeAxis.valueToJava2D(yValues[0], dataArea,
            plot.getRangeAxisEdge());
    double translatedValue1 = rangeAxis.valueToJava2D(yValues[1], dataArea,
            plot.getRangeAxisEdge());
    return new double[]{translatedValue0, translatedValue1};
}

private double[] translateXValues(ValueAxis domainAxis, Rectangle2D dataArea, 
                                XYPlot plot, double[] xValues) {
    RectangleEdge location = plot.getDomainAxisEdge();
    double translatedStartX = domainAxis.valueToJava2D(xValues[0], dataArea,
            location);
    double translatedEndX = domainAxis.valueToJava2D(xValues[1], dataArea,
            location);
    return new double[]{translatedStartX, translatedEndX};
}

private Rectangle2D createBarRectangle(Rectangle2D dataArea, XYPlot plot,
                                      double[] translatedX, double[] translatedY) {
    double bottom = Math.min(translatedY[0], translatedY[1]);
    double top = Math.max(translatedY[0], translatedY[1]);
    double left = Math.min(translatedX[0], translatedX[1]);
    
    double translatedWidth = Math.max(1, Math.abs(translatedX[1] - translatedX[0]));
    
    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        translatedWidth = translatedWidth - cut;
        left = left + cut / 2;
    }
    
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

private void drawBar(Graphics2D g2, int series, int item, Rectangle2D bar, 
                    RectangleEdge barBase) {
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, series, item, bar, barBase,
                !this.useYInterval);
    }
    this.barPainter.paintBar(g2, this, series, item, bar, barBase);
}

private void handleItemLabel(Graphics2D g2, XYDataset dataset, int series, 
                            int item, XYPlot plot, Rectangle2D bar, double value1) {
    XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
    drawItemLabel(g2, dataset, series, item, plot, generator, bar, value1 < 0.0);
}

private void updateCrosshair(CrosshairState crosshairState, ValueAxis domainAxis,
                           ValueAxis rangeAxis, XYDataset dataset, int series,
                           int item, XYPlot plot, Rectangle2D dataArea,
                           double[] xValues, double[] yValues) {
    double x1 = (xValues[0] + xValues[1]) / 2.0;
    double y1 = dataset.getYValue(series, item);
    RectangleEdge location = plot.getDomainAxisEdge();
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, location);
    double transY1 = rangeAxis.valueToJava2D(y1, dataArea, plot.getRangeAxisEdge());
    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, x1, y1, domainAxisIndex, rangeAxisIndex,
            transX1, transY1, plot.getOrientation());
}