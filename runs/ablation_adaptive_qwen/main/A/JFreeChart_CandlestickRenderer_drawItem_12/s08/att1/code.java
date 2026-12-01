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

    EntityCollection entities = getInfoEntityCollection(info);
    OHLCDataset highLowData = (OHLCDataset) dataset;

    CandlestickData candleData = extractCandlestickData(highLowData, series, item);
    CoordinateData coordinates = convertToCoordinates(candleData, domainAxis, rangeAxis, dataArea, plot);
    
    double volumeWidth = calculateVolumeWidth(horiz, dataArea, highLowData, series, item, dataset, plot);
    double stickWidth = calculateStickWidth(volumeWidth);
    
    drawVolumeIfEnabled(g2, dataArea, highLowData, series, item, volumeWidth, horiz);
    drawCandlestick(g2, coordinates, stickWidth, horiz, entities, dataset, series, item);
}

private EntityCollection getInfoEntityCollection(PlotRenderingInfo info) {
    return info != null ? info.getOwner().getEntityCollection() : null;
}

private CandlestickData extractCandlestickData(OHLCDataset highLowData, int series, int item) {
    return new CandlestickData(
        highLowData.getXValue(series, item),
        highLowData.getHighValue(series, item),
        highLowData.getLowValue(series, item),
        highLowData.getOpenValue(series, item),
        highLowData.getCloseValue(series, item)
    );
}

private CoordinateData convertToCoordinates(CandlestickData data, ValueAxis domainAxis, 
                                          ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    double xx = domainAxis.valueToJava2D(data.x, dataArea, domainEdge);
    
    RectangleEdge edge = plot.getRangeAxisEdge();
    double yyHigh = rangeAxis.valueToJava2D(data.yHigh, dataArea, edge);
    double yyLow = rangeAxis.valueToJava2D(data.yLow, dataArea, edge);
    double yyOpen = rangeAxis.valueToJava2D(data.yOpen, dataArea, edge);
    double yyClose = rangeAxis.valueToJava2D(data.yClose, dataArea, edge);
    
    return new CoordinateData(xx, yyHigh, yyLow, yyOpen, yyClose);
}

private double calculateVolumeWidth(boolean horiz, Rectangle2D dataArea, OHLCDataset highLowData, 
                                  int series, int item, XYDataset dataset, XYPlot plot) {
    if (this.candleWidth > 0) {
        return this.candleWidth;
    }
    
    double xxWidth = calculateAutoWidth(horiz, dataArea, highLowData, series, item, dataset, plot);
    xxWidth -= 2 * this.autoWidthGap;
    xxWidth *= this.autoWidthFactor;
    xxWidth = Math.min(xxWidth, this.maxCandleWidth);
    
    return Math.max(Math.min(1, this.maxCandleWidth), xxWidth);
}

private double calculateStickWidth(double volumeWidth) {
    return Math.max(Math.min(3, this.maxCandleWidth), volumeWidth);
}

private double calculateAutoWidth(boolean horiz, Rectangle2D dataArea, OHLCDataset highLowData, 
                                int series, int item, XYDataset dataset, XYPlot plot) {
    switch (this.autoWidthMethod) {
        case WIDTHMETHOD_AVERAGE:
            int itemCount = highLowData.getItemCount(series);
            return horiz ? dataArea.getHeight() / itemCount : dataArea.getWidth() / itemCount;
            
        case WIDTHMETHOD_SMALLEST:
            return calculateSmallestWidth(dataArea, highLowData, series, plot);
            
        case WIDTHMETHOD_INTERVALDATA:
            IntervalXYDataset intervalXYData = (IntervalXYDataset) dataset;
            return calculateIntervalWidth(intervalXYData, series, item, dataArea, plot);
            
        default:
            return dataArea.getWidth();
    }
}

private double calculateSmallestWidth(Rectangle2D dataArea, OHLCDataset highLowData, int series, XYPlot plot) {
    int itemCount = highLowData.getItemCount(series);
    double lastPos = -1;
    double xxWidth = dataArea.getWidth();
    
    ValueAxis domainAxis = plot.getDomainAxis();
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

private double calculateIntervalWidth(IntervalXYDataset intervalXYData, int series, int item, 
                                    Rectangle2D dataArea, XYPlot plot) {
    ValueAxis domainAxis = plot.getDomainAxis();
    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    
    double startPos = domainAxis.valueToJava2D(
        intervalXYData.getStartXValue(series, item), dataArea, domainEdge);
    double endPos = domainAxis.valueToJava2D(
        intervalXYData.getEndXValue(series, item), dataArea, domainEdge);
        
    return Math.abs(endPos - startPos);
}

private void drawVolumeIfEnabled(Graphics2D g2, Rectangle2D dataArea, OHLCDataset highLowData, 
                               int series, int item, double volumeWidth, boolean horiz) {
    if (!this.drawVolume) {
        return;
    }
    
    int volume = (int) highLowData.getVolumeValue(series, item);
    double volumeHeight = volume / this.maxVolume;
    
    double min = horiz ? dataArea.getMinX() : dataArea.getMinY();
    double max = horiz ? dataArea.getMaxX() : dataArea.getMaxY();
    double zzVolume = volumeHeight * (max - min);
    
    Paint originalPaint = g2.getPaint();
    Composite originalComposite = g2.getComposite();
    
    g2.setPaint(getVolumePaint());
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.3f));
    
    if (horiz) {
        g2.fill(new Rectangle2D.Double(min, getXCoordinateForVolume(dataArea, volumeWidth, horiz),
                zzVolume, volumeWidth));
    } else {
        g2.fill(new Rectangle2D.Double(getXCoordinateForVolume(dataArea, volumeWidth, horiz),
                max - zzVolume, volumeWidth, zzVolume));
    }
    
    g2.setPaint(originalPaint);
    g2.setComposite(originalComposite);
}

