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
    OHLCDataset highLowData = (OHLCDataset) dataset;
    RectangleEdge domainEdge = plot.getDomainAxisEdge();

    double x = highLowData.getXValue(series, item);
    double yHigh = highLowData.getHighValue(series, item);
    double yLow = highLowData.getLowValue(series, item);
    double yOpen = highLowData.getOpenValue(series, item);
    double yClose = highLowData.getCloseValue(series, item);

    double xx = domainAxis.valueToJava2D(x, dataArea, domainEdge);
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();
    double yyHigh = rangeAxis.valueToJava2D(yHigh, dataArea, rangeEdge);
    double yyLow = rangeAxis.valueToJava2D(yLow, dataArea, rangeEdge);
    double yyOpen = rangeAxis.valueToJava2D(yOpen, dataArea, rangeEdge);
    double yyClose = rangeAxis.valueToJava2D(yClose, dataArea, rangeEdge);

    CandleWidths widths = calculateCandleWidths(
            dataArea, plot, domainAxis, dataset, highLowData,
            series, item, horizontal, domainEdge);

    Paint itemPaint = getItemPaint(series, item);
    Paint outlinePaint = this.useOutlinePaint
            ? getItemOutlinePaint(series, item) : null;

    g2.setStroke(getItemStroke(series, item));

    if (this.drawVolume) {
        drawVolumeBar(g2, dataArea, highLowData, series, item, xx,
                widths.volumeWidth, horizontal);
    }

    setOutlineOrItemPaint(g2, itemPaint, outlinePaint);

    double maximumOpenClose = Math.max(yOpen, yClose);
    double minimumOpenClose = Math.min(yOpen, yClose);
    double yyMaximumOpenClose = Math.max(yyOpen, yyClose);
    double yyMinimumOpenClose = Math.min(yyOpen, yyClose);

    drawShadow(g2, xx, yyHigh, yyMaximumOpenClose,
            yHigh > maximumOpenClose, horizontal);
    drawShadow(g2, xx, yyLow, yyMinimumOpenClose,
            yLow < minimumOpenClose, horizontal);

    CandleGeometry geometry = createCandleGeometry(
            xx, yyHigh, yyLow, yyMinimumOpenClose, yyMaximumOpenClose,
            widths.stickWidth, horizontal);

    Paint bodyPaint = yClose > yOpen ? this.upPaint : this.downPaint;
    g2.setPaint(bodyPaint != null ? bodyPaint : itemPaint);
    g2.fill(geometry.body);

    setOutlineOrItemPaint(g2, itemPaint, outlinePaint);
    g2.draw(geometry.body);

    EntityCollection entities = getEntityCollection(info);
    if (entities != null) {
        addEntity(entities, geometry.hotspot, dataset, series, item, 0.0, 0.0);
    }
}

private CandleWidths calculateCandleWidths(Rectangle2D dataArea,
                                           XYPlot plot,
                                           ValueAxis domainAxis,
                                           XYDataset dataset,
                                           OHLCDataset highLowData,
                                           int series,
                                           int item,
                                           boolean horizontal,
                                           RectangleEdge domainEdge) {

    if (this.candleWidth > 0) {
        return new CandleWidths(this.candleWidth, this.candleWidth);
    }

    double width = calculateAutomaticWidth(
            dataArea, plot, domainAxis, dataset, highLowData,
            series, item, horizontal, domainEdge);

    width -= 2 * this.autoWidthGap;
    width *= this.autoWidthFactor;
    width = Math.min(width, this.maxCandleWidth);

    double volumeWidth = Math.max(
            Math.min(1, this.maxCandleWidth), width);
    double stickWidth = Math.max(
            Math.min(3, this.maxCandleWidth), width);

    return new CandleWidths(volumeWidth, stickWidth);
}

private double calculateAutomaticWidth(Rectangle2D dataArea,
                                       XYPlot plot,
                                       ValueAxis domainAxis,
                                       XYDataset dataset,
                                       OHLCDataset highLowData,
                                       int series,
                                       int item,
                                       boolean horizontal,
                                       RectangleEdge domainEdge) {

    switch (this.autoWidthMethod) {
        case WIDTHMETHOD_AVERAGE:
            return calculateAverageWidth(
                    dataArea, highLowData, series, horizontal);

        case WIDTHMETHOD_SMALLEST:
            return calculateSmallestWidth(
                    dataArea, domainAxis, highLowData, series, domainEdge);

        case WIDTHMETHOD_INTERVALDATA:
            return calculateIntervalWidth(
                    dataArea, plot, domainAxis, dataset, series, item);

        default:
            return 0.0;
    }
}

