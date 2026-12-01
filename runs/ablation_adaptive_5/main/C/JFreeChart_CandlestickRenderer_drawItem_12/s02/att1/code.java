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
    OHLCDataset ohlcDataset = (OHLCDataset) dataset;
    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();

    double x = ohlcDataset.getXValue(series, item);
    double high = ohlcDataset.getHighValue(series, item);
    double low = ohlcDataset.getLowValue(series, item);
    double open = ohlcDataset.getOpenValue(series, item);
    double close = ohlcDataset.getCloseValue(series, item);

    double javaX = domainAxis.valueToJava2D(x, dataArea, domainEdge);
    double javaHigh = rangeAxis.valueToJava2D(high, dataArea, rangeEdge);
    double javaLow = rangeAxis.valueToJava2D(low, dataArea, rangeEdge);
    double javaOpen = rangeAxis.valueToJava2D(open, dataArea, rangeEdge);
    double javaClose = rangeAxis.valueToJava2D(close, dataArea, rangeEdge);

    CandleWidths widths = calculateCandleWidths(
            dataset, ohlcDataset, series, item, horizontal, dataArea,
            domainAxis, domainEdge);

    Paint itemPaint = getItemPaint(series, item);
    Paint outlinePaint = this.useOutlinePaint
            ? getItemOutlinePaint(series, item) : null;

    g2.setStroke(getItemStroke(series, item));

    if (this.drawVolume) {
        drawItemVolume(g2, dataArea, horizontal, javaX,
                widths.volumeWidth,
                ohlcDataset.getVolumeValue(series, item));
    }

    setOutlineOrItemPaint(g2, itemPaint, outlinePaint);
    drawShadows(g2, horizontal, javaX, high, low, open, close,
            javaHigh, javaLow, javaOpen, javaClose);

    Rectangle2D body = createBody(horizontal, javaX, javaOpen, javaClose,
            widths.stickWidth);
    Rectangle2D hotspot = createHotspot(horizontal, javaX, javaHigh, javaLow,
            widths.stickWidth);

    drawBody(g2, body, close, open, itemPaint, outlinePaint);

    EntityCollection entities = getEntityCollection(info);
    if (entities != null) {
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}

private CandleWidths calculateCandleWidths(XYDataset dataset,
                                           OHLCDataset ohlcDataset,
                                           int series,
                                           int item,
                                           boolean horizontal,
                                           Rectangle2D dataArea,
                                           ValueAxis domainAxis,
                                           RectangleEdge domainEdge) {
    if (this.candleWidth > 0) {
        return new CandleWidths(this.candleWidth, this.candleWidth);
    }

    double width = calculateAutomaticWidth(dataset, ohlcDataset, series,
            item, horizontal, dataArea, domainAxis, domainEdge);
    width -= 2 * this.autoWidthGap;
    width *= this.autoWidthFactor;
    width = Math.min(width, this.maxCandleWidth);

    double volumeWidth = Math.max(
            Math.min(1, this.maxCandleWidth), width);
    double stickWidth = Math.max(
            Math.min(3, this.maxCandleWidth), width);

    return new CandleWidths(volumeWidth, stickWidth);
}

private double calculateAutomaticWidth(XYDataset dataset,
                                       OHLCDataset ohlcDataset,
                                       int series,
                                       int item,
                                       boolean horizontal,
                                       Rectangle2D dataArea,
                                       ValueAxis domainAxis,
                                       RectangleEdge domainEdge) {
    switch (this.autoWidthMethod) {
        case WIDTHMETHOD_AVERAGE:
            return calculateAverageWidth(
                    ohlcDataset, series, horizontal, dataArea);

        case WIDTHMETHOD_SMALLEST:
            return calculateSmallestWidth(
                    ohlcDataset, series, dataArea, domainAxis, domainEdge);

        case WIDTHMETHOD_INTERVALDATA:
            return calculateIntervalWidth(
                    (IntervalXYDataset) dataset, series, item, dataArea,
                    domainAxis, domainEdge);

        default:
            return 0.0;
    }
}

private double calculateAverageWidth(OHLCDataset dataset,
                                     int series,
                                     boolean horizontal,
                                     Rectangle2D dataArea) {
    int itemCount = dataset.getItemCount(series);
    if (horizontal) {
        return dataArea.getHeight() / itemCount;
    }
    return dataArea.getWidth() / itemCount;
}

