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

    boolean horiz = setupOrientation(plot);
    if (!horiz && plot.getOrientation() != PlotOrientation.VERTICAL) {
        return;
    }

    EntityCollection entities = getEntities(info);
    OHLCDataset highLowData = (OHLCDataset) dataset;

    CandlestickData candleData = extractCandleData(highLowData, series, item);
    TransformedCoordinates coords = transformCoordinates(domainAxis, rangeAxis, dataArea, plot, candleData);

    double stickWidth = calculateStickWidth(dataArea, domainAxis, plot, dataset, series, item, horiz);
    
    if (this.drawVolume) {
        drawVolumeBars(g2, dataArea, highLowData, series, item, stickWidth, horiz);
    }

    drawCandlestick(g2, coords, stickWidth, horiz, candleData);
    
    Rectangle2D hotspot = createHotspot(coords, stickWidth, horiz);
    
    if (entities != null) {
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}

private boolean setupOrientation(XYPlot plot) {
    PlotOrientation orientation = plot.getOrientation();
    return orientation == PlotOrientation.HORIZONTAL;
}

private EntityCollection getEntities(PlotRenderingInfo info) {
    if (info != null) {
        return info.getOwner().getEntityCollection();
    }
    return null;
}

private static class CandlestickData {
    double x, yHigh, yLow, yOpen, yClose;
    double xx, yyHigh, yyLow, yyOpen, yyClose;
}

private CandlestickData extractCandleData(OHLCDataset highLowData, int series, int item) {
    CandlestickData data = new CandlestickData();
    data.x = highLowData.getXValue(series, item);
    data.yHigh = highLowData.getHighValue(series, item);
    data.yLow = highLowData.getLowValue(series, item);
    data.yOpen = highLowData.getOpenValue(series, item);
    data.yClose = highLowData.getCloseValue(series, item);
    return data;
}

private TransformedCoordinates transformCoordinates(ValueAxis domainAxis, ValueAxis rangeAxis, 
        Rectangle2D dataArea, XYPlot plot, CandlestickData data) {
    
    TransformedCoordinates coords = new TransformedCoordinates();
    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    coords.xx = domainAxis.valueToJava2D(data.x, dataArea, domainEdge);

    RectangleEdge edge = plot.getRangeAxisEdge();
    coords.yyHigh = rangeAxis.valueToJava2D(data.yHigh, dataArea, edge);
    coords.yyLow = rangeAxis.valueToJava2D(data.yLow, dataArea, edge);
    coords.yyOpen = rangeAxis.valueToJava2D(data.yOpen, dataArea, edge);
    coords.yyClose = rangeAxis.valueToJava2D(data.yClose, dataArea, edge);
    
    return coords;
}

private static class TransformedCoordinates {
    double xx, yyHigh, yyLow, yyOpen, yyClose;
}

private double calculateStickWidth(Rectangle2D dataArea, ValueAxis domainAxis, XYPlot plot,
        XYDataset dataset, int series, int item, boolean horiz) {
    
    if (this.candleWidth > 0) {
        return this.candleWidth;
    }

    double xxWidth = calculateAutoWidth(dataArea, domainAxis, plot, dataset, series, item, horiz);
    xxWidth -= 2 * this.autoWidthGap;
    xxWidth *= this.autoWidthFactor;
    xxWidth = Math.min(xxWidth, this.maxCandleWidth);
    
    return Math.max(Math.min(3, this.maxCandleWidth), xxWidth);
}

private double calculateAutoWidth(Rectangle2D dataArea, ValueAxis domainAxis, XYPlot plot,
        XYDataset dataset, int series, int item, boolean horiz) {
    
    OHLCDataset highLowData = (OHLCDataset) dataset;
    
    switch (this.autoWidthMethod) {
        case WIDTHMETHOD_AVERAGE:
            int itemCount = highLowData.getItemCount(series);
            return horiz ? dataArea.getHeight() / itemCount : dataArea.getWidth() / itemCount;

        case WIDTHMETHOD_SMALLEST:
            return calculateSmallestWidth(dataArea, domainAxis, plot, highLowData, series, horiz);

        case WIDTHMETHOD_INTERVALDATA:
            IntervalXYDataset intervalXYData = (IntervalXYDataset) dataset;
            double startPos = domainAxis.valueToJava2D(
                    intervalXYData.getStartXValue(series, item),
                    dataArea, plot.getDomainAxisEdge());
            double endPos = domainAxis.valueToJava2D(
                    intervalXYData.getEndXValue(series, item),
                    dataArea, plot.getDomainAxisEdge());
            return Math.abs(endPos - startPos);

        default:
            return 0;
    }
}

