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
    boolean horiz = orientation == PlotOrientation.HORIZONTAL;

    EntityCollection entities = info != null ? info.getOwner().getEntityCollection() : null;
    OHLCDataset highLowData = (OHLCDataset) dataset;

    CandleData candleData = extractCandleData(highLowData, series, item);
    CoordinateData coords = convertToCoordinates(candleData, plot, domainAxis, rangeAxis, dataArea);
    
    double stickWidth = calculateStickWidth(horiz, dataArea, highLowData, series, item, dataset, plot, domainAxis);
    
    drawVolumeIfEnabled(g2, dataArea, horiz, highLowData, series, item, stickWidth, plot);
    
    Paint p = getItemPaint(series, item);
    Paint outlinePaint = this.useOutlinePaint ? getItemOutlinePaint(series, item) : null;
    Stroke s = getItemStroke(series, item);
    g2.setStroke(s);
    
    drawCandleComponents(g2, horiz, coords, stickWidth, p, outlinePaint, candleData);
    
    if (entities != null) {
        Rectangle2D hotspot = createHotspotRectangle(horiz, coords, stickWidth);
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}

private CandleData extractCandleData(OHLCDataset highLowData, int series, int item) {
    return new CandleData(
        highLowData.getXValue(series, item),
        highLowData.getHighValue(series, item),
        highLowData.getLowValue(series, item),
        highLowData.getOpenValue(series, item),
        highLowData.getCloseValue(series, item),
        highLowData.getVolumeValue(series, item)
    );
}

private CoordinateData convertToCoordinates(CandleData candleData, XYPlot plot, 
                                          ValueAxis domainAxis, ValueAxis rangeAxis, 
                                          Rectangle2D dataArea) {
    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    double xx = domainAxis.valueToJava2D(candleData.x, dataArea, domainEdge);
    
    RectangleEdge edge = plot.getRangeAxisEdge();
    double yyHigh = rangeAxis.valueToJava2D(candleData.yHigh, dataArea, edge);
    double yyLow = rangeAxis.valueToJava2D(candleData.yLow, dataArea, edge);
    double yyOpen = rangeAxis.valueToJava2D(candleData.yOpen, dataArea, edge);
    double yyClose = rangeAxis.valueToJava2D(candleData.yClose, dataArea, edge);
    
    return new CoordinateData(xx, yyHigh, yyLow, yyOpen, yyClose);
}

private double calculateStickWidth(boolean horiz, Rectangle2D dataArea, OHLCDataset highLowData, 
                                 int series, int item, XYDataset dataset, XYPlot plot, 
                                 ValueAxis domainAxis) {
    if (this.candleWidth > 0) {
        return this.candleWidth;
    }
    
    double xxWidth = calculateXWidth(horiz, dataArea, highLowData, series, item, dataset, plot, domainAxis);
    xxWidth -= 2 * this.autoWidthGap;
    xxWidth *= this.autoWidthFactor;
    xxWidth = Math.min(xxWidth, this.maxCandleWidth);
    return Math.max(Math.min(3, this.maxCandleWidth), xxWidth);
}

private double calculateXWidth(boolean horiz, Rectangle2D dataArea, OHLCDataset highLowData, 
                              int series, int item, XYDataset dataset, XYPlot plot, 
                              ValueAxis domainAxis) {
    switch (this.autoWidthMethod) {
        case WIDTHMETHOD_AVERAGE:
            int itemCount = highLowData.getItemCount(series);
            return horiz ? dataArea.getHeight() / itemCount : dataArea.getWidth() / itemCount;
            
        case WIDTHMETHOD_SMALLEST:
            return calculateSmallestWidth(horiz, dataArea, highLowData, series, domainAxis, plot);
            
        case WIDTHMETHOD_INTERVALDATA:
            IntervalXYDataset intervalXYData = (IntervalXYDataset) dataset;
            RectangleEdge domainEdge = plot.getDomainAxisEdge();
            double startPos = domainAxis.valueToJava2D(
                intervalXYData.getStartXValue(series, item), dataArea, domainEdge);
            double endPos = domainAxis.valueToJava2D(
                intervalXYData.getEndXValue(series, item), dataArea, domainEdge);
            return Math.abs(endPos - startPos);
            
        default:
            return 0;
    }
}

private double calculateSmallestWidth(boolean horiz, Rectangle2D dataArea, OHLCDataset highLowData, 
                                    int series, ValueAxis domainAxis, XYPlot plot) {
    int itemCount = highLowData.getItemCount(series);
    double lastPos = -1;
    double xxWidth = dataArea.getWidth();
    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    
    for (int i = 0; i < itemCount; i++) {
        double pos = domainAxis.valueToJava2D(highLowData.getXValue(series, i), dataArea, domainEdge);
        if (lastPos != -1) {
            xxWidth = Math.min(xxWidth, Math.abs(pos - lastPos));
        }
        lastPos = pos;
    }
    return xxWidth;
}

