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
    if (orientation != PlotOrientation.HORIZONTAL && 
        orientation != PlotOrientation.VERTICAL) {
        return;
    }
    boolean horiz = (orientation == PlotOrientation.HORIZONTAL);

    EntityCollection entities = (info != null) ? 
        info.getOwner().getEntityCollection() : null;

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
        double xxWidth = calculateCandleWidth(horiz, dataArea, highLowData, 
                                             dataset, series, item, domainAxis, 
                                             domainEdge);
        xxWidth -= 2 * this.autoWidthGap;
        xxWidth *= this.autoWidthFactor;
        xxWidth = Math.min(xxWidth, this.maxCandleWidth);
        volumeWidth = Math.max(Math.min(1, this.maxCandleWidth), xxWidth);
        stickWidth = Math.max(Math.min(3, this.maxCandleWidth), xxWidth);
    }

    Paint p = getItemPaint(series, item);
    Paint outlinePaint = this.useOutlinePaint ? 
        getItemOutlinePaint(series, item) : null;
    Stroke s = getItemStroke(series, item);
    g2.setStroke(s);

    if (this.drawVolume) {
        drawVolume(g2, dataArea, highLowData, series, item, xx, horiz, 
                  volumeWidth);
    }

    g2.setPaint(this.useOutlinePaint ? outlinePaint : p);

    double yyMaxOpenClose = Math.max(yyOpen, yyClose);
    double yyMinOpenClose = Math.min(yyOpen, yyClose);
    double maxOpenClose = Math.max(yOpen, yClose);
    double minOpenClose = Math.min(yOpen, yClose);

    drawShadows(g2, horiz, xx, yyHigh, yyLow, yyMaxOpenClose, yyMinOpenClose,
               yHigh, yLow, maxOpenClose, minOpenClose);

    Rectangle2D[] bodyAndHotspot = drawBody(g2, horiz, xx, yyMinOpenClose, 
                                           yyMaxOpenClose, stickWidth, 
                                           yyHigh, yyLow, yClose, yOpen, p);
    Rectangle2D body = bodyAndHotspot[0];
    Rectangle2D hotspot = bodyAndHotspot[1];

    if (entities != null) {
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}

private double calculateCandleWidth(boolean horiz, Rectangle2D dataArea,
                                   OHLCDataset highLowData, XYDataset dataset,
                                   int series, int item, ValueAxis domainAxis,
                                   RectangleEdge domainEdge) {
    double xxWidth = 0;
    int itemCount;
    
    switch (this.autoWidthMethod) {
        case WIDTHMETHOD_AVERAGE:
            itemCount = highLowData.getItemCount(series);
            if (horiz) {
                xxWidth = dataArea.getHeight() / itemCount;
            } else {
                xxWidth = dataArea.getWidth() / itemCount;
            }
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
                    xxWidth = Math.min(xxWidth, Math.abs(pos - lastPos));
                }
                lastPos = pos;
            }
            break;

        case WIDTHMETHOD_INTERVALDATA:
            IntervalXYDataset intervalXYData = (IntervalXYDataset) dataset;
            double startPos = domainAxis.valueToJava2D(
                    intervalXYData.getStartXValue(series, item),
                    dataArea, domainEdge);
            double endPos = domainAxis.valueToJava2D(
                    intervalXYData.getEndXValue(series, item),
                    dataArea, domainEdge);
            xxWidth = Math.abs(endPos - startPos);
            break;
    }
    
    return xxWidth;
}

private void drawVolume(Graphics2D g2, Rectangle2D dataArea, 
                       OHLCDataset highLowData, int series, int item,
                       double xx, boolean horiz, double volumeWidth) {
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

    g2.setPaint(getVolumePaint());
    Composite originalComposite = g2.getComposite();
    g2.setComposite(AlphaComposite.getInstance(
            AlphaComposite.SRC_OVER, 0.3f));

    if (horiz) {
        g2.fill(new Rectangle2D.Double(min, xx - volumeWidth / 2,
                zzVolume, volumeWidth));
    } else {
        g2.fill(new Rectangle2D.Double(xx - volumeWidth / 2,
                max - zzVolume, volumeWidth, zzVolume));
    }

    g2.setComposite(originalComposite);
}

private void drawShadows(Graphics2D g2, boolean horiz, double xx,
                        double yyHigh, double yyLow, double yyMaxOpenClose,
                        double yyMinOpenClose, double yHigh, double yLow,
                        double maxOpenClose, double minOpenClose) {
    // draw the upper shadow
    if (yHigh > maxOpenClose) {
        if (horiz) {
            g2.draw(new Line2D.Double(yyHigh, xx, yyMaxOpenClose, xx));
        } else {
            g2.draw(new Line2D.Double(xx, yyHigh, xx, yyMaxOpenClose));
        }
    }

    // draw the lower shadow
    if (yLow < minOpenClose) {
        if (horiz) {
            g2.draw(new Line2D.Double(yyLow, xx, yyMinOpenClose, xx));
        } else {
            g2.draw(new Line2D.Double(xx, yyLow, xx, yyMinOpenClose));
        }
    }
}

private Rectangle2D[] drawBody(Graphics2D g2, boolean horiz, double xx,
                              double yyMinOpenClose, double yyMaxOpenClose,
                              double stickWidth, double yyHigh, double yyLow,
                              double yClose, double yOpen, Paint p) {
    Rectangle2D body;
    Rectangle2D hotspot;
    double length = Math.abs(yyHigh - yyLow);
    double base = Math.min(yyHigh, yyLow);
    
    if (horiz) {
        body = new Rectangle2D.Double(yyMinOpenClose, xx - stickWidth / 2,
                yyMaxOpenClose - yyMinOpenClose, stickWidth);
        hotspot = new Rectangle2D.Double(base, xx - stickWidth / 2,
                length, stickWidth);
    } else {
        body = new Rectangle2D.Double(xx - stickWidth / 2, yyMinOpenClose,
                stickWidth, yyMaxOpenClose - yyMinOpenClose);
        hotspot = new Rectangle2D.Double(xx - stickWidth / 2,
                base, stickWidth, length);
    }
    
    if (yClose > yOpen) {
        g2.setPaint(this.upPaint != null ? this.upPaint : p);
        g2.fill(body);
    } else {
        g2.setPaint(this.downPaint != null ? this.downPaint : p);
        g2.fill(body);
    }
    
    g2.draw(body);
    
    return new Rectangle2D[]{body, hotspot};
}