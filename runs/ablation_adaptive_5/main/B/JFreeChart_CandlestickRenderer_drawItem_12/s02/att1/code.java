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
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();

    double x = highLowData.getXValue(series, item);
    double high = highLowData.getHighValue(series, item);
    double low = highLowData.getLowValue(series, item);
    double open = highLowData.getOpenValue(series, item);
    double close = highLowData.getCloseValue(series, item);

    double xx = domainAxis.valueToJava2D(x, dataArea, domainEdge);
    double yyHigh = rangeAxis.valueToJava2D(high, dataArea, rangeEdge);
    double yyLow = rangeAxis.valueToJava2D(low, dataArea, rangeEdge);
    double yyOpen = rangeAxis.valueToJava2D(open, dataArea, rangeEdge);
    double yyClose = rangeAxis.valueToJava2D(close, dataArea, rangeEdge);

    CandleWidths widths = calculateCandleWidths(
            dataset, highLowData, series, item, dataArea, domainAxis,
            domainEdge, horizontal);

    Paint itemPaint = getItemPaint(series, item);
    Paint outlinePaint = this.useOutlinePaint
            ? getItemOutlinePaint(series, item) : null;

    g2.setStroke(getItemStroke(series, item));

    if (this.drawVolume) {
        drawVolumeBar(g2, dataArea, highLowData, series, item, xx,
                widths.volumeWidth, horizontal);
    }

    setLinePaint(g2, itemPaint, outlinePaint);
    drawShadows(g2, xx, high, low, open, close, yyHigh, yyLow,
            yyOpen, yyClose, horizontal);

    CandleShapes shapes = createCandleShapes(
            xx, yyHigh, yyLow, yyOpen, yyClose,
            widths.stickWidth, horizontal);

    drawCandleBody(g2, shapes.body, open, close, itemPaint, outlinePaint);

    EntityCollection entities = getEntityCollection(info);
    if (entities != null) {
        addEntity(entities, shapes.hotspot, dataset, series, item, 0.0, 0.0);
    }
}

private CandleWidths calculateCandleWidths(XYDataset dataset,
                                            OHLCDataset highLowData,
                                            int series,
                                            int item,
                                            Rectangle2D dataArea,
                                            ValueAxis domainAxis,
                                            RectangleEdge domainEdge,
                                            boolean horizontal) {
    if (this.candleWidth > 0) {
        return new CandleWidths(this.candleWidth, this.candleWidth);
    }

    double width = calculateAutoWidth(dataset, highLowData, series, item,
            dataArea, domainAxis, domainEdge, horizontal);

    width -= 2 * this.autoWidthGap;
    width *= this.autoWidthFactor;
    width = Math.min(width, this.maxCandleWidth);

    double volumeWidth = Math.max(
            Math.min(1, this.maxCandleWidth), width);
    double stickWidth = Math.max(
            Math.min(3, this.maxCandleWidth), width);

    return new CandleWidths(volumeWidth, stickWidth);
}

