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

    PlotOrientation orientation = plot.getOrientation();
    if (orientation != PlotOrientation.HORIZONTAL
            && orientation != PlotOrientation.VERTICAL) {
        return;
    }

    boolean horizontal = orientation == PlotOrientation.HORIZONTAL;
    OHLCDataset ohlcData = (OHLCDataset) dataset;
    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();

    double x = ohlcData.getXValue(series, item);
    double high = ohlcData.getHighValue(series, item);
    double low = ohlcData.getLowValue(series, item);
    double open = ohlcData.getOpenValue(series, item);
    double close = ohlcData.getCloseValue(series, item);

    double javaX = domainAxis.valueToJava2D(x, dataArea, domainEdge);
    double javaHigh = rangeAxis.valueToJava2D(high, dataArea, rangeEdge);
    double javaLow = rangeAxis.valueToJava2D(low, dataArea, rangeEdge);
    double javaOpen = rangeAxis.valueToJava2D(open, dataArea, rangeEdge);
    double javaClose = rangeAxis.valueToJava2D(close, dataArea, rangeEdge);

    double[] widths = calculateCandleWidths(
            dataset, ohlcData, series, item, horizontal, dataArea,
            domainAxis, domainEdge);
    double volumeWidth = widths[0];
    double stickWidth = widths[1];

    Paint itemPaint = getItemPaint(series, item);
    Paint outlinePaint = this.useOutlinePaint
            ? getItemOutlinePaint(series, item) : itemPaint;

    g2.setStroke(getItemStroke(series, item));

    if (this.drawVolume) {
        drawVolumeBar(g2, dataArea, horizontal, javaX, volumeWidth,
                ohlcData.getVolumeValue(series, item));
    }

    g2.setPaint(outlinePaint);
    drawShadows(g2, horizontal, javaX, high, low, open, close,
            javaHigh, javaLow, javaOpen, javaClose);

    Rectangle2D body = createBody(
            horizontal, javaX, javaOpen, javaClose, stickWidth);
    Rectangle2D hotspot = createHotspot(
            horizontal, javaX, javaHigh, javaLow, stickWidth);

    Paint bodyPaint = close > open ? this.upPaint : this.downPaint;
    g2.setPaint(bodyPaint != null ? bodyPaint : itemPaint);
    g2.fill(body);

    g2.setPaint(outlinePaint);
    g2.draw(body);

    EntityCollection entities = getEntityCollection(info);
    if (entities != null) {
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}

private double[] calculateCandleWidths(XYDataset dataset,
                                       OHLCDataset ohlcData,
                                       int series,
                                       int item,
                                       boolean horizontal,
                                       Rectangle2D dataArea,
                                       ValueAxis domainAxis,
                                       RectangleEdge domainEdge) {

    if (this.candleWidth > 0) {
        return new double[] {this.candleWidth, this.candleWidth};
    }

    double availableWidth = calculateAutomaticWidth(
            dataset, ohlcData, series, item, horizontal, dataArea,
            domainAxis, domainEdge);

    availableWidth -= 2 * this.autoWidthGap;
    availableWidth *= this.autoWidthFactor;
    availableWidth = Math.min(availableWidth, this.maxCandleWidth);

    double volumeWidth = Math.max(
            Math.min(1, this.maxCandleWidth), availableWidth);
    double stickWidth = Math.max(
            Math.min(3, this.maxCandleWidth), availableWidth);

    return new double[] {volumeWidth, stickWidth};
}

private double calculateAutomaticWidth(XYDataset dataset,
                                       OHLCDataset ohlcData,
                                       int series,
                                       int item,
                                       boolean horizontal,
                                       Rectangle2D dataArea,
                                       ValueAxis domainAxis,
                                       RectangleEdge domainEdge) {

    switch (this.autoWidthMethod) {
        case WIDTHMETHOD_AVERAGE:
            int itemCount = ohlcData.getItemCount(series);
            return horizontal
                    ? dataArea.getHeight() / itemCount
                    : dataArea.getWidth() / itemCount;

        case WIDTHMETHOD_SMALLEST:
            return findSmallestItemSpacing(
                    ohlcData, series, dataArea, domainAxis, domainEdge);

        case WIDTHMETHOD_INTERVALDATA:
            IntervalXYDataset intervalData = (IntervalXYDataset) dataset;
            double start = domainAxis.valueToJava2D(
                    intervalData.getStartXValue(series, item),
                    dataArea, domainEdge);
            double end = domainAxis.valueToJava2D(
                    intervalData.getEndXValue(series, item),
                    dataArea, domainEdge);
            return Math.abs(end - start);

        default:
            return 0.0;
    }
}

