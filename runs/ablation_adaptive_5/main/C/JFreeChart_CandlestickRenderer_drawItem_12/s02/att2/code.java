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

    double xx = domainAxis.valueToJava2D(x, dataArea, domainEdge);
    double yyHigh = rangeAxis.valueToJava2D(high, dataArea, rangeEdge);
    double yyLow = rangeAxis.valueToJava2D(low, dataArea, rangeEdge);
    double yyOpen = rangeAxis.valueToJava2D(open, dataArea, rangeEdge);
    double yyClose = rangeAxis.valueToJava2D(close, dataArea, rangeEdge);

    double baseWidth = calculateCandleWidth(
            dataset, ohlcData, series, item, horizontal, dataArea,
            domainAxis, domainEdge);
    double volumeWidth = calculateVolumeWidth(baseWidth);
    double stickWidth = calculateStickWidth(baseWidth);

    Paint itemPaint = getItemPaint(series, item);
    Paint outlinePaint = null;
    if (this.useOutlinePaint) {
        outlinePaint = getItemOutlinePaint(series, item);
    }

    g2.setStroke(getItemStroke(series, item));

    if (this.drawVolume) {
        drawVolumeBar(g2, dataArea, horizontal, xx, volumeWidth,
                ohlcData.getVolumeValue(series, item));
    }

    setCandleOutlinePaint(g2, itemPaint, outlinePaint);
    drawWicks(g2, horizontal, xx, high, low, open, close,
            yyHigh, yyLow, yyOpen, yyClose);

    Rectangle2D body = createCandleBody(
            horizontal, xx, yyOpen, yyClose, stickWidth);
    Rectangle2D hotspot = createCandleHotspot(
            horizontal, xx, yyHigh, yyLow, stickWidth);

    drawCandleBody(g2, body, open, close, itemPaint, outlinePaint);

    if (info != null) {
        EntityCollection entities = info.getOwner().getEntityCollection();
        if (entities != null) {
            addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
        }
    }
}

private double calculateCandleWidth(XYDataset dataset,
                                    OHLCDataset ohlcData,
                                    int series,
                                    int item,
                                    boolean horizontal,
                                    Rectangle2D dataArea,
                                    ValueAxis domainAxis,
                                    RectangleEdge domainEdge) {

    if (this.candleWidth > 0) {
        return this.candleWidth;
    }

    double width = calculateAutomaticWidth(
            dataset, ohlcData, series, item, horizontal, dataArea,
            domainAxis, domainEdge);
    width -= 2 * this.autoWidthGap;
    width *= this.autoWidthFactor;
    return Math.min(width, this.maxCandleWidth);
}

private double calculateAutomaticWidth(XYDataset dataset,
                                       OHLCDataset ohlcData,
                                       int series,
                                       int item,
                                       boolean horizontal,
                                       Rectangle2D dataArea,
                                       ValueAxis domainAxis,
                                       RectangleEdge domainEdge) {

    if (this.autoWidthMethod == WIDTHMETHOD_AVERAGE) {
        int itemCount = ohlcData.getItemCount(series);
        if (horizontal) {
            return dataArea.getHeight() / itemCount;
        }
        return dataArea.getWidth() / itemCount;
    }

    if (this.autoWidthMethod == WIDTHMETHOD_SMALLEST) {
        return calculateSmallestWidth(
                ohlcData, series, dataArea, domainAxis, domainEdge);
    }

    if (this.autoWidthMethod == WIDTHMETHOD_INTERVALDATA) {
        IntervalXYDataset intervalData = (IntervalXYDataset) dataset;
        double start = domainAxis.valueToJava2D(
                intervalData.getStartXValue(series, item),
                dataArea, domainEdge);
        double end = domainAxis.valueToJava2D(
                intervalData.getEndXValue(series, item),
                dataArea, domainEdge);
        return Math.abs(end - start);
    }

    return 0.0;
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

private double calculateVolumeWidth(double baseWidth) {
    if (this.candleWidth > 0) {
        return baseWidth;
    }
    return Math.max(Math.min(1, this.maxCandleWidth), baseWidth);
}

private double calculateStickWidth(double baseWidth) {
    if (this.candleWidth > 0) {
        return baseWidth;
    }
    return Math.max(Math.min(3, this.maxCandleWidth), baseWidth);
}

private void drawVolumeBar(Graphics2D g2,
                           Rectangle2D dataArea,
                           boolean horizontal,
                           double xx,
                           double volumeWidth,
                           double volumeValue) {

    int volume = (int) volumeValue;
    double volumeHeight = volume / this.maxVolume;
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

    double length = volumeHeight * (maximum - minimum);
    Rectangle2D bar;

    if (horizontal) {
        bar = new Rectangle2D.Double(
                minimum, xx - volumeWidth / 2, length, volumeWidth);
    }
    else {
        bar = new Rectangle2D.Double(
                xx - volumeWidth / 2, maximum - length,
                volumeWidth, length);
    }

    g2.setPaint(getVolumePaint());
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(
            AlphaComposite.SRC_OVER, 0.3f));
    g2.fill(bar);
    g2.setComposite(originalComposite);
}

