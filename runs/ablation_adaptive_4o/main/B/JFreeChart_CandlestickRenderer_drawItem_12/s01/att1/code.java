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

    g2.setPaint(this.useOutlinePaint ? outlinePaint : itemPaint);

    drawShadows(g2, yHigh, yLow, yOpen, yClose, yyHigh, yyLow, yyOpen, yyClose, xx, plot.getOrientation());
    drawBody(g2, yOpen, yClose, yyOpen, yyClose, xx, stickWidth, itemPaint, outlinePaint, plot.getOrientation());

    if (entities != null) {
        addEntity(entities, createHotspot(xx, yyHigh, yyLow, stickWidth, plot.getOrientation()), dataset, series, item, 0.0, 0.0);
    }
}

private boolean isValidOrientation(PlotOrientation orientation) {
    return orientation == PlotOrientation.HORIZONTAL || orientation == PlotOrientation.VERTICAL;
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return (info != null) ? info.getOwner().getEntityCollection() : null;
}

private double[] calculateWidths(Rectangle2D dataArea, OHLCDataset dataset, int series, int item, ValueAxis domainAxis, XYPlot plot) {
    if (this.candleWidth > 0) {
        return new double[]{this.candleWidth, this.candleWidth};
    }

    double xxWidth = calculateAutoWidth(dataArea, dataset, series, item, domainAxis, plot);
    xxWidth = Math.min(xxWidth * this.autoWidthFactor - 2 * this.autoWidthGap, this.maxCandleWidth);
    return new double[]{Math.max(1, xxWidth), Math.max(3, xxWidth)};
}

private double calculateAutoWidth(Rectangle2D dataArea, OHLCDataset dataset, int series, int item, ValueAxis domainAxis, XYPlot plot) {
    switch (this.autoWidthMethod) {
        case WIDTHMETHOD_AVERAGE:
            return calculateAverageWidth(dataArea, dataset, series, plot.getOrientation());
        case WIDTHMETHOD_SMALLEST:
            return calculateSmallestWidth(dataArea, dataset, series, domainAxis, plot.getDomainAxisEdge());
        case WIDTHMETHOD_INTERVALDATA:
            return calculateIntervalWidth(dataArea, (IntervalXYDataset) dataset, series, item, domainAxis, plot.getDomainAxisEdge());
        default:
            return 0;
    }
}

private double calculateAverageWidth(Rectangle2D dataArea, OHLCDataset dataset, int series, PlotOrientation orientation) {
    int itemCount = dataset.getItemCount(series);
    return orientation == PlotOrientation.HORIZONTAL ? dataArea.getHeight() / itemCount : dataArea.getWidth() / itemCount;
}

private double calculateSmallestWidth(Rectangle2D dataArea, OHLCDataset dataset, int series, ValueAxis domainAxis, RectangleEdge domainEdge) {
    int itemCount = dataset.getItemCount(series);
    double lastPos = -1;
    double smallestWidth = dataArea.getWidth();
    for (int i = 0; i < itemCount; i++) {
        double pos = domainAxis.valueToJava2D(dataset.getXValue(series, i), dataArea, domainEdge);
        if (lastPos != -1) {
            smallestWidth = Math.min(smallestWidth, Math.abs(pos - lastPos));
        }
        lastPos = pos;
    }
    return smallestWidth;
}

private double calculateIntervalWidth(Rectangle2D dataArea, IntervalXYDataset dataset, int series, int item, ValueAxis domainAxis, RectangleEdge domainEdge) {
    double startPos = domainAxis.valueToJava2D(dataset.getStartXValue(series, item), dataArea, domainEdge);
    double endPos = domainAxis.valueToJava2D(dataset.getEndXValue(series, item), dataArea, domainEdge);
    return Math.abs(endPos - startPos);
}

private void drawVolume(Graphics2D g2, OHLCDataset dataset, int series, int item, Rectangle2D dataArea, double xx, double volumeWidth, PlotOrientation orientation) {
    int volume = (int) dataset.getVolumeValue(series, item);
    double volumeHeight = volume / this.maxVolume;

    double min = orientation == PlotOrientation.HORIZONTAL ? dataArea.getMinX() : dataArea.getMinY();
    double max = orientation == PlotOrientation.HORIZONTAL ? dataArea.getMaxX() : dataArea.getMaxY();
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

private void drawShadows(Graphics2D g2, double yHigh, double yLow, double yOpen, double yClose, double yyHigh, double yyLow, double yyOpen, double yyClose, double xx, PlotOrientation orientation) {
    double yyMaxOpenClose = Math.max(yyOpen, yyClose);
    double yyMinOpenClose = Math.min(yyOpen, yyClose);
    double maxOpenClose = Math.max(yOpen, yClose);
    double minOpenClose = Math.min(yOpen, yClose);

    if (yHigh > maxOpenClose) {
        drawLine(g2, yyHigh, xx, yyMaxOpenClose, xx, orientation);
    }
    if (yLow < minOpenClose) {
        drawLine(g2, yyLow, xx, yyMinOpenClose, xx, orientation);
    }
}

private void drawLine(Graphics2D g2, double x1, double y1, double x2, double y2, PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(x1, y1, x2, y2));
    } else {
        g2.draw(new Line2D.Double(y1, x1, y2, x2));
    }
}

private void drawBody(Graphics2D g2, double yOpen, double yClose, double yyOpen, double yyClose, double xx, double stickWidth, Paint itemPaint, Paint outlinePaint, PlotOrientation orientation) {
    Rectangle2D body = createBody(xx, yyOpen, yyClose, stickWidth, orientation);
    g2.setPaint(yClose > yOpen ? (this.upPaint != null ? this.upPaint : itemPaint) : (this.downPaint != null ? this.downPaint : itemPaint));
    g2.fill(body);
    g2.setPaint(this.useOutlinePaint ? outlinePaint : itemPaint);
    g2.draw(body);
}

private Rectangle2D createBody(double xx, double yyOpen, double yyClose, double stickWidth, PlotOrientation orientation) {
    double yyMaxOpenClose = Math.max(yyOpen, yyClose);
    double yyMinOpenClose = Math.min(yyOpen, yyClose);
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(yyMinOpenClose, xx - stickWidth / 2, yyMaxOpenClose - yyMinOpenClose, stickWidth);
    } else {
        return new Rectangle2D.Double(xx - stickWidth / 2, yyMinOpenClose, stickWidth, yyMaxOpenClose - yyMinOpenClose);
    }
}

private Rectangle2D createHotspot(double xx, double yyHigh, double yyLow, double stickWidth, PlotOrientation orientation) {
    double length = Math.abs(yyHigh - yyLow);
    double base = Math.min(yyHigh, yyLow);
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(base, xx - stickWidth / 2, length, stickWidth);
    } else {
        return new Rectangle2D.Double(xx - stickWidth / 2, base, stickWidth, length);
    }
}