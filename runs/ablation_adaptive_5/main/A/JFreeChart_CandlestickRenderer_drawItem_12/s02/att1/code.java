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
    EntityCollection entities = getEntityCollection(info);

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();

    CandleValues values = createCandleValues(
            ohlcDataset, series, item, dataArea, domainAxis, rangeAxis,
            domainEdge, rangeEdge);

    CandleWidths widths = calculateCandleWidths(
            dataset, ohlcDataset, series, item, dataArea, domainAxis,
            domainEdge, horizontal);

    Paint itemPaint = getItemPaint(series, item);
    Paint outlinePaint = this.useOutlinePaint
            ? getItemOutlinePaint(series, item) : null;

    g2.setStroke(getItemStroke(series, item));

    if (this.drawVolume) {
        drawVolume(g2, dataArea, ohlcDataset, series, item, values.x,
                widths.volume, horizontal);
    }

    setOutlineOrItemPaint(g2, itemPaint, outlinePaint);
    drawShadows(g2, values, horizontal);

    Rectangle2D body = createBody(values, widths.stick, horizontal);
    Rectangle2D hotspot = createHotspot(values, widths.stick, horizontal);

    drawBody(g2, body, values.open, values.close, itemPaint, outlinePaint);

    if (entities != null) {
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return info == null ? null : info.getOwner().getEntityCollection();
}

private CandleValues createCandleValues(OHLCDataset dataset,
                                        int series,
                                        int item,
                                        Rectangle2D dataArea,
                                        ValueAxis domainAxis,
                                        ValueAxis rangeAxis,
                                        RectangleEdge domainEdge,
                                        RectangleEdge rangeEdge) {
    double open = dataset.getOpenValue(series, item);
    double close = dataset.getCloseValue(series, item);
    double high = dataset.getHighValue(series, item);
    double low = dataset.getLowValue(series, item);

    return new CandleValues(
            open,
            close,
            high,
            low,
            domainAxis.valueToJava2D(
                    dataset.getXValue(series, item), dataArea, domainEdge),
            rangeAxis.valueToJava2D(open, dataArea, rangeEdge),
            rangeAxis.valueToJava2D(close, dataArea, rangeEdge),
            rangeAxis.valueToJava2D(high, dataArea, rangeEdge),
            rangeAxis.valueToJava2D(low, dataArea, rangeEdge));
}