private double calculateAverageWidth(Rectangle2D dataArea,
                                     OHLCDataset dataset,
                                     int series,
                                     boolean horizontal) {

    int itemCount = dataset.getItemCount(series);
    if (horizontal) {
        return dataArea.getHeight() / itemCount;
    }
    return dataArea.getWidth() / itemCount;
}

private double calculateSmallestWidth(Rectangle2D dataArea,
                                      ValueAxis domainAxis,
                                      OHLCDataset dataset,
                                      int series,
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

private double calculateIntervalWidth(Rectangle2D dataArea,
                                      XYPlot plot,
                                      ValueAxis domainAxis,
                                      XYDataset dataset,
                                      int series,
                                      int item) {

    IntervalXYDataset intervalData = (IntervalXYDataset) dataset;
    RectangleEdge domainEdge = plot.getDomainAxisEdge();

    double start = domainAxis.valueToJava2D(
            intervalData.getStartXValue(series, item), dataArea, domainEdge);
    double end = domainAxis.valueToJava2D(
            intervalData.getEndXValue(series, item), dataArea, domainEdge);

    return Math.abs(end - start);
}

private void drawVolumeBar(Graphics2D g2,
                           Rectangle2D dataArea,
                           OHLCDataset dataset,
                           int series,
                           int item,
                           double xx,
                           double volumeWidth,
                           boolean horizontal) {

    int volume = (int) dataset.getVolumeValue(series, item);
    double volumeRatio = volume / this.maxVolume;
    double minimum = horizontal
            ? dataArea.getMinX() : dataArea.getMinY();
    double maximum = horizontal
            ? dataArea.getMaxX() : dataArea.getMaxY();
    double volumeLength = volumeRatio * (maximum - minimum);

    Rectangle2D volumeBar;
    if (horizontal) {
        volumeBar = new Rectangle2D.Double(
                minimum, xx - volumeWidth / 2,
                volumeLength, volumeWidth);
    }
    else {
        volumeBar = new Rectangle2D.Double(
                xx - volumeWidth / 2, maximum - volumeLength,
                volumeWidth, volumeLength);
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

private void drawShadow(Graphics2D g2,
                        double xx,
                        double shadowEnd,
                        double bodyEnd,
                        boolean visible,
                        boolean horizontal) {

    if (!visible) {
        return;
    }

    if (horizontal) {
        g2.draw(new Line2D.Double(shadowEnd, xx, bodyEnd, xx));
    }
    else {
        g2.draw(new Line2D.Double(xx, shadowEnd, xx, bodyEnd));
    }
}

private CandleGeometry createCandleGeometry(double xx,
                                            double yyHigh,
                                            double yyLow,
                                            double yyMinimumOpenClose,
                                            double yyMaximumOpenClose,
                                            double stickWidth,
                                            boolean horizontal) {

    double length = Math.abs(yyHigh - yyLow);
    double base = Math.min(yyHigh, yyLow);
    double halfWidth = stickWidth / 2;

    Rectangle2D body;
    Rectangle2D hotspot;

    if (horizontal) {
        body = new Rectangle2D.Double(
                yyMinimumOpenClose, xx - halfWidth,
                yyMaximumOpenClose - yyMinimumOpenClose, stickWidth);
        hotspot = new Rectangle2D.Double(
                base, xx - halfWidth, length, stickWidth);
    }
    else {
        body = new Rectangle2D.Double(
                xx - halfWidth, yyMinimumOpenClose,
                stickWidth, yyMaximumOpenClose - yyMinimumOpenClose);
        hotspot = new Rectangle2D.Double(
                xx - halfWidth, base, stickWidth, length);
    }

    return new CandleGeometry(body, hotspot);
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

private static final class CandleGeometry {

    private final Rectangle2D body;
    private final Rectangle2D hotspot;

    private CandleGeometry(Rectangle2D body, Rectangle2D hotspot) {
        this.body = body;
        this.hotspot = hotspot;
    }
}