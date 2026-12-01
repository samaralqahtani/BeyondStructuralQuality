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
    if (orientation != PlotOrientation.HORIZONTAL && orientation != PlotOrientation.VERTICAL) {
        return;
    }
    boolean horiz = (orientation == PlotOrientation.HORIZONTAL);

    EntityCollection entities = (info != null) ? info.getOwner().getEntityCollection() : null;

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
    } else {
        double xxWidth = calculateCandleWidth(highLowData, dataset, dataArea, domainAxis, domainEdge, horiz, series, item);
        xxWidth = Math.min(xxWidth, this.maxCandleWidth);
        volumeWidth = Math.max(Math.min(1, this.maxCandleWidth), xxWidth);
        stickWidth = Math.max(Math.min(3, this.maxCandleWidth), xxWidth);
    }

    Paint p = getItemPaint(series, item);
    Paint outlinePaint = this.useOutlinePaint ? getItemOutlinePaint(series, item) : null;
    Stroke s = getItemStroke(series, item);

    g2.setStroke(s);

    if (this.drawVolume) {
        drawVolume(g2, highLowData, series, item, dataArea, horiz, xx, volumeWidth);
    }

    Paint currentPaint = (this.useOutlinePaint) ? outlinePaint : p;
    g2.setPaint(currentPaint);

    double yyMaxOpenClose = Math.max(yyOpen, yyClose);
    double yyMinOpenClose = Math.min(yyOpen, yyClose);
    double maxOpenClose = Math.max(yOpen, yClose);
    double minOpenClose = Math.min(yOpen, yClose);

    drawShadows(g2, horiz, xx, yyHigh, yyMaxOpenClose, yyLow, yyMinOpenClose, yHigh, maxOpenClose, yLow, minOpenClose);

    Rectangle2D[] bodyAndHotspot = drawBody(g2, horiz, xx, yyMinOpenClose, yyMaxOpenClose, stickWidth, yClose, yOpen, p, outlinePaint);
    Rectangle2D body = bodyAndHotspot[0];
    Rectangle2D hotspot = bodyAndHotspot[1];

    if (entities != null) {
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}

private double calculateCandleWidth(OHLCDataset highLowData, XYDataset dataset, Rectangle2D dataArea, 
                                   ValueAxis domainAxis, RectangleEdge domainEdge, boolean horiz, 
                                   int series, int item) {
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
                        highLowData.getXValue(series, i), dataArea, domainEdge);
                if (lastPos != -1) {
                    xxWidth = Math.min(xxWidth, Math.abs(pos - lastPos));
                }
                lastPos = pos;
            }
            break;

        case WIDTHMETHOD_INTERVALDATA:
            IntervalXYDataset intervalXYData = (IntervalXYDataset) dataset;
            double startPos = domainAxis.valueToJava2D(
                    intervalXYData.getStartXValue(series, item), dataArea, domainEdge);
            double endPos = domainAxis.valueToJava2D(
                    intervalXYData.getEndXValue(series, item), dataArea, domainEdge);
            xxWidth = Math.abs(endPos - startPos);
            break;
    }
    
    xxWidth -= 2 * this.autoWidthGap;
    xxWidth *= this.autoWidthFactor;
    return xxWidth;
}

private void drawVolume(Graphics2D g2, OHLCDataset highLowData, int series, int item, 
                       Rectangle2D dataArea, boolean horiz, double xx, double volumeWidth) {
    int volume = (int) highLowData.getVolumeValue(series, item);
    double volumeHeight = volume / this.maxVolume;

    double min, max;
    if (horiz) {
        min = dataArea.getMinX();
        max = dataArea.getMaxX();
    } else {
        min = dataArea.getMinY();
        max = dataArea.getMaxY();
    }

    double zzVolume = volumeHeight * (max - min);

    Paint originalPaint = g2.getPaint();
    Composite originalComposite = g2.getComposite();
    g2.setPaint(getVolumePaint());
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.3f));

    if (horiz) {
        g2.fill(new Rectangle2D.Double(min, xx - volumeWidth / 2, zzVolume, volumeWidth));
    } else {
        g2.fill(new Rectangle2D.Double(xx - volumeWidth / 2, max - zzVolume, volumeWidth, zzVolume));
    }

    g2.setPaint(originalPaint);
    g2.setComposite(originalComposite);
}

private void drawShadows(Graphics2D g2, boolean horiz, double xx, 
                        double yyHigh, double yyMaxOpenClose, 
                        double yyLow, double yyMinOpenClose,
                        double yHigh, double maxOpenClose,
                        double yLow, double minOpenClose) {
    if (yHigh > maxOpenClose) {
        if (horiz) {
            g2.draw(new Line2D.Double(yyHigh, xx, yyMaxOpenClose, xx));
        } else {
            g2.draw(new Line2D.Double(xx, yyHigh, xx, yyMaxOpenClose));
        }
    }

    if (yLow < minOpenClose) {
        if (horiz) {
            g2.draw(new Line2D.Double(yyLow, xx, yyMinOpenClose, xx));
        } else {
            g2.draw(new Line2D.Double(xx, yyLow, xx, yyMinOpenClose));
        }
    }
}

private Rectangle2D[] drawBody(Graphics2D g2, boolean horiz, double xx, 
                              double yyMinOpenClose, double yyMaxOpenClose, double stickWidth,
                              double yClose, double yOpen, Paint p, Paint outlinePaint) {
    double length = Math.abs(yyMaxOpenClose - yyMinOpenClose);
    double base = Math.min(yyMaxOpenClose, yyMinOpenClose);
    
    Rectangle2D body;
    Rectangle2D hotspot;
    
    if (horiz) {
        body = new Rectangle2D.Double(base, xx - stickWidth / 2, length, stickWidth);
        hotspot = new Rectangle2D.Double(base, xx - stickWidth / 2, length, stickWidth);
    } else {
        body = new Rectangle2D.Double(xx - stickWidth / 2, base, stickWidth, length);
        hotspot = new Rectangle2D.Double(xx - stickWidth / 2, base, stickWidth, length);
    }
    
    if (yClose > yOpen) {
        g2.setPaint((this.upPaint != null) ? this.upPaint : p);
        g2.fill(body);
    } else {
        g2.setPaint((this.downPaint != null) ? this.downPaint : p);
        g2.fill(body);
    }
    
    if (this.useOutlinePaint) {
        g2.setPaint(outlinePaint);
    } else {
        g2.setPaint(p);
    }
    g2.draw(body);
    
    return new Rectangle2D[]{body, hotspot};
}