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

    boolean horiz = plot.getOrientation() == PlotOrientation.HORIZONTAL;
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

    double[] widths = calculateWidths(dataArea, domainAxis, highLowData, series, item, horiz);
    double volumeWidth = widths[0];
    double stickWidth = widths[1];

    Paint itemPaint = getItemPaint(series, item);
    Paint outlinePaint = this.useOutlinePaint ? getItemOutlinePaint(series, item) : null;
    Stroke itemStroke = getItemStroke(series, item);

    g2.setStroke(itemStroke);

    if (this.drawVolume) {
        drawVolume(g2, highLowData, series, item, dataArea, xx, volumeWidth, horiz);
    }

    g2.setPaint(this.useOutlinePaint ? outlinePaint : itemPaint);

    drawShadows(g2, horiz, yHigh, yLow, yyHigh, yyLow, yyOpen, yyClose, yOpen, yClose, xx);

    drawBody(g2, horiz, yOpen, yClose, yyOpen, yyClose, yyHigh, yyLow, xx, stickWidth, itemPaint, outlinePaint);

    if (entities != null) {
        addEntity(entities, createHotspot(horiz, yyHigh, yyLow, yyOpen, yyClose, xx, stickWidth), dataset, series, item, 0.0, 0.0);
    }
}

private boolean isValidOrientation(PlotOrientation orientation) {
    return orientation == PlotOrientation.HORIZONTAL || orientation == PlotOrientation.VERTICAL;
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return (info != null) ? info.getOwner().getEntityCollection() : null;
}

private double[] calculateWidths(Rectangle2D dataArea, ValueAxis domainAxis, OHLCDataset dataset, int series, int item, boolean horiz) {
    if (this.candleWidth > 0) {
        return new double[]{this.candleWidth, this.candleWidth};
    }

    double xxWidth = calculateAutoWidth(dataArea, domainAxis, dataset, series, item, horiz);
    xxWidth = Math.min(xxWidth, this.maxCandleWidth);
    double volumeWidth = Math.max(Math.min(1, this.maxCandleWidth), xxWidth);
    double stickWidth = Math.max(Math.min(3, this.maxCandleWidth), xxWidth);

    return new double[]{volumeWidth, stickWidth};
}

private double calculateAutoWidth(Rectangle2D dataArea, ValueAxis domainAxis, OHLCDataset dataset, int series, int item, boolean horiz) {
    double xxWidth = 0;
    int itemCount = dataset.getItemCount(series);

    switch (this.autoWidthMethod) {
        case WIDTHMETHOD_AVERAGE:
            xxWidth = horiz ? dataArea.getHeight() / itemCount : dataArea.getWidth() / itemCount;
            break;
        case WIDTHMETHOD_SMALLEST:
            xxWidth = calculateSmallestWidth(dataArea, domainAxis, dataset, series);
            break;
        case WIDTHMETHOD_INTERVALDATA:
            xxWidth = calculateIntervalWidth(dataArea, domainAxis, (IntervalXYDataset) dataset, series, item);
            break;
    }

    xxWidth -= 2 * this.autoWidthGap;
    xxWidth *= this.autoWidthFactor;
    return xxWidth;
}

private double calculateSmallestWidth(Rectangle2D dataArea, ValueAxis domainAxis, OHLCDataset dataset, int series) {
    double lastPos = -1;
    double xxWidth = dataArea.getWidth();
    int itemCount = dataset.getItemCount(series);

    for (int i = 0; i < itemCount; i++) {
        double pos = domainAxis.valueToJava2D(dataset.getXValue(series, i), dataArea, plot.getDomainAxisEdge());
        if (lastPos != -1) {
            xxWidth = Math.min(xxWidth, Math.abs(pos - lastPos));
        }
        lastPos = pos;
    }
    return xxWidth;
}

private double calculateIntervalWidth(Rectangle2D dataArea, ValueAxis domainAxis, IntervalXYDataset dataset, int series, int item) {
    double startPos = domainAxis.valueToJava2D(dataset.getStartXValue(series, item), dataArea, plot.getDomainAxisEdge());
    double endPos = domainAxis.valueToJava2D(dataset.getEndXValue(series, item), dataArea, plot.getDomainAxisEdge());
    return Math.abs(endPos - startPos);
}