private double calculateSmallestWidth(Rectangle2D dataArea, ValueAxis domainAxis, XYPlot plot,
        OHLCDataset highLowData, int series, boolean horiz) {
    
    int itemCount = highLowData.getItemCount(series);
    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    double lastPos = -1;
    double xxWidth = dataArea.getWidth();
    
    for (int i = 0; i < itemCount; i++) {
        double pos = domainAxis.valueToJava2D(
                highLowData.getXValue(series, i), dataArea, domainEdge);
        if (lastPos != -1) {
            xxWidth = Math.min(xxWidth, Math.abs(pos - lastPos));
        }
        lastPos = pos;
    }
    return xxWidth;
}

private void drawVolumeBars(Graphics2D g2, Rectangle2D dataArea, OHLCDataset highLowData,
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

    double xx = domainAxis.valueToJava2D(highLowData.getXValue(series, item), dataArea, plot.getDomainAxisEdge());
    
    if (horiz) {
        g2.fill(new Rectangle2D.Double(min, xx - volumeWidth / 2, zzVolume, volumeWidth));
    } else {
        g2.fill(new Rectangle2D.Double(xx - volumeWidth / 2, max - zzVolume, volumeWidth, zzVolume));
    }

    g2.setPaint(originalPaint);
    g2.setComposite(originalComposite);
}

private void drawCandlestick(Graphics2D g2, TransformedCoordinates coords, double stickWidth, 
        boolean horiz, CandlestickData data) {
    
    Paint p = getItemPaint(0, 0); // Using dummy values as original didn't use actual series/item
    Stroke s = getItemStroke(0, 0);
    g2.setStroke(s);

    drawShadows(g2, coords, horiz, data);
    
    Rectangle2D body = createCandleBody(coords, stickWidth, horiz, data);
    fillCandleBody(g2, body, data);
    drawCandleOutline(g2, body, p);
}

private void drawShadows(Graphics2D g2, TransformedCoordinates coords, boolean horiz, CandlestickData data) {
    double yyMaxOpenClose = Math.max(coords.yyOpen, coords.yyClose);
    double yyMinOpenClose = Math.min(coords.yyOpen, coords.yyClose);
    double maxOpenClose = Math.max(data.yOpen, data.yClose);
    double minOpenClose = Math.min(data.yOpen, data.yClose);

    // Draw upper shadow
    if (data.yHigh > maxOpenClose) {
        if (horiz) {
            g2.draw(new Line2D.Double(coords.yyHigh, coords.xx, yyMaxOpenClose, coords.xx));
        } else {
            g2.draw(new Line2D.Double(coords.xx, coords.yyHigh, coords.xx, yyMaxOpenClose));
        }
    }

    // Draw lower shadow
    if (data.yLow < minOpenClose) {
        if (horiz) {
            g2.draw(new Line2D.Double(coords.yyLow, coords.xx, yyMinOpenClose, coords.xx));
        } else {
            g2.draw(new Line2D.Double(coords.xx, coords.yyLow, coords.xx, yyMinOpenClose));
        }
    }
}

private Rectangle2D createCandleBody(TransformedCoordinates coords, double stickWidth, 
        boolean horiz, CandlestickData data) {
    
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

private void fillCandleBody(Graphics2D g2, Rectangle2D body, CandlestickData data) {
    Paint p = getItemPaint(0, 0);
    
    if (data.yClose > data.yOpen) {
        if (this.upPaint != null) {
            g2.setPaint(this.upPaint);
        } else {
            g2.setPaint(p);
        }
        g2.fill(body);
    } else {
        if (this.downPaint != null) {
            g2.setPaint(this.downPaint);
        } else {
            g2.setPaint(p);
        }
        g2.fill(body);
    }
}

private void drawCandleOutline(Graphics2D g2, Rectangle2D body, Paint defaultPaint) {
    Paint outlinePaint = null;
    if (this.useOutlinePaint) {
        outlinePaint = getItemOutlinePaint(0, 0);
    }
    
    if (this.useOutlinePaint) {
        g2.setPaint(outlinePaint);
    } else {
        g2.setPaint(defaultPaint);
    }
    g2.draw(body);
}

private Rectangle2D createHotspot(TransformedCoordinates coords, double stickWidth, boolean horiz) {
    double length = Math.abs(coords.yyHigh - coords.yyLow);
    double base = Math.min(coords.yyHigh, coords.yyLow);
    
    if (horiz) {
        return new Rectangle2D.Double(base, coords.xx - stickWidth / 2, length, stickWidth);
    } else {
        return new Rectangle2D.Double(coords.xx - stickWidth / 2, base, stickWidth, length);
    }
}