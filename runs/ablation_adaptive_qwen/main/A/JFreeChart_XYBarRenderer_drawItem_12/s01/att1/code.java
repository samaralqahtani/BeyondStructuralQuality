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
    
    // Get Y values and check validity
    YValueResult yValues = getYValues(intervalDataset, series, item);
    if (!areValidValues(yValues.value0, yValues.value1) || 
        !isYRangeVisible(rangeAxis, yValues.value0, yValues.value1)) {
        return;
    }

    // Translate Y values
    double translatedValue0 = rangeAxis.valueToJava2D(yValues.value0, dataArea, plot.getRangeAxisEdge());
    double translatedValue1 = rangeAxis.valueToJava2D(yValues.value1, dataArea, plot.getRangeAxisEdge());
    double bottom = Math.min(translatedValue0, translatedValue1);
    double top = Math.max(translatedValue0, translatedValue1);

    // Get X values and check validity
    XValueResult xValues = getXValues(intervalDataset, series, item);
    if (!areValidValues(xValues.startX, xValues.endX) || 
        !isXRangeVisible(domainAxis, xValues.startX, xValues.endX)) {
        return;
    }

    // Apply bar alignment if needed
    XValueResult alignedXValues = applyBarAlignment(xValues);

    // Translate X values
    RectangleEdge location = plot.getDomainAxisEdge();
    double translatedStartX = domainAxis.valueToJava2D(alignedXValues.startX, dataArea, location);
    double translatedEndX = domainAxis.valueToJava2D(alignedXValues.endX, dataArea, location);
    double translatedWidth = Math.max(1, Math.abs(translatedEndX - translatedStartX));
    double left = Math.min(translatedStartX, translatedEndX);

    // Apply margin
    MarginResult marginResult = applyMargin(translatedWidth, left);
    
    // Create bar rectangle
    Rectangle2D bar = createBarRectangle(plot, dataArea, bottom, top, 
                                       marginResult.left, marginResult.width, 
                                       marginResult.bottom, marginResult.top);

    // Paint the bar
    paintBar(g2, plot, series, item, bar, yValues.value1, rangeAxis);

    // Draw item label if visible
    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar, yValues.value1 < 0.0);
    }

    // Update crosshair values
    updateCrosshair(intervalDataset, domainAxis, rangeAxis, plot, crosshairState, 
                   xValues.startX, xValues.endX, dataset, series, item, dataArea);

    // Add entity to collection
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, bar, dataset, series, item, 0.0, 0.0);
    }
}

// Helper classes for return values
private static class YValueResult {
    final double value0;
    final double value1;
    
    YValueResult(double value0, double value1) {
        this.value0 = value0;
        this.value1 = value1;
    }
}

private static class XValueResult {
    final double startX;
    final double endX;
    
    XValueResult(double startX, double endX) {
        this.startX = startX;
        this.endX = endX;
    }
}

private static class MarginResult {
    final double left;
    final double width;
    final double bottom;
    final double top;
    
    MarginResult(double left, double width, double bottom, double top) {
        this.left = left;
        this.width = width;
        this.bottom = bottom;
        this.top = top;
    }
}

// Helper methods
private YValueResult getYValues(IntervalXYDataset intervalDataset, int series, int item) {
    double value0, value1;
    if (this.useYInterval) {
        value0 = intervalDataset.getStartYValue(series, item);
        value1 = intervalDataset.getEndYValue(series, item);
    } else {
        value0 = this.base;
        value1 = intervalDataset.getYValue(series, item);
    }
    return new YValueResult(value0, value1);
}

private XValueResult getXValues(IntervalXYDataset intervalDataset, int series, int item) {
    double startX = intervalDataset.getStartXValue(series, item);
    double endX = intervalDataset.getEndXValue(series, item);
    return new XValueResult(startX, endX);
}

private boolean areValidValues(double value1, double value2) {
    return !(Double.isNaN(value1) || Double.isNaN(value2));
}

private boolean isYRangeVisible(ValueAxis rangeAxis, double value0, double value1) {
    if (value0 <= value1) {
        return rangeAxis.getRange().intersects(value0, value1);
    } else {
        return rangeAxis.getRange().intersects(value1, value0);
    }
}

private boolean isXRangeVisible(ValueAxis domainAxis, double startX, double endX) {
    if (startX <= endX) {
        return domainAxis.getRange().intersects(startX, endX);
    } else {
        return domainAxis.getRange().intersects(endX, startX);
    }
}

private XValueResult applyBarAlignment(XValueResult xValues) {
    double startX = xValues.startX;
    double endX = xValues.endX;
    
    if (this.barAlignmentFactor >= 0.0 && this.barAlignmentFactor <= 1.0) {
        double x = ((IntervalXYDataset) dataset).getXValue(series, item);
        double interval = endX - startX;
        startX = x - interval * this.barAlignmentFactor;
        endX = startX + interval;
    }
    
    return new XValueResult(startX, endX);
}

private MarginResult applyMargin(double translatedWidth, double left) {
    double adjustedLeft = left;
    double adjustedWidth = translatedWidth;
    
    if (getMargin() > 0.0) {
        double cut = translatedWidth * getMargin();
        adjustedWidth = translatedWidth - cut;
        adjustedLeft = left + cut / 2;
    }
    
    return new MarginResult(adjustedLeft, adjustedWidth, 0, 0);
}

private Rectangle2D createBarRectangle(XYPlot plot, Rectangle2D dataArea, 
                                     double bottom, double top, 
                                     double left, double width,
                                     double clipBottom, double clipTop) {
    PlotOrientation orientation = plot.getOrientation();
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        double clippedBottom = Math.max(bottom, dataArea.getMinX());
        double clippedTop = Math.min(top, dataArea.getMaxX());
        return new Rectangle2D.Double(clippedBottom, left, clippedTop - clippedBottom, width);
    } else {
        double clippedBottom = Math.max(bottom, dataArea.getMinY());
        double clippedTop = Math.min(top, dataArea.getMaxY());
        return new Rectangle2D.Double(left, clippedBottom, width, clippedTop - clippedBottom);
    }
}

private void paintBar(Graphics2D g2, XYPlot plot, int series, int item, 
                     Rectangle2D bar, double value1, ValueAxis rangeAxis) {
    boolean positive = (value1 > 0.0);
    boolean inverted = rangeAxis.isInverted();
    PlotOrientation orientation = plot.getOrientation();
    
    RectangleEdge barBase = calculateBarBase(orientation, positive, inverted);
    
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, series, item, bar, barBase, !this.useYInterval);
    }
    this.barPainter.paintBar(g2, this, series, item, bar, barBase);
}

private RectangleEdge calculateBarBase(PlotOrientation orientation, boolean positive, boolean inverted) {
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

private void updateCrosshair(IntervalXYDataset intervalDataset, ValueAxis domainAxis, 
                           ValueAxis rangeAxis, XYPlot plot, CrosshairState crosshairState,
                           double startX, double endX, XYDataset dataset, 
                           int series, int item, Rectangle2D dataArea) {
    double x1 = (startX + endX) / 2.0;
    double y1 = dataset.getYValue(series, item);
    RectangleEdge location = plot.getDomainAxisEdge();
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, location);
    double transY1 = rangeAxis.valueToJava2D(y1, dataArea, plot.getRangeAxisEdge());
    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, x1, y1, domainAxisIndex, rangeAxisIndex, 
                         transX1, transY1, plot.getOrientation());
}