private double calculateXXWidth(OHLCDataset highLowData, Rectangle2D dataArea, RectangleEdge domainEdge, int series, int item, PlotOrientation orientation) {
    double xxWidth = 0;
    switch (this.autoWidthMethod) {
        case WIDTHMETHOD_AVERAGE:
            xxWidth = calculateAverageWidth(highLowData, dataArea, series, orientation);
            break;
        case WIDTHMETHOD_SMALLEST:
            xxWidth = calculateSmallestWidth(highLowData, dataArea, domainEdge, series);
            break;
        case WIDTHMETHOD_INTERVALDATA:
            xxWidth = calculateIntervalDataWidth(series, item, dataArea);
            break;
    }
    xxWidth -= 2 * this.autoWidthGap;
    xxWidth *= this.autoWidthFactor;
    xxWidth = Math.min(xxWidth, this.maxCandleWidth);
    return xxWidth;
}

private double calculateAverageWidth(OHLCDataset highLowData, Rectangle2D dataArea, int series, PlotOrientation orientation) {
    int itemCount = highLowData.getItemCount(series);
    return (orientation == PlotOrientation.HORIZONTAL) ? dataArea.getHeight() / itemCount : dataArea.getWidth() / itemCount;
}

private double calculateSmallestWidth(OHLCDataset highLowData, Rectangle2D dataArea, RectangleEdge domainEdge, int series) {
    int itemCount = highLowData.getItemCount(series);
    double lastPos = -1;
    double xxWidth = dataArea.getWidth();
    for (int i = 0; i < itemCount; i++) {
        double pos = domainAxis.valueToJava2D(highLowData.getXValue(series, i), dataArea, domainEdge);
        if (lastPos != -1) {
            xxWidth = Math.min(xxWidth, Math.abs(pos - lastPos));
        }
        lastPos = pos;
    }
    return xxWidth;
}

private double calculateIntervalDataWidth(int series, int item, Rectangle2D dataArea) {
    IntervalXYDataset intervalXYData = (IntervalXYDataset) dataset;
    double startPos = domainAxis.valueToJava2D(intervalXYData.getStartXValue(series, item), dataArea, plot.getDomainAxisEdge());
    double endPos = domainAxis.valueToJava2D(intervalXYData.getEndXValue(series, item), dataArea, plot.getDomainAxisEdge());
    return Math.abs(endPos - startPos);
}