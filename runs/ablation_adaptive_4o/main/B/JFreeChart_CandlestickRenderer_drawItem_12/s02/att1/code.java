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

    if (!isValidOrientation(plot.getOrientation())) {
        return;
    }

    EntityCollection entities = getEntityCollection(info);

    OHLCDataset highLowData = (OHLCDataset) dataset;
    double x = highLowData.getXValue(series, item);
    double yHigh = highLowData.getHighValue(series, item);
    double yLow = highLowData.getLowValue(series, item);
    double yOpen = highLowData.getOpenValue(series, item);
    double yClose = highLowData.getCloseValue(series, item);

    double xx = domainAxis.valueToJava2D(x, dataArea, plot.getDomainAxisEdge());
    double yyHigh = rangeAxis.valueToJava2D(yHigh, dataArea, plot.getRangeAxisEdge());
    double yyLow = rangeAxis.valueToJava2D(yLow, dataArea, plot.getRangeAxisEdge());
    double yyOpen = rangeAxis.valueToJava2D(yOpen, dataArea, plot.getRangeAxisEdge());
    double yyClose = rangeAxis.valueToJava2D(yClose, dataArea, plot.getRangeAxisEdge());

    double[] widths = calculateWidths(dataArea, highLowData, series, item, domainAxis, plot);
    double volumeWidth = widths[0];
    double stickWidth = widths[1];

    Paint itemPaint = getItemPaint(series, item);
    Paint outlinePaint = this.useOutlinePaint ? getItemOutlinePaint(series, item) : null;
    Stroke itemStroke = getItemStroke(series, item);

    g2.setStroke(itemStroke);

    if (this.drawVolume) {
        drawVolume(g2, highLowData, series, item, dataArea, xx, volumeWidth);
    }

    g2.setPaint(this.useOutlinePaint ? outlinePaint : itemPaint);

    drawShadows(g2, plot.getOrientation(), yHigh, yLow, yOpen, yClose, xx, yyHigh, yyLow, yyOpen, yyClose);

    drawCandleBody(g2, yOpen, yClose, xx, yyOpen, yyClose, stickWidth, itemPaint, outlinePaint);

    if (entities != null) {
        addEntity(entities, createHotspot(plot.getOrientation(), xx, yyHigh, yyLow, stickWidth), dataset, series, item, 0.0, 0.0);
    }
}

private boolean isValidOrientation(PlotOrientation orientation) {
    return orientation == PlotOrientation.HORIZONTAL || orientation == PlotOrientation.VERTICAL;
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return (info != null) ? info.getOwner().getEntityCollection() : null;
}

private double[] calculateWidths(Rectangle2D dataArea, OHLCDataset highLowData, int series, int item, ValueAxis domainAxis, XYPlot plot) {
    if (this.candleWidth > 0) {
        return new double[]{this.candleWidth, this.candleWidth};
    }

    double xxWidth = calculateAutoWidth(dataArea, highLowData, series, item, domainAxis, plot);
    xxWidth = adjustWidth(xxWidth);
    return new double[]{
            Math.max(Math.min(1, this.maxCandleWidth), xxWidth),
            Math.max(Math.min(3, this.maxCandleWidth), xxWidth)
    };
}

private double calculateAutoWidth(Rectangle2D dataArea, OHLCDataset highLowData, int series, int item, ValueAxis domainAxis, XYPlot plot) {
    switch (this.autoWidthMethod) {
        case WIDTHMETHOD_AVERAGE:
            return calculateAverageWidth(dataArea, highLowData, series, plot.getOrientation());
        case WIDTHMETHOD_SMALLEST:
            return calculateSmallestWidth(dataArea, highLowData, series, domainAxis, plot.getDomainAxisEdge());
        case WIDTHMETHOD_INTERVALDATA:
            return calculateIntervalWidth(dataArea, (IntervalXYDataset) highLowData, series, item, domainAxis, plot.getDomainAxisEdge());
        default:
            return 0;
    }
}

private double calculateAverageWidth(Rectangle2D dataArea, OHLCDataset highLowData, int series, PlotOrientation orientation) {
    int itemCount = highLowData.getItemCount(series);
    return (orientation == PlotOrientation.HORIZONTAL ? dataArea.getHeight() : dataArea.getWidth()) / itemCount;
}