private void drawVolume(Graphics2D g2, OHLCDataset dataset, int series, int item, Rectangle2D dataArea, double xx, double volumeWidth, boolean horiz) {
    int volume = (int) dataset.getVolumeValue(series, item);
    double volumeHeight = volume / this.maxVolume;

    double min = horiz ? dataArea.getMinX() : dataArea.getMinY();
    double max = horiz ? dataArea.getMaxX() : dataArea.getMaxY();
    double zzVolume = volumeHeight * (max - min);

    g2.setPaint(getVolumePaint());
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.3f));

    if (horiz) {
        g2.fill(new Rectangle2D.Double(min, xx - volumeWidth / 2, zzVolume, volumeWidth));
    } else {
        g2.fill(new Rectangle2D.Double(xx - volumeWidth / 2, max - zzVolume, volumeWidth, zzVolume));
    }

    g2.setComposite(originalComposite);
}

private void drawShadows(Graphics2D g2, boolean horiz, double yHigh, double yLow, double yyHigh, double yyLow, double yyOpen, double yyClose, double yOpen, double yClose, double xx) {
    double yyMaxOpenClose = Math.max(yyOpen, yyClose);
    double yyMinOpenClose = Math.min(yyOpen, yyClose);
    double maxOpenClose = Math.max(yOpen, yClose);
    double minOpenClose = Math.min(yOpen, yClose);

    if (yHigh > maxOpenClose) {
        drawLine(g2, horiz, yyHigh, xx, yyMaxOpenClose, xx);
    }

    if (yLow < minOpenClose) {
        drawLine(g2, horiz, yyLow, xx, yyMinOpenClose, xx);
    }
}

private void drawLine(Graphics2D g2, boolean horiz, double x1, double y1, double x2, double y2) {
    if (horiz) {
        g2.draw(new Line2D.Double(x1, y1, x2, y2));
    } else {
        g2.draw(new Line2D.Double(y1, x1, y2, x2));
    }
}

private void drawBody(Graphics2D g2, boolean horiz, double yOpen, double yClose, double yyOpen, double yyClose, double yyHigh, double yyLow, double xx, double stickWidth, Paint itemPaint, Paint outlinePaint) {
    Rectangle2D body = createBody(horiz, yyOpen, yyClose, yyHigh, yyLow, xx, stickWidth);

    if (yClose > yOpen) {
        g2.setPaint(this.upPaint != null ? this.upPaint : itemPaint);
    } else {
        g2.setPaint(this.downPaint != null ? this.downPaint : itemPaint);
    }
    g2.fill(body);

    g2.setPaint(this.useOutlinePaint ? outlinePaint : itemPaint);
    g2.draw(body);
}

private Rectangle2D createBody(boolean horiz, double yyOpen, double yyClose, double yyHigh, double yyLow, double xx, double stickWidth) {
    double yyMaxOpenClose = Math.max(yyOpen, yyClose);
    double yyMinOpenClose = Math.min(yyOpen, yyClose);

    if (horiz) {
        return new Rectangle2D.Double(yyMinOpenClose, xx - stickWidth / 2, yyMaxOpenClose - yyMinOpenClose, stickWidth);
    } else {
        return new Rectangle2D.Double(xx - stickWidth / 2, yyMinOpenClose, stickWidth, yyMaxOpenClose - yyMinOpenClose);
    }
}

private Rectangle2D createHotspot(boolean horiz, double yyHigh, double yyLow, double yyOpen, double yyClose, double xx, double stickWidth) {
    double length = Math.abs(yyHigh - yyLow);
    double base = Math.min(yyHigh, yyLow);

    if (horiz) {
        return new Rectangle2D.Double(base, xx - stickWidth / 2, length, stickWidth);
    } else {
        return new Rectangle2D.Double(xx - stickWidth / 2, base, stickWidth, length);
    }
}