private double findSmallestItemSpacing(OHLCDataset dataset,
                                       int series,
                                       Rectangle2D dataArea,
                                       ValueAxis domainAxis,
                                       RectangleEdge domainEdge) {

    int itemCount = dataset.getItemCount(series);
    double smallest = dataArea.getWidth();
    double previous = -1.0;

    for (int i = 0; i < itemCount; i++) {
        double position = domainAxis.valueToJava2D(
                dataset.getXValue(series, i), dataArea, domainEdge);
        if (previous != -1.0) {
            smallest = Math.min(smallest, Math.abs(position - previous));
        }
        previous = position;
    }

    return smallest;
}

private void drawVolumeBar(Graphics2D g2,
                           Rectangle2D dataArea,
                           boolean horizontal,
                           double javaX,
                           double width,
                           double volumeValue) {

    int volume = (int) volumeValue;
    double volumeRatio = volume / this.maxVolume;
    double minimum = horizontal ? dataArea.getMinX() : dataArea.getMinY();
    double maximum = horizontal ? dataArea.getMaxX() : dataArea.getMaxY();
    double length = volumeRatio * (maximum - minimum);

    Rectangle2D volumeBar;
    if (horizontal) {
        volumeBar = new Rectangle2D.Double(
                minimum, javaX - width / 2, length, width);
    }
    else {
        volumeBar = new Rectangle2D.Double(
                javaX - width / 2, maximum - length, width, length);
    }

    Composite originalComposite = g2.getComposite();
    try {
        g2.setPaint(getVolumePaint());
        g2.setComposite(AlphaComposite.getInstance(
                AlphaComposite.SRC_OVER, 0.3f));
        g2.fill(volumeBar);
    }
    finally {
        g2.setComposite(originalComposite);
    }
}

private void drawShadows(Graphics2D g2,
                         boolean horizontal,
                         double javaX,
                         double high,
                         double low,
                         double open,
                         double close,
                         double javaHigh,
                         double javaLow,
                         double javaOpen,
                         double javaClose) {

    double maximumValue = Math.max(open, close);
    double minimumValue = Math.min(open, close);
    double maximumPosition = Math.max(javaOpen, javaClose);
    double minimumPosition = Math.min(javaOpen, javaClose);

    if (high > maximumValue) {
        drawShadowLine(
                g2, horizontal, javaX, javaHigh, maximumPosition);
    }
    if (low < minimumValue) {
        drawShadowLine(
                g2, horizontal, javaX, javaLow, minimumPosition);
    }
}

private void drawShadowLine(Graphics2D g2,
                            boolean horizontal,
                            double javaX,
                            double start,
                            double end) {

    if (horizontal) {
        g2.draw(new Line2D.Double(start, javaX, end, javaX));
    }
    else {
        g2.draw(new Line2D.Double(javaX, start, javaX, end));
    }
}

private Rectangle2D createBody(boolean horizontal,
                               double javaX,
                               double javaOpen,
                               double javaClose,
                               double width) {

    double minimum = Math.min(javaOpen, javaClose);
    double length = Math.abs(javaOpen - javaClose);

    if (horizontal) {
        return new Rectangle2D.Double(
                minimum, javaX - width / 2, length, width);
    }
    return new Rectangle2D.Double(
            javaX - width / 2, minimum, width, length);
}

private Rectangle2D createHotspot(boolean horizontal,
                                  double javaX,
                                  double javaHigh,
                                  double javaLow,
                                  double width) {

    double minimum = Math.min(javaHigh, javaLow);
    double length = Math.abs(javaHigh - javaLow);

    if (horizontal) {
        return new Rectangle2D.Double(
                minimum, javaX - width / 2, length, width);
    }
    return new Rectangle2D.Double(
            javaX - width / 2, minimum, width, length);
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    if (info == null) {
        return null;
    }
    return info.getOwner().getEntityCollection();
}