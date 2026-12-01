private double calculateXxWidth(OHLCDataset highLowData, int series, boolean horiz, Rectangle2D dataArea, RectangleEdge domainEdge) {
    double xxWidth = 0;
    int itemCount;
    switch (this.autoWidthMethod) {
        case WIDTHMETHOD_AVERAGE:
            itemCount = highLowData.getItemCount(series);
            if (horiz) {
                xxWidth = dataArea.getHeight() / itemCount;
            } else {
                xxWidth = dataArea.getWidth() / itemCount;
            }
            break;
        case WIDTHMETHOD_SMALLEST:
            // Note: It would be nice to pre-calculate this per series
            itemCount = highLowData.getItemCount(series);
            double lastPos = -1;
            xxWidth = dataArea.getWidth();
            for (int i = 0; i < itemCount; i++) {
                double pos = domainAxis.valueToJava2D(highLowData.getXValue(series, i), dataArea, domainEdge);
                if (lastPos != -1) {
                    xxWidth = Math.min(xxWidth, Math.abs(pos - lastPos));
                }
                lastPos = pos;
            }
            break;
        case WIDTHMETHOD_INTERVALDATA:
            IntervalXYDataset intervalXYData = (IntervalXYDataset) dataset;
            double startPos = domainAxis.valueToJava2D(intervalXYData.getStartXValue(series, item), dataArea, plot.getDomainAxisEdge());
            double endPos = domainAxis.valueToJava2D(intervalXYData.getEndXValue(series, item), dataArea, plot.getDomainAxisEdge());
            xxWidth = Math.abs(endPos - startPos);
            break;
    }
    xxWidth -= 2 * this.autoWidthGap;
    xxWidth *= this.autoWidthFactor;
    xxWidth = Math.min(xxWidth, this.maxCandleWidth);
    return xxWidth;
}