private CandleWidths calculateCandleWidths(XYDataset dataset,
                                           OHLCDataset ohlcDataset,
                                           int series,
                                           int item,
                                           Rectangle2D dataArea,
                                           ValueAxis domainAxis,
                                           RectangleEdge domainEdge,
                                           boolean horizontal) {
    if (this.candleWidth > 0) {
        return new CandleWidths(this.candleWidth, this.candleWidth);
    }

    double width = calculateAutomaticWidth(
            dataset, ohlcDataset, series, item, dataArea, domainAxis,
            domainEdge, horizontal);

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
                                       Rectangle2D dataArea,
                                       ValueAxis domainAxis,
                                       RectangleEdge domainEdge,
                                       boolean horizontal) {
    switch (this.autoWidthMethod) {
        case WIDTHMETHOD_AVERAGE:
            return calculateAverageWidth(
                    ohlcDataset, series, dataArea, horizontal);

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
                                     Rectangle2D dataArea,
                                     boolean horizontal) {
    int itemCount = dataset.getItemCount(series);
    return horizontal
            ? dataArea.getHeight() / itemCount
            : dataArea.getWidth() / itemCount;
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

private void drawVolume(Graphics2D g2,
                        Rectangle2D dataArea,
                        OHLCDataset dataset,
                        int series,
                        int item,
                        double x,
                        double width,
                        boolean horizontal) {
    int volume = (int) dataset.getVolumeValue(series, item);
    double volumeRatio = volume / this.maxVolume;

    double minimum = horizontal
            ? dataArea.getMinX() : dataArea.getMinY();
    double maximum = horizontal
            ? dataArea.getMaxX() : dataArea.getMaxY();
    double volumeSize = volumeRatio * (maximum - minimum);

    Rectangle2D volumeBar = horizontal
            ? new Rectangle2D.Double(
                    minimum, x - width / 2, volumeSize, width)
            : new Rectangle2D.Double(
                    x - width / 2, maximum - volumeSize, width, volumeSize);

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
                         CandleValues values,
                         boolean horizontal) {
    double maximumOpenClose = Math.max(values.open, values.close);
    double minimumOpenClose = Math.min(values.open, values.close);
    double maximumJava2DOpenClose = Math.max(
            values.java2DOpen, values.java2DClose);
    double minimumJava2DOpenClose = Math.min(
            values.java2DOpen, values.java2DClose);

    if (values.high > maximumOpenClose) {
        drawLine(g2, values.java2DHigh, maximumJava2DOpenClose,
                values.x, horizontal);
    }

    if (values.low < minimumOpenClose) {
        drawLine(g2, values.java2DLow, minimumJava2DOpenClose,
                values.x, horizontal);
    }
}

private void drawLine(Graphics2D g2,
                      double start,
                      double end,
                      double x,
                      boolean horizontal) {
    Line2D line = horizontal
            ? new Line2D.Double(start, x, end, x)
            : new Line2D.Double(x, start, x, end);
    g2.draw(line);
}

private Rectangle2D createBody(CandleValues values,
                               double width,
                               boolean horizontal) {
    double minimum = Math.min(values.java2DOpen, values.java2DClose);
    double maximum = Math.max(values.java2DOpen, values.java2DClose);

    return horizontal
            ? new Rectangle2D.Double(
                    minimum, values.x - width / 2, maximum - minimum, width)
            : new Rectangle2D.Double(
                    values.x - width / 2, minimum, width, maximum - minimum);
}

private Rectangle2D createHotspot(CandleValues values,
                                  double width,
                                  boolean horizontal) {
    double base = Math.min(values.java2DHigh, values.java2DLow);
    double length = Math.abs(values.java2DHigh - values.java2DLow);

    return horizontal
            ? new Rectangle2D.Double(
                    base, values.x - width / 2, length, width)
            : new Rectangle2D.Double(
                    values.x - width / 2, base, width, length);
}

private void drawBody(Graphics2D g2,
                      Rectangle2D body,
                      double open,
                      double close,
                      Paint itemPaint,
                      Paint outlinePaint) {
    Paint bodyPaint = close > open ? this.upPaint : this.downPaint;
    g2.setPaint(bodyPaint != null ? bodyPaint : itemPaint);
    g2.fill(body);

    setOutlineOrItemPaint(g2, itemPaint, outlinePaint);
    g2.draw(body);
}

private void setOutlineOrItemPaint(Graphics2D g2,
                                   Paint itemPaint,
                                   Paint outlinePaint) {
    g2.setPaint(this.useOutlinePaint ? outlinePaint : itemPaint);
}

private static final class CandleValues {
    private final double open;
    private final double close;
    private final double high;
    private final double low;
    private final double x;
    private final double java2DOpen;
    private final double java2DClose;
    private final double java2DHigh;
    private final double java2DLow;

    private CandleValues(double open,
                         double close,
                         double high,
                         double low,
                         double x,
                         double java2DOpen,
                         double java2DClose,
                         double java2DHigh,
                         double java2DLow) {
        this.open = open;
        this.close = close;
        this.high = high;
        this.low = low;
        this.x = x;
        this.java2DOpen = java2DOpen;
        this.java2DClose = java2DClose;
        this.java2DHigh = java2DHigh;
        this.java2DLow = java2DLow;
    }
}

private static final class CandleWidths {
    private final double volume;
    private final double stick;

    private CandleWidths(double volume, double stick) {
        this.volume = volume;
        this.stick = stick;
    }
}