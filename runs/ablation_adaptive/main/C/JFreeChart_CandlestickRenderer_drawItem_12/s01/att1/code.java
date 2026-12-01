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

    if (plot.getOrientation() != PlotOrientation.HORIZONTAL && plot.getOrientation() != PlotOrientation.VERTICAL) {
        return;
    }

    EntityCollection entities = null;
    if (info != null) {
        entities = info.getOwner().getEntityCollection();
    }

    OHLCDataset highLowData = (OHLCDataset) dataset;

    double x = highLowData.getXValue(series, item);
    double yHigh = highLowData.getHighValue(series, item);
    double yLow = highLowData.getLowValue(series, item);
    double yOpen = highLowData.getOpenValue(series, item);
    double yClose = highLowData.getCloseValue(series, item);

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    double xx = domainAxis.valueToJava2D(x, dataArea, domainEdge);

    RectangleEdge edge = plot.getRangeAxisEdge();
    double yyHigh = rangeAxis.valueToJava2D(yHigh, dataArea, edge);
    double yyLow = rangeAxis.valueToJava2D(yLow, dataArea, edge);
    double yyOpen = rangeAxis.valueToJava2D(yOpen, dataArea, edge);
    double yyClose = rangeAxis.valueToJava2D(yClose, dataArea, edge);

    double volumeWidth;
    double stickWidth;
    if (this.candleWidth > 0) {
        volumeWidth = this.candleWidth;
        stickWidth = this.candleWidth;
    }
    else {
        double xxWidth = calculateXXWidth(highLowData, dataArea, domainEdge, series, plot.getOrientation() == PlotOrientation.HORIZONTAL);
        volumeWidth = Math.max(Math.min(1, this.maxCandleWidth), xxWidth);
        stickWidth = Math.max(Math.min(3, this.maxCandleWidth), xxWidth);
    }

    Paint p = getItemPaint(series, item);
    Paint outlinePaint = null;
    if (this.useOutlinePaint) {
        outlinePaint = getItemOutlinePaint(series, item);
    }
    Stroke s = getItemStroke(series, item);

    g2.setStroke(s);

    if (this.drawVolume) {
        drawVolume(g2, highLowData, series, item, xx, volumeWidth, plot.getOrientation() == PlotOrientation.HORIZONTAL, dataArea);
    }

    if (this.useOutlinePaint) {
        g2.setPaint(outlinePaint);
    }
    else {
        g2.setPaint(p);
    }

    double yyMaxOpenClose = Math.max(yyOpen, yyClose);
    double yyMinOpenClose = Math.min(yyOpen, yyClose);
    double maxOpenClose = Math.max(yOpen, yClose);
    double minOpenClose = Math.min(yOpen, yClose);

    drawUpperShadow(g2, yHigh, maxOpenClose, xx, yyHigh, yyMaxOpenClose, plot.getOrientation() == PlotOrientation.HORIZONTAL);
    drawLowerShadow(g2, yLow, minOpenClose, xx, yyLow, yyMinOpenClose, plot.getOrientation() == PlotOrientation.HORIZONTAL);

    Rectangle2D body = null;
    Rectangle2D hotspot = null;
    double length = Math.abs(yyHigh - yyLow);
    double base = Math.min(yyHigh, yyLow);
    if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        body = new Rectangle2D.Double(yyMinOpenClose, xx - stickWidth / 2,
                yyMaxOpenClose - yyMinOpenClose, stickWidth);
        hotspot = new Rectangle2D.Double(base, xx - stickWidth / 2,
                length, stickWidth);
    }
    else {
        body = new Rectangle2D.Double(xx - stickWidth / 2, yyMinOpenClose,
                stickWidth, yyMaxOpenClose - yyMinOpenClose);
        hotspot = new Rectangle2D.Double(xx - stickWidth / 2,
                base, stickWidth, length);
    }

    drawBody(g2, yClose, yOpen, body, p);
    if (this.useOutlinePaint) {
        g2.setPaint(outlinePaint);
    }
    else {
        g2.setPaint(p);
    }
    g2.draw(body);

    if (entities != null) {
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}