private void drawWicks(Graphics2D g2,
                       boolean horizontal,
                       double xx,
                       double high,
                       double low,
                       double open,
                       double close,
                       double yyHigh,
                       double yyLow,
                       double yyOpen,
                       double yyClose) {

    double maximumOpenClose = Math.max(open, close);
    double minimumOpenClose = Math.min(open, close);
    double yyMaximumOpenClose = Math.max(yyOpen, yyClose);
    double yyMinimumOpenClose = Math.min(yyOpen, yyClose);

    if (high > maximumOpenClose) {
        drawWick(g2, horizontal, xx, yyHigh, yyMaximumOpenClose);
    }

    if (low < minimumOpenClose) {
        drawWick(g2, horizontal, xx, yyLow, yyMinimumOpenClose);
    }
}

private void drawWick(Graphics2D g2,
                      boolean horizontal,
                      double xx,
                      double start,
                      double end) {

    if (horizontal) {
        g2.draw(new Line2D.Double(start, xx, end, xx));
    }
    else {
        g2.draw(new Line2D.Double(xx, start, xx, end));
    }
}

private Rectangle2D createCandleBody(boolean horizontal,
                                     double xx,
                                     double yyOpen,
                                     double yyClose,
                                     double width) {

    double minimum = Math.min(yyOpen, yyClose);
    double maximum = Math.max(yyOpen, yyClose);

    if (horizontal) {
        return new Rectangle2D.Double(
                minimum, xx - width / 2, maximum - minimum, width);
    }

    return new Rectangle2D.Double(
            xx - width / 2, minimum, width, maximum - minimum);
}

private Rectangle2D createCandleHotspot(boolean horizontal,
                                        double xx,
                                        double yyHigh,
                                        double yyLow,
                                        double width) {

    double base = Math.min(yyHigh, yyLow);
    double length = Math.abs(yyHigh - yyLow);

    if (horizontal) {
        return new Rectangle2D.Double(
                base, xx - width / 2, length, width);
    }

    return new Rectangle2D.Double(
            xx - width / 2, base, width, length);
}

private void drawCandleBody(Graphics2D g2,
                            Rectangle2D body,
                            double open,
                            double close,
                            Paint itemPaint,
                            Paint outlinePaint) {

    Paint bodyPaint;
    if (close > open) {
        bodyPaint = this.upPaint;
    }
    else {
        bodyPaint = this.downPaint;
    }

    if (bodyPaint == null) {
        bodyPaint = itemPaint;
    }

    g2.setPaint(bodyPaint);
    g2.fill(body);

    setCandleOutlinePaint(g2, itemPaint, outlinePaint);
    g2.draw(body);
}

private void setCandleOutlinePaint(Graphics2D g2,
                                   Paint itemPaint,
                                   Paint outlinePaint) {

    if (this.useOutlinePaint) {
        g2.setPaint(outlinePaint);
    }
    else {
        g2.setPaint(itemPaint);
    }
}