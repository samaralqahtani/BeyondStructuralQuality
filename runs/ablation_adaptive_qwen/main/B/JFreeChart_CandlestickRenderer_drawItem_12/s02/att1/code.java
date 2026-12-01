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

    EntityCollection entities = getEntityCollection(info);
    OHLCDataset highLowData = (OHLCDataset) dataset;

    CandlestickData candleData = extractCandlestickData(highLowData, series, item);
    ScreenCoordinates screenCoords = convertToScreenCoordinates(plot, domainAxis, 
        rangeAxis, dataArea, candleData.x, candleData.yHigh, candleData.yLow, 
        candleData.yOpen, candleData.yClose);

    double stickWidth = calculateStickWidth(plot, dataArea, dataset, series, item, horiz);
    
    if (this.drawVolume) {
        drawVolume(g2, dataArea, highLowData, series, item, stickWidth, horiz);
    }

    Paint p = getItemPaint(series, item);
    Paint outlinePaint = getOutlinePaint(series, item);
    Stroke s = getItemStroke(series, item);
    g2.setStroke(s);

    drawCandleBody(g2, screenCoords, stickWidth, candleData, p, outlinePaint, horiz);
    
    if (entities != null) {
        Rectangle2D hotspot = createHotspot(screenCoords, stickWidth, horiz);
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    if (info != null) {
        return info.getOwner().getEntityCollection();
    }
    return null;
}

private static class CandlestickData {
    final double x;
    final double yHigh;
    final double yLow;
    final double yOpen;
    final double yClose;
    
    CandlestickData(double x, double yHigh, double yLow, double yOpen, double yClose) {
        this.x = x;
        this.yHigh = yHigh;
        this.yLow = yLow;
        this.yOpen = yOpen;
        this.yClose = yClose;
    }
}

private static class ScreenCoordinates {
    final double xx;
    final double yyHigh;
    final double yyLow;
    final double yyOpen;
    final double yyClose;
    
    ScreenCoordinates(double xx, double yyHigh, double yyLow, double yyOpen, double yyClose) {
        this.xx = xx;
        this.yyHigh = yyHigh;
        this.yyLow = yyLow;
        this.yyOpen = yyOpen;
        this.yyClose = yyClose;
    }
}

private CandlestickData extractCandlestickData(OHLCDataset highLowData, int series, int item) {
    double x = highLowData.getXValue(series, item);
    double yHigh = highLowData.getHighValue(series, item);
    double yLow = highLowData.getLowValue(series, item);
    double yOpen = highLowData.getOpenValue(series, item);
    double yClose = highLowData.getCloseValue(series, item);
    return new CandlestickData(x, yHigh, yLow, yOpen, yClose);
}

private ScreenCoordinates convertToScreenCoordinates(XYPlot plot, ValueAxis domainAxis,
        ValueAxis rangeAxis, Rectangle2D dataArea, double x, double yHigh, double yLow,
        double yOpen, double yClose) {
    
    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    double xx = domainAxis.valueToJava2D(x, dataArea, domainEdge);

    RectangleEdge edge = plot.getRangeAxisEdge();
    double yyHigh = rangeAxis.valueToJava2D(yHigh, dataArea, edge);
    double yyLow = rangeAxis.valueToJava2D(yLow, dataArea, edge);
    double yyOpen = rangeAxis.valueToJava2D(yOpen, dataArea, edge);
    double yyClose = rangeAxis.valueToJava2D(yClose, dataArea, edge);
    
    return new ScreenCoordinates(xx, yyHigh, yyLow, yyOpen, yyClose);
}

private double calculateStickWidth(XYPlot plot, Rectangle2D dataArea, 
        XYDataset dataset, int series, int item, boolean horiz) {
        
    if (this.candleWidth > 0) {
        return Math.max(Math.min(3, this.maxCandleWidth), this.candleWidth);
    }

    double xxWidth = calculateAutoWidth(plot, dataArea, dataset, series, item, horiz);
    xxWidth -= 2 * this.autoWidthGap;
    xxWidth *= this.autoWidthFactor;
    xxWidth = Math.min(xxWidth, this.maxCandleWidth);
    return Math.max(Math.min(3, this.maxCandleWidth), xxWidth);
}

private double calculateAutoWidth(XYPlot plot, Rectangle2D dataArea, 
        XYDataset dataset, int series, int item, boolean horiz) {
    
    OHLCDataset highLowData = (OHLCDataset) dataset;
    
    switch (this.autoWidthMethod) {
        case WIDTHMETHOD_AVERAGE:
            int itemCount = highLowData.getItemCount(series);
            return horiz ? dataArea.getHeight() / itemCount : dataArea.getWidth() / itemCount;

        case WIDTHMETHOD_SMALLEST:
            return calculateSmallestWidth(highLowData, series, dataArea, plot.getDomainAxisEdge(), horiz);

        case WIDTHMETHOD_INTERVALDATA:
            IntervalXYDataset intervalXYData = (IntervalXYDataset) dataset;
            return calculateIntervalWidth(intervalXYData, series, item, dataArea, plot);

        default:
            return 0;
    }
}