private double calculateXXWidth(OHLCDataset highLowData, Rectangle2D dataArea, RectangleEdge domainEdge, int series, boolean horiz) {
    double xxWidth = 0;
    int itemCount;
    switch (this.autoWidthMethod) {
        case WIDTHMETHOD_AVERAGE:
            itemCount = highLowData.getItemCount(series);
            xxWidth = horiz ? dataArea.getHeight() / itemCount : dataArea.getWidth() / itemCount;
            break;
        case WIDTHMETHOD_SMALLEST:
            itemCount = highLowData.getItemCount(series);
            double lastPos = -1;
            xxWidth = dataArea.getWidth();
            for (int i = 0; i < itemCount; i++) {
                double pos = domainAxis.valueToJava2D(
                        highLowData.getXValue(series, i), dataArea,
                        domainEdge);
                if (lastPos != -1) {
                    xxWidth = Math.min(xxWidth,
                            Math.abs(pos - lastPos));
                }
                lastPos = pos;
            }
            break;
        case WIDTHMETHOD_INTERVALDATA:
            IntervalXYDataset intervalXYData
                    = (IntervalXYDataset) dataset;
            double startPos = domainAxis.valueToJava2D(
                    intervalXYData.getStartXValue(series, item),
                    dataArea, plot.getDomainAxisEdge());
            double endPos = domainAxis.valueToJava2D(
                    intervalXYData.getEndXValue(series, item),
                    dataArea, plot.getDomainAxisEdge());
            xxWidth = Math.abs(endPos - startPos);
            break;
    }
    xxWidth -= 2 * this.autoWidthGap;
    xxWidth *= this.autoWidthFactor;
    xxWidth = Math.min(xxWidth, this.maxCandleWidth);
    return xxWidth;
}

private void drawVolume(Graphics2D g2, OHLCDataset highLowData, int series, int item, double xx, double volumeWidth, boolean horiz, Rectangle2D dataArea) {
    int volume = (int) highLowData.getVolumeValue(series, item);
    double volumeHeight = volume / this.maxVolume;

    double min, max;
    if (horiz) {
        min = dataArea.getMinX();
        max = dataArea.getMaxX();
    }
    else {
        min = dataArea.getMinY();
        max = dataArea.getMaxY();
    }

    double zzVolume = volumeHeight * (max - min);

    g2.setPaint(getVolumePaint());
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(
            AlphaComposite.SRC_OVER, 0.3f));

    if (horiz) {
        g2.fill(new Rectangle2D.Double(min, xx - volumeWidth / 2,
                zzVolume, volumeWidth));
    }
    else {
        g2.fill(new Rectangle2D.Double(xx - volumeWidth / 2,
                max - zzVolume, volumeWidth, zzVolume));
    }

    g2.setComposite(originalComposite);
}

private void drawUpperShadow(Graphics2D g2, double yHigh, double maxOpenClose, double xx, double yyHigh, double yyMaxOpenClose, boolean horiz) {
    if (yHigh > maxOpenClose) {
        if (horiz) {
            g2.draw(new Line2D.Double(yyHigh, xx, yyMaxOpenClose, xx));
        }
        else {
            g2.draw(new Line2D.Double(xx, yyHigh, xx, yyMaxOpenClose));
        }
    }
}

private void drawLowerShadow(Graphics2D g2, double yLow, double minOpenClose, double xx, double yyLow, double yyMinOpenClose, boolean horiz) {
    if (yLow < minOpenClose) {
        if (horiz) {
            g2.draw(new Line2D.Double(yyLow, xx, yyMinOpenClose, xx));
        }
        else {
            g2.draw(new Line2D.Double(xx, yyLow, xx, yyMinOpenClose));
        }
    }
}

private void drawBody(Graphics2D g2, double yClose, double yOpen, Rectangle2D body, Paint p) {
    if (yClose > yOpen) {
        if (this.upPaint != null) {
            g2.setPaint(this.upPaint);
        }
        else {
            g2.setPaint(p);
        }
        g2.fill(body);
    }
    else {
        if (this.downPaint != null) {
            g2.setPaint(this.downPaint);
        }
        else {
            g2.setPaint(p);
        }
        g2.fill(body);
    }
}