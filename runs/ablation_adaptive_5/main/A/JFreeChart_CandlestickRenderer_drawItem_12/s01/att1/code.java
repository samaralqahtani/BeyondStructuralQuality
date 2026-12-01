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
    EntityCollection entities = getEntityCollection(info);
    OHLCDataset highLowData = (OHLCDataset) dataset;

    double x = highLowData.getXValue(series, item);
    double yHigh = highLowData.getHighValue(series, item);
    double yLow = highLowData.getLowValue(series, item);
    double yOpen = highLowData.getOpenValue(series, item);
    double yClose = highLowData.getCloseValue(series, item);

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();

    double xx = domainAxis.valueToJava2D(x, dataArea, domainEdge);
    double yyHigh = rangeAxis.valueToJava2D(yHigh, dataArea, rangeEdge);
    double yyLow = rangeAxis.valueToJava2D(yLow, dataArea, rangeEdge);
    double yyOpen = rangeAxis.valueToJava2D(yOpen, dataArea, rangeEdge);
    double yyClose = rangeAxis.valueToJava2D(yClose, dataArea, rangeEdge);

    double[] widths = calculateCandleWidths(
            dataset, highLowData, series, item, dataArea, domainAxis,
            domainEdge, horizontal);
    double volumeWidth = widths[0];
    double stickWidth = widths[1];

    Paint itemPaint = getItemPaint(series, item);
    Paint outlinePaint = this.useOutlinePaint
            ? getItemOutlinePaint(series, item) : null;

    g2.setStroke(getItemStroke(series, item));

    if (this.drawVolume) {
        drawVolume(g2, dataArea, highLowData, series, item, xx,
                volumeWidth, horizontal);
    }

    g2.setPaint(this.useOutlinePaint ? outlinePaint : itemPaint);

    double yyMaxOpenClose = Math.max(yyOpen, yyClose);
    double yyMinOpenClose = Math.min(yyOpen, yyClose);

    drawShadows(g2, xx, yHigh, yLow, yOpen, yClose, yyHigh, yyLow,
            yyMaxOpenClose, yyMinOpenClose, horizontal);

    Rectangle2D body = createCandleRectangle(
            xx, yyMinOpenClose, yyMaxOpenClose, stickWidth, horizontal);
    Rectangle2D hotspot = createCandleRectangle(
            xx, Math.min(yyHigh, yyLow), Math.max(yyHigh, yyLow),
            stickWidth, horizontal);

    Paint bodyPaint = yClose > yOpen ? this.upPaint : this.downPaint;
    g2.setPaint(bodyPaint != null ? bodyPaint : itemPaint);
    g2.fill(body);

    g2.setPaint(this.useOutlinePaint ? outlinePaint : itemPaint);
    g2.draw(body);

    if (entities != null) {
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return info != null ? info.getOwner().getEntityCollection() : null;
}

private double[] calculateCandleWidths(XYDataset dataset,
                                       OHLCDataset highLowData,
                                       int series,
                                       int item,
                                       Rectangle2D dataArea,
                                       ValueAxis domainAxis,
                                       RectangleEdge domainEdge,
                                       boolean horizontal) {
    if (this.candleWidth > 0) {
        return new double[] {this.candleWidth, this.candleWidth};
    }

    double width = calculateAutomaticWidth(
            dataset, highLowData, series, item, dataArea, domainAxis,
            domainEdge, horizontal);

    width -= 2 * this.autoWidthGap;
    width *= this.autoWidthFactor;
    width = Math.min(width, this.maxCandleWidth);

    double volumeWidth = Math.max(
            Math.min(1, this.maxCandleWidth), width);
    double stickWidth = Math.max(
            Math.min(3, this.maxCandleWidth), width);

    return new double[] {volumeWidth, stickWidth};
}

private double calculateAutomaticWidth(XYDataset dataset,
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
    double smallestWidth = dataArea.getWidth();
    double previousPosition = -1;

    for (int i = 0; i < itemCount; i++) {
        double position = domainAxis.valueToJava2D(
                dataset.getXValue(series, i), dataArea, domainEdge);
        if (previousPosition != -1) {
            smallestWidth = Math.min(
                    smallestWidth, Math.abs(position - previousPosition));
        }
        previousPosition = position;
    }

    return smallestWidth;
}

private double calculateIntervalWidth(IntervalXYDataset dataset,
                                      int series,
                                      int item,
                                      Rectangle2D dataArea,
                                      ValueAxis domainAxis,
                                      RectangleEdge domainEdge) {
    double startPosition = domainAxis.valueToJava2D(
            dataset.getStartXValue(series, item), dataArea, domainEdge);
    double endPosition = domainAxis.valueToJava2D(
            dataset.getEndXValue(series, item), dataArea, domainEdge);
    return Math.abs(endPosition - startPosition);
}

private void drawVolume(Graphics2D g2,
                        Rectangle2D dataArea,
                        OHLCDataset dataset,
                        int series,
                        int item,
                        double xx,
                        double volumeWidth,
                        boolean horizontal) {
    int volume = (int) dataset.getVolumeValue(series, item);
    double volumeHeight = volume / this.maxVolume;

    double min = horizontal ? dataArea.getMinX() : dataArea.getMinY();
    double max = horizontal ? dataArea.getMaxX() : dataArea.getMaxY();
    double renderedHeight = volumeHeight * (max - min);

    Rectangle2D volumeBar = horizontal
            ? new Rectangle2D.Double(
                    min, xx - volumeWidth / 2, renderedHeight, volumeWidth)
            : new Rectangle2D.Double(
                    xx - volumeWidth / 2, max - renderedHeight,
                    volumeWidth, renderedHeight);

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
                         double xx,
                         double yHigh,
                         double yLow,
                         double yOpen,
                         double yClose,
                         double yyHigh,
                         double yyLow,
                         double yyMaxOpenClose,
                         double yyMinOpenClose,
                         boolean horizontal) {
    if (yHigh > Math.max(yOpen, yClose)) {
        drawShadow(g2, xx, yyHigh, yyMaxOpenClose, horizontal);
    }

    if (yLow < Math.min(yOpen, yClose)) {
        drawShadow(g2, xx, yyLow, yyMinOpenClose, horizontal);
    }
}

private void drawShadow(Graphics2D g2,
                        double xx,
                        double start,
                        double end,
                        boolean horizontal) {
    Line2D shadow = horizontal
            ? new Line2D.Double(start, xx, end, xx)
            : new Line2D.Double(xx, start, xx, end);
    g2.draw(shadow);
}

private Rectangle2D createCandleRectangle(double xx,
                                          double start,
                                          double end,
                                          double width,
                                          boolean horizontal) {
    double length = end - start;
    return horizontal
            ? new Rectangle2D.Double(start, xx - width / 2, length, width)
            : new Rectangle2D.Double(xx - width / 2, start, width, length);
}