private double calculateAutoWidth(XYDataset dataset,
                                  OHLCDataset highLowData,
                                  int series,
                                  int item,
                                  Rectangle2D dataArea,
                                  ValueAxis domainAxis,
                                  RectangleEdge domainEdge,
                                  boolean horizontal) {
    switch (this.autoWidthMethod) {
        case WIDTHMETHOD_AVERAGE:
            return calculateAverageWidth(
                    highLowData, series, dataArea, horizontal);

        case WIDTHMETHOD_SMALLEST:
            return calculateSmallestWidth(
                    highLowData, series, dataArea, domainAxis, domainEdge);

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
    double lastPosition = -1;

    for (int i = 0; i < itemCount; i++) {
        double position = domainAxis.valueToJava2D(
                dataset.getXValue(series, i), dataArea, domainEdge);
        if (lastPosition != -1) {
            width = Math.min(width, Math.abs(position - lastPosition));
        }
        lastPosition = position;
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

private void drawVolumeBar(Graphics2D g2,
                           Rectangle2D dataArea,
                           OHLCDataset dataset,
                           int series,
                           int item,
                           double xx,
                           double width,
                           boolean horizontal) {
    int volume = (int) dataset.getVolumeValue(series, item);
    double volumeRatio = volume / this.maxVolume;
    double minimum;
    double maximum;

    if (horizontal) {
        minimum = dataArea.getMinX();
        maximum = dataArea.getMaxX();
    }
    else {
        minimum = dataArea.getMinY();
        maximum = dataArea.getMaxY();
    }

    double volumeLength = volumeRatio * (maximum - minimum);
    Rectangle2D bar = createVolumeBar(
            xx, width, volumeLength, minimum, maximum, horizontal);

    Composite originalComposite = g2.getComposite();
    g2.setPaint(getVolumePaint());
    g2.setComposite(AlphaComposite.getInstance(
            AlphaComposite.SRC_OVER, 0.3f));
    g2.fill(bar);
    g2.setComposite(originalComposite);
}

private Rectangle2D createVolumeBar(double xx,
                                    double width,
                                    double length,
                                    double minimum,
                                    double maximum,
                                    boolean horizontal) {
    if (horizontal) {
        return new Rectangle2D.Double(
                minimum, xx - width / 2, length, width);
    }
    return new Rectangle2D.Double(
            xx - width / 2, maximum - length, width, length);
}

private void drawShadows(Graphics2D g2,
                         double xx,
                         double high,
                         double low,
                         double open,
                         double close,
                         double yyHigh,
                         double yyLow,
                         double yyOpen,
                         double yyClose,
                         boolean horizontal) {
    double maximumValue = Math.max(open, close);
    double minimumValue = Math.min(open, close);
    double maximumPosition = Math.max(yyOpen, yyClose);
    double minimumPosition = Math.min(yyOpen, yyClose);

    if (high > maximumValue) {
        drawShadow(g2, xx, yyHigh, maximumPosition, horizontal);
    }
    if (low < minimumValue) {
        drawShadow(g2, xx, yyLow, minimumPosition, horizontal);
    }
}

private void drawShadow(Graphics2D g2,
                        double xx,
                        double start,
                        double end,
                        boolean horizontal) {
    if (horizontal) {
        g2.draw(new Line2D.Double(start, xx, end, xx));
    }
    else {
        g2.draw(new Line2D.Double(xx, start, xx, end));
    }
}

private CandleShapes createCandleShapes(double xx,
                                        double yyHigh,
                                        double yyLow,
                                        double yyOpen,
                                        double yyClose,
                                        double width,
                                        boolean horizontal) {
    double minimumOpenClose = Math.min(yyOpen, yyClose);
    double maximumOpenClose = Math.max(yyOpen, yyClose);
    double base = Math.min(yyHigh, yyLow);
    double length = Math.abs(yyHigh - yyLow);

    if (horizontal) {
        Rectangle2D body = new Rectangle2D.Double(
                minimumOpenClose, xx - width / 2,
                maximumOpenClose - minimumOpenClose, width);
        Rectangle2D hotspot = new Rectangle2D.Double(
                base, xx - width / 2, length, width);
        return new CandleShapes(body, hotspot);
    }

    Rectangle2D body = new Rectangle2D.Double(
            xx - width / 2, minimumOpenClose,
            width, maximumOpenClose - minimumOpenClose);
    Rectangle2D hotspot = new Rectangle2D.Double(
            xx - width / 2, base, width, length);
    return new CandleShapes(body, hotspot);
}

private void drawCandleBody(Graphics2D g2,
                            Rectangle2D body,
                            double open,
                            double close,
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
    setLinePaint(g2, itemPaint, outlinePaint);
    g2.draw(body);
}

private void setLinePaint(Graphics2D g2,
                          Paint itemPaint,
                          Paint outlinePaint) {
    if (this.useOutlinePaint) {
        g2.setPaint(outlinePaint);
    }
    else {
        g2.setPaint(itemPaint);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    if (info == null) {
        return null;
    }
    return info.getOwner().getEntityCollection();
}

private static class CandleWidths {

    private final double volumeWidth;
    private final double stickWidth;

    CandleWidths(double volumeWidth, double stickWidth) {
        this.volumeWidth = volumeWidth;
        this.stickWidth = stickWidth;
    }
}

private static class CandleShapes {

    private final Rectangle2D body;
    private final Rectangle2D hotspot;

    CandleShapes(Rectangle2D body, Rectangle2D hotspot) {
        this.body = body;
        this.hotspot = hotspot;
    }
}