private double calculateSmallestWidth(OHLCDataset dataset,
                                      int series,
                                      Rectangle2D dataArea,
                                      ValueAxis domainAxis,
                                      RectangleEdge domainEdge) {
    int itemCount = dataset.getItemCount(series);
    double width = dataArea.getWidth();
    double previousPosition = -1;

    for (int i = 0; i < itemCount; i++) {
        double position = domainAxis.valueToJava2D(
                dataset.getXValue(series, i), dataArea, domainEdge);
        if (previousPosition != -1) {
            width = Math.min(width, Math.abs(position - previousPosition));
        }
        previousPosition = position;
    }
    return width;
}

private double calculateIntervalWidth(IntervalXYDataset dataset,
                                      int series,
                                      int item,
                                      Rectangle2D dataArea,
                                      ValueAxis domainAxis,
                                      RectangleEdge domainEdge) {
    double start = domainAxis.valueToJava2D(
            dataset.getStartXValue(series, item), dataArea, domainEdge);
    double end = domainAxis.valueToJava2D(
            dataset.getEndXValue(series, item), dataArea, domainEdge);
    return Math.abs(end - start);
}

private void drawItemVolume(Graphics2D g2,
                            Rectangle2D dataArea,
                            boolean horizontal,
                            double javaX,
                            double volumeWidth,
                            double volumeValue) {
    int volume = (int) volumeValue;
    double volumeRatio = volume / this.maxVolume;
    double minimum = horizontal
            ? dataArea.getMinX() : dataArea.getMinY();
    double maximum = horizontal
            ? dataArea.getMaxX() : dataArea.getMaxY();
    double volumeLength = volumeRatio * (maximum - minimum);

    Rectangle2D volumeBar;
    if (horizontal) {
        volumeBar = new Rectangle2D.Double(
                minimum, javaX - volumeWidth / 2,
                volumeLength, volumeWidth);
    }
    else {
        volumeBar = new Rectangle2D.Double(
                javaX - volumeWidth / 2, maximum - volumeLength,
                volumeWidth, volumeLength);
    }

    Composite originalComposite = g2.getComposite();
    g2.setPaint(getVolumePaint());
    try {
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
    double maximumOpenClose = Math.max(open, close);
    double minimumOpenClose = Math.min(open, close);
    double javaMaximumOpenClose = Math.max(javaOpen, javaClose);
    double javaMinimumOpenClose = Math.min(javaOpen, javaClose);

    if (high > maximumOpenClose) {
        drawShadow(g2, horizontal, javaX, javaHigh, javaMaximumOpenClose);
    }
    if (low < minimumOpenClose) {
        drawShadow(g2, horizontal, javaX, javaLow, javaMinimumOpenClose);
    }
}

private void drawShadow(Graphics2D g2,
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
                               double stickWidth) {
    double minimum = Math.min(javaOpen, javaClose);
    double maximum = Math.max(javaOpen, javaClose);

    if (horizontal) {
        return new Rectangle2D.Double(
                minimum, javaX - stickWidth / 2,
                maximum - minimum, stickWidth);
    }
    return new Rectangle2D.Double(
            javaX - stickWidth / 2, minimum,
            stickWidth, maximum - minimum);
}

private Rectangle2D createHotspot(boolean horizontal,
                                  double javaX,
                                  double javaHigh,
                                  double javaLow,
                                  double stickWidth) {
    double base = Math.min(javaHigh, javaLow);
    double length = Math.abs(javaHigh - javaLow);

    if (horizontal) {
        return new Rectangle2D.Double(
                base, javaX - stickWidth / 2, length, stickWidth);
    }
    return new Rectangle2D.Double(
            javaX - stickWidth / 2, base, stickWidth, length);
}

private void drawBody(Graphics2D g2,
                      Rectangle2D body,
                      double close,
                      double open,
                      Paint itemPaint,
                      Paint outlinePaint) {
    Paint bodyPaint;
    if (close > open) {
        bodyPaint = this.upPaint != null ? this.upPaint : itemPaint;
    }
    else {
        bodyPaint = this.downPaint != null ? this.downPaint : itemPaint;
    }

    g2.setPaint(bodyPaint);
    g2.fill(body);
    setOutlineOrItemPaint(g2, itemPaint, outlinePaint);
    g2.draw(body);
}

private void setOutlineOrItemPaint(Graphics2D g2,
                                   Paint itemPaint,
                                   Paint outlinePaint) {
    g2.setPaint(this.useOutlinePaint ? outlinePaint : itemPaint);
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    if (info == null) {
        return null;
    }
    return info.getOwner().getEntityCollection();
}

private static final class CandleWidths {

    private final double volumeWidth;
    private final double stickWidth;

    private CandleWidths(double volumeWidth, double stickWidth) {
        this.volumeWidth = volumeWidth;
        this.stickWidth = stickWidth;
    }
}