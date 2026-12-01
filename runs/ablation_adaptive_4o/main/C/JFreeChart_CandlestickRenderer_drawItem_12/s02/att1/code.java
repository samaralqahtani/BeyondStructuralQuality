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
    g2.setStroke(getItemStroke(series, item));

    if (this.drawVolume) {
        drawVolume(g2, highLowData, series, item, dataArea, xx, volumeWidth, plot.getOrientation());
    }

    drawCandlestick(g2, xx, yyHigh, yyLow, yyOpen, yyClose, yHigh, yLow, yOpen, yClose, stickWidth, itemPaint, outlinePaint, entities, dataset, series, item);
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
    xxWidth = Math.max(Math.min(xxWidth, this.maxCandleWidth), 1);
    return new double[]{xxWidth, Math.max(Math.min(xxWidth, this.maxCandleWidth), 3)};
}

private double calculateAutoWidth(Rectangle2D dataArea, OHLCDataset highLowData, int series, int item, ValueAxis domainAxis, XYPlot plot) {
    double xxWidth = 0;
    int itemCount = highLowData.getItemCount(series);

    switch (this.autoWidthMethod) {
        case WIDTHMETHOD_AVERAGE:
            xxWidth = calculateAverageWidth(dataArea, itemCount, plot.getOrientation());
            break;
        case WIDTHMETHOD_SMALLEST:
            xxWidth = calculateSmallestWidth(dataArea, highLowData, series, domainAxis, plot.getDomainAxisEdge());
            break;
        case WIDTHMETHOD_INTERVALDATA:
            xxWidth = calculateIntervalWidth(dataArea, (IntervalXYDataset) highLowData, series, item, domainAxis, plot.getDomainAxisEdge());
            break;
    }

    xxWidth -= 2 * this.autoWidthGap;
    xxWidth *= this.autoWidthFactor;
    return xxWidth;
}

private double calculateAverageWidth(Rectangle2D dataArea, int itemCount, PlotOrientation orientation) {
    return (orientation == PlotOrientation.HORIZONTAL ? dataArea.getHeight() : dataArea.getWidth()) / itemCount;
}

private double calculateSmallestWidth(Rectangle2D dataArea, OHLCDataset highLowData, int series, ValueAxis domainAxis, RectangleEdge domainEdge) {
    double lastPos = -1;
    double xxWidth = dataArea.getWidth();
    int itemCount = highLowData.getItemCount(series);

    for (int i = 0; i < itemCount; i++) {
        double pos = domainAxis.valueToJava2D(highLowData.getXValue(series, i), dataArea, domainEdge);
        if (lastPos != -1) {
            xxWidth = Math.min(xxWidth, Math.abs(pos - lastPos));
        }
        lastPos = pos;
    }
    return xxWidth;
}

private double calculateIntervalWidth(Rectangle2D dataArea, IntervalXYDataset intervalXYData, int series, int item, ValueAxis domainAxis, RectangleEdge domainEdge) {
    double startPos = domainAxis.valueToJava2D(intervalXYData.getStartXValue(series, item), dataArea, domainEdge);
    double endPos = domainAxis.valueToJava2D(intervalXYData.getEndXValue(series, item), dataArea, domainEdge);
    return Math.abs(endPos - startPos);
}

private void drawVolume(Graphics2D g2, OHLCDataset highLowData, int series, int item, Rectangle2D dataArea, double xx, double volumeWidth, PlotOrientation orientation) {
    int volume = (int) highLowData.getVolumeValue(series, item);
    double volumeHeight = volume / this.maxVolume;

    double min = (orientation == PlotOrientation.HORIZONTAL) ? dataArea.getMinX() : dataArea.getMinY();
    double max = (orientation == PlotOrientation.HORIZONTAL) ? dataArea.getMaxX() : dataArea.getMaxY();
    double zzVolume = volumeHeight * (max - min);

    g2.setPaint(getVolumePaint());
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.3f));

    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.fill(new Rectangle2D.Double(min, xx - volumeWidth / 2, zzVolume, volumeWidth));
    } else {
        g2.fill(new Rectangle2D.Double(xx - volumeWidth / 2, max - zzVolume, volumeWidth, zzVolume));
    }

    g2.setComposite(originalComposite);
}

private void drawCandlestick(Graphics2D g2, double xx, double yyHigh, double yyLow, double yyOpen, double yyClose, double yHigh, double yLow, double yOpen, double yClose, double stickWidth, Paint itemPaint, Paint outlinePaint, EntityCollection entities, XYDataset dataset, int series, int item) {
    double yyMaxOpenClose = Math.max(yyOpen, yyClose);
    double yyMinOpenClose = Math.min(yyOpen, yyClose);
    double maxOpenClose = Math.max(yOpen, yClose);
    double minOpenClose = Math.min(yOpen, yClose);

    drawShadows(g2, xx, yyHigh, yyLow, yyMaxOpenClose, yyMinOpenClose, yHigh, yLow, maxOpenClose, minOpenClose);

    Rectangle2D body = createBody(xx, yyMinOpenClose, yyMaxOpenClose, stickWidth, g2.getStroke());
    fillBody(g2, body, yClose > yOpen, itemPaint);

    if (this.useOutlinePaint) {
        g2.setPaint(outlinePaint);
    } else {
        g2.setPaint(itemPaint);
    }
    g2.draw(body);

    if (entities != null) {
        addEntity(entities, body, dataset, series, item, 0.0, 0.0);
    }
}

private void drawShadows(Graphics2D g2, double xx, double yyHigh, double yyLow, double yyMaxOpenClose, double yyMinOpenClose, double yHigh, double yLow, double maxOpenClose, double minOpenClose) {
    if (yHigh > maxOpenClose) {
        g2.draw(new Line2D.Double(xx, yyHigh, xx, yyMaxOpenClose));
    }
    if (yLow < minOpenClose) {
        g2.draw(new Line2D.Double(xx, yyLow, xx, yyMinOpenClose));
    }
}

private Rectangle2D createBody(double xx, double yyMinOpenClose, double yyMaxOpenClose, double stickWidth, Stroke stroke) {
    return new Rectangle2D.Double(xx - stickWidth / 2, yyMinOpenClose, stickWidth, yyMaxOpenClose - yyMinOpenClose);
}

private void fillBody(Graphics2D g2, Rectangle2D body, boolean isUp, Paint itemPaint) {
    g2.setPaint(isUp ? (this.upPaint != null ? this.upPaint : itemPaint) : (this.downPaint != null ? this.downPaint : itemPaint));
    g2.fill(body);
}