private double calculateSmallestWidth(Rectangle2D dataArea, OHLCDataset highLowData, int series, ValueAxis domainAxis, RectangleEdge domainEdge) {
    int itemCount = highLowData.getItemCount(series);
    double lastPos = -1;
    double smallestWidth = dataArea.getWidth();
    for (int i = 0; i < itemCount; i++) {
        double pos = domainAxis.valueToJava2D(highLowData.getXValue(series, i), dataArea, domainEdge);
        if (lastPos != -1) {
            smallestWidth = Math.min(smallestWidth, Math.abs(pos - lastPos));
        }
        lastPos = pos;
    }
    return smallestWidth;
}

private double calculateIntervalWidth(Rectangle2D dataArea, IntervalXYDataset intervalXYData, int series, int item, ValueAxis domainAxis, RectangleEdge domainEdge) {
    double startPos = domainAxis.valueToJava2D(intervalXYData.getStartXValue(series, item), dataArea, domainEdge);
    double endPos = domainAxis.valueToJava2D(intervalXYData.getEndXValue(series, item), dataArea, domainEdge);
    return Math.abs(endPos - startPos);
}

private double adjustWidth(double xxWidth) {
    xxWidth -= 2 * this.autoWidthGap;
    xxWidth *= this.autoWidthFactor;
    return Math.min(xxWidth, this.maxCandleWidth);
}

private void drawVolume(Graphics2D g2, OHLCDataset highLowData, int series, int item, Rectangle2D dataArea, double xx, double volumeWidth) {
    int volume = (int) highLowData.getVolumeValue(series, item);
    double volumeHeight = volume / this.maxVolume;

    double min = dataArea.getMinY();
    double max = dataArea.getMaxY();
    double zzVolume = volumeHeight * (max - min);

    g2.setPaint(getVolumePaint());
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.3f));
    g2.fill(new Rectangle2D.Double(xx - volumeWidth / 2, max - zzVolume, volumeWidth, zzVolume));
    g2.setComposite(originalComposite);
}

private void drawShadows(Graphics2D g2, PlotOrientation orientation, double yHigh, double yLow, double yOpen, double yClose, double xx, double yyHigh, double yyLow, double yyOpen, double yyClose) {
    double yyMaxOpenClose = Math.max(yyOpen, yyClose);
    double yyMinOpenClose = Math.min(yyOpen, yyClose);

    if (yHigh > Math.max(yOpen, yClose)) {
        drawLine(g2, orientation, xx, yyHigh, yyMaxOpenClose);
    }
    if (yLow < Math.min(yOpen, yClose)) {
        drawLine(g2, orientation, xx, yyLow, yyMinOpenClose);
    }
}

private void drawLine(Graphics2D g2, PlotOrientation orientation, double xx, double yy1, double yy2) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(yy1, xx, yy2, xx));
    } else {
        g2.draw(new Line2D.Double(xx, yy1, xx, yy2));
    }
}

private void drawCandleBody(Graphics2D g2, double yOpen, double yClose, double xx, double yyOpen, double yyClose, double stickWidth, Paint itemPaint, Paint outlinePaint) {
    Rectangle2D body = new Rectangle2D.Double(xx - stickWidth / 2, Math.min(yyOpen, yyClose), stickWidth, Math.abs(yyOpen - yyClose));
    g2.setPaint(yClose > yOpen ? (this.upPaint != null ? this.upPaint : itemPaint) : (this.downPaint != null ? this.downPaint : itemPaint));
    g2.fill(body);
    g2.setPaint(this.useOutlinePaint ? outlinePaint : itemPaint);
    g2.draw(body);
}

private Rectangle2D createHotspot(PlotOrientation orientation, double xx, double yyHigh, double yyLow, double stickWidth) {
    double length = Math.abs(yyHigh - yyLow);
    double base = Math.min(yyHigh, yyLow);
    return orientation == PlotOrientation.HORIZONTAL
            ? new Rectangle2D.Double(base, xx - stickWidth / 2, length, stickWidth)
            : new Rectangle2D.Double(xx - stickWidth / 2, base, stickWidth, length);
}