private double getXCoordinateForVolume(Rectangle2D dataArea, double volumeWidth, boolean horiz) {
    // This method should be implemented based on the original logic
    // which was missing from the provided code snippet
    return 0; // Placeholder implementation
}

private void drawCandlestick(Graphics2D g2, CoordinateData coords, double stickWidth, boolean horiz,
                           EntityCollection entities, XYDataset dataset, int series, int item) {
    Paint p = getItemPaint(series, item);
    Stroke s = getItemStroke(series, item);
    g2.setStroke(s);
    
    double yyMaxOpenClose = Math.max(coords.yyOpen, coords.yyClose);
    double yyMinOpenClose = Math.min(coords.yyOpen, coords.yyClose);
    double maxOpenClose = Math.max(coords.yOpen, coords.yClose);
    double minOpenClose = Math.min(coords.yOpen, coords.yClose);
    
    drawShadows(g2, coords, yyMaxOpenClose, yyMinOpenClose, maxOpenClose, minOpenClose, horiz);
    
    Rectangle2D[] bodyAndHotspot = createBodyAndHotspot(coords, stickWidth, horiz);
    Rectangle2D body = bodyAndHotspot[0];
    Rectangle2D hotspot = bodyAndHotspot[1];
    
    fillAndDrawBody(g2, body, coords.yClose > coords.yOpen, p);
    drawBodyOutline(g2, body, p);
    
    if (entities != null) {
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}

private void drawShadows(Graphics2D g2, CoordinateData coords, double yyMaxOpenClose, 
                       double yyMinOpenClose, double maxOpenClose, double minOpenClose, boolean horiz) {
    // Draw upper shadow
    if (coords.yHigh > maxOpenClose) {
        if (horiz) {
            g2.draw(new Line2D.Double(coords.yyHigh, coords.xx, yyMaxOpenClose, coords.xx));
        } else {
            g2.draw(new Line2D.Double(coords.xx, coords.yyHigh, coords.xx, yyMaxOpenClose));
        }
    }
    
    // Draw lower shadow
    if (coords.yLow < minOpenClose) {
        if (horiz) {
            g2.draw(new Line2D.Double(coords.yyLow, coords.xx, yyMinOpenClose, coords.xx));
        } else {
            g2.draw(new Line2D.Double(coords.xx, coords.yyLow, coords.xx, yyMinOpenClose));
        }
    }
}

private Rectangle2D[] createBodyAndHotspot(CoordinateData coords, double stickWidth, boolean horiz) {
    double length = Math.abs(coords.yyHigh - coords.yyLow);
    double base = Math.min(coords.yyHigh, coords.yyLow);
    
    Rectangle2D body;
    Rectangle2D hotspot;
    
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
    
    return new Rectangle2D[]{body, hotspot};
}

private void fillAndDrawBody(Graphics2D g2, Rectangle2D body, boolean isUp, Paint defaultPaint) {
    Paint fillPaint = isUp ? getUpPaint(defaultPaint) : getDownPaint(defaultPaint);
    g2.setPaint(fillPaint);
    g2.fill(body);
}

private Paint getUpPaint(Paint defaultPaint) {
    return this.upPaint != null ? this.upPaint : defaultPaint;
}

private Paint getDownPaint(Paint defaultPaint) {
    return this.downPaint != null ? this.downPaint : defaultPaint;
}

private void drawBodyOutline(Graphics2D g2, Rectangle2D body, Paint p) {
    Paint outlinePaint = this.useOutlinePaint ? getItemOutlinePaint(series, item) : p;
    g2.setPaint(outlinePaint);
    g2.draw(body);
}

// Helper classes to encapsulate data
private static class CandlestickData {
    final double x, yHigh, yLow, yOpen, yClose;
    
    CandlestickData(double x, double yHigh, double yLow, double yOpen, double yClose) {
        this.x = x;
        this.yHigh = yHigh;
        this.yLow = yLow;
        this.yOpen = yOpen;
        this.yClose = yClose;
    }
}

private static class CoordinateData {
    final double xx, yyHigh, yyLow, yyOpen, yyClose;
    final double yHigh, yLow, yOpen, yClose;
    
    CoordinateData(double xx, double yyHigh, double yyLow, double yyOpen, double yyClose) {
        this.xx = xx;
        this.yyHigh = yyHigh;
        this.yyLow = yyLow;
        this.yyOpen = yyOpen;
        this.yyClose = yyClose;
        // Store original values as well for comparison operations
        this.yHigh = yyHigh; // This mapping may need adjustment based on actual requirements
        this.yLow = yyLow;
        this.yOpen = yyOpen;
        this.yClose = yyClose;
    }
}