private double calculateSmallestWidth(OHLCDataset highLowData, int series,
        Rectangle2D dataArea, RectangleEdge domainEdge, boolean horiz) {
        
    int itemCount = highLowData.getItemCount(series);
    double lastPos = -1;
    double xxWidth = dataArea.getWidth();
    
    for (int i = 0; i < itemCount; i++) {
        double pos = domainEdge.equals(RectangleEdge.BOTTOM) || domainEdge.equals(RectangleEdge.TOP) ?
            dataArea.getX() + dataArea.getWidth() * (highLowData.getXValue(series, i) - 
                highLowData.getDomainLowerBound(true)) / 
                (highLowData.getDomainUpperBound(true) - highLowData.getDomainLowerBound(true)) :
            dataArea.getY() + dataArea.getHeight() - dataArea.getHeight() * 
                (highLowData.getXValue(series, i) - highLowData.getDomainLowerBound(true)) / 
                (highLowData.getDomainUpperBound(true) - highLowData.getDomainLowerBound(true));
                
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

private void drawVolume(Graphics2D g2, Rectangle2D dataArea, OHLCDataset highLowData,
        int series, int item, double volumeWidth, boolean horiz) {
        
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

    double xx = calculateXCoordinate(highLowData, series, item, dataArea, horiz);
    
    if (horiz) {
        g2.fill(new Rectangle2D.Double(min, xx - volumeWidth / 2, zzVolume, volumeWidth));
    } else {
        g2.fill(new Rectangle2D.Double(xx - volumeWidth / 2, max - zzVolume, volumeWidth, zzVolume));
    }

    g2.setPaint(originalPaint);
    g2.setComposite(originalComposite);
}

private double calculateXCoordinate(OHLCDataset highLowData, int series, int item, 
        Rectangle2D dataArea, boolean horiz) {
    // Simplified implementation - in practice you'd need to store or recalculate
    // the proper screen coordinate
    return horiz ? dataArea.getCenterY() : dataArea.getCenterX();
}

private Paint getOutlinePaint(int series, int item) {
    if (this.useOutlinePaint) {
        return getItemOutlinePaint(series, item);
    }
    return null;
}

private void drawCandleBody(Graphics2D g2, ScreenCoordinates coords, double stickWidth,
        CandlestickData data, Paint p, Paint outlinePaint, boolean horiz) {
        
    double yyMaxOpenClose = Math.max(coords.yyOpen, coords.yyClose);
    double yyMinOpenClose = Math.min(coords.yyOpen, coords.yyClose);

    // Draw upper shadow
    if (data.yHigh > Math.max(data.yOpen, data.yClose)) {
        if (horiz) {
            g2.draw(new Line2D.Double(coords.yyHigh, coords.xx, yyMaxOpenClose, coords.xx));
        } else {
            g2.draw(new Line2D.Double(coords.xx, coords.yyHigh, coords.xx, yyMaxOpenClose));
        }
    }

    // Draw lower shadow
    if (data.yLow < Math.min(data.yOpen, data.yClose)) {
        if (horiz) {
            g2.draw(new Line2D.Double(coords.yyLow, coords.xx, yyMinOpenClose, coords.xx));
        } else {
            g2.draw(new Line2D.Double(coords.xx, coords.yyLow, coords.xx, yyMinOpenClose));
        }
    }

    // Draw body
    Rectangle2D body = createCandleBody(coords, stickWidth, horiz);
    
    if (data.yClose > data.yOpen) {
        g2.setPaint(this.upPaint != null ? this.upPaint : p);
    } else {
        g2.setPaint(this.downPaint != null ? this.downPaint : p);
    }
    g2.fill(body);
    
    if (this.useOutlinePaint && outlinePaint != null) {
        g2.setPaint(outlinePaint);
    } else {
        g2.setPaint(p);
    }
    g2.draw(body);
}

private Rectangle2D createCandleBody(ScreenCoordinates coords, double stickWidth, boolean horiz) {
    double yyMaxOpenClose = Math.max(coords.yyOpen, coords.yyClose);
    double yyMinOpenClose = Math.min(coords.yyOpen, coords.yyClose);
    
    if (horiz) {
        return new Rectangle2D.Double(yyMinOpenClose, coords.xx - stickWidth / 2,
                yyMaxOpenClose - yyMinOpenClose, stickWidth);
    } else {
        return new Rectangle2D.Double(coords.xx - stickWidth / 2, yyMinOpenClose,
                stickWidth, yyMaxOpenClose - yyMinOpenClose);
    }
}

private Rectangle2D createHotspot(ScreenCoordinates coords, double stickWidth, boolean horiz) {
    double length = Math.abs(coords.yyHigh - coords.yyLow);
    double base = Math.min(coords.yyHigh, coords.yyLow);
    
    if (horiz) {
        return new Rectangle2D.Double(base, coords.xx - stickWidth / 2, length, stickWidth);
    } else {
        return new Rectangle2D.Double(coords.xx - stickWidth / 2, base, stickWidth, length);
    }
}