private void drawVolumeIfEnabled(Graphics2D g2, Rectangle2D dataArea, boolean horiz, 
                                OHLCDataset highLowData, int series, int item, 
                                double stickWidth, XYPlot plot) {
    if (!this.drawVolume) return;
    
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
    double xx = domainAxis.valueToJava2D(highLowData.getXValue(series, item), dataArea, plot.getDomainAxisEdge());
    
    Paint originalPaint = g2.getPaint();
    Composite originalComposite = g2.getComposite();
    
    g2.setPaint(getVolumePaint());
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.3f));
    
    if (horiz) {
        g2.fill(new Rectangle2D.Double(min, xx - stickWidth / 2, zzVolume, stickWidth));
    } else {
        g2.fill(new Rectangle2D.Double(xx - stickWidth / 2, max - zzVolume, stickWidth, zzVolume));
    }
    
    g2.setPaint(originalPaint);
    g2.setComposite(originalComposite);
}

private void drawCandleComponents(Graphics2D g2, boolean horiz, CoordinateData coords, 
                                double stickWidth, Paint p, Paint outlinePaint, 
                                CandleData candleData) {
    double yyMaxOpenClose = Math.max(coords.yyOpen, coords.yyClose);
    double yyMinOpenClose = Math.min(coords.yyOpen, coords.yyClose);
    double maxOpenClose = Math.max(candleData.yOpen, candleData.yClose);
    double minOpenClose = Math.min(candleData.yOpen, candleData.yClose);
    
    Paint currentPaint = outlinePaint != null ? outlinePaint : p;
    g2.setPaint(currentPaint);
    
    // Draw upper shadow
    if (candleData.yHigh > maxOpenClose) {
        if (horiz) {
            g2.draw(new Line2D.Double(coords.yyHigh, coords.xx, yyMaxOpenClose, coords.xx));
        } else {
            g2.draw(new Line2D.Double(coords.xx, coords.yyHigh, coords.xx, yyMaxOpenClose));
        }
    }
    
    // Draw lower shadow
    if (candleData.yLow < minOpenClose) {
        if (horiz) {
            g2.draw(new Line2D.Double(coords.yyLow, coords.xx, yyMinOpenClose, coords.xx));
        } else {
            g2.draw(new Line2D.Double(coords.xx, coords.yyLow, coords.xx, yyMinOpenClose));
        }
    }
    
    // Draw body
    Rectangle2D body = createBodyRectangle(horiz, coords, stickWidth, yyMinOpenClose, yyMaxOpenClose);
    Paint fillPaint = candleData.yClose > candleData.yOpen ? 
        (this.upPaint != null ? this.upPaint : p) : 
        (this.downPaint != null ? this.downPaint : p);
        
    g2.setPaint(fillPaint);
    g2.fill(body);
    
    g2.setPaint(currentPaint);
    g2.draw(body);
}

private Rectangle2D createBodyRectangle(boolean horiz, CoordinateData coords, double stickWidth, 
                                      double yyMinOpenClose, double yyMaxOpenClose) {
    if (horiz) {
        return new Rectangle2D.Double(yyMinOpenClose, coords.xx - stickWidth / 2,
                                    yyMaxOpenClose - yyMinOpenClose, stickWidth);
    } else {
        return new Rectangle2D.Double(coords.xx - stickWidth / 2, yyMinOpenClose,
                                    stickWidth, yyMaxOpenClose - yyMinOpenClose);
    }
}

private Rectangle2D createHotspotRectangle(boolean horiz, CoordinateData coords, double stickWidth) {
    double length = Math.abs(coords.yyHigh - coords.yyLow);
    double base = Math.min(coords.yyHigh, coords.yyLow);
    
    if (horiz) {
        return new Rectangle2D.Double(base, coords.xx - stickWidth / 2, length, stickWidth);
    } else {
        return new Rectangle2D.Double(coords.xx - stickWidth / 2, base, stickWidth, length);
    }
}

private static class CandleData {
    final double x, yHigh, yLow, yOpen, yClose, volume;
    
    CandleData(double x, double yHigh, double yLow, double yOpen, double yClose, double volume) {
        this.x = x;
        this.yHigh = yHigh;
        this.yLow = yLow;
        this.yOpen = yOpen;
        this.yClose = yClose;
        this.volume = volume;
    }
}

private static class CoordinateData {
    final double xx, yyHigh, yyLow, yyOpen, yyClose;
    
    CoordinateData(double xx, double yyHigh, double yyLow, double yyOpen, double yyClose) {
        this.xx = xx;
        this.yyHigh = yyHigh;
        this.yyLow = yyLow;
        this.yyOpen = yyOpen;
        this.yyClose = yyClose;
    }
}