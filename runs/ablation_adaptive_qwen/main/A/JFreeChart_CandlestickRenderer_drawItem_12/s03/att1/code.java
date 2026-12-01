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

    EntityCollection entities = getEntityCollection(info);
    OHLCDataset highLowData = (OHLCDataset) dataset;

    CandleData candleData = extractCandleData(highLowData, series, item);
    CoordinateData coordinates = convertToCoordinates(candleData, domainAxis, rangeAxis, dataArea, plot);
    
    double stickWidth = calculateStickWidth(horiz, dataArea, highLowData, series, item, dataset, plot);
    
    drawVolumeIfNeeded(g2, horiz, dataArea, highLowData, series, item, stickWidth);
    
    Paint p = getItemPaint(series, item);
    Paint outlinePaint = getOutlinePaintIfNeeded(series, item);
    Stroke s = getItemStroke(series, item);
    g2.setStroke(s);

    drawCandleBody(g2, horiz, coordinates, stickWidth, p, outlinePaint, candleData);
    
    if (entities != null) {
        Rectangle2D hotspot = createHotspotRectangle(horiz, coordinates, stickWidth);
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    if (info != null) {
        return info.getOwner().getEntityCollection();
    }
    return null;
}

private static class CandleData {
    final double x, yHigh, yLow, yOpen, yClose;
    
    CandleData(double x, double yHigh, double yLow, double yOpen, double yClose) {
        this.x = x;
        this.yHigh = yHigh;
        this.yLow = yLow;
        this.yOpen = yOpen;
        this.yClose = yClose;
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

private CandleData extractCandleData(OHLCDataset highLowData, int series, int item) {
    double x = highLowData.getXValue(series, item);
    double yHigh = highLowData.getHighValue(series, item);
    double yLow = highLowData.getLowValue(series, item);
    double yOpen = highLowData.getOpenValue(series, item);
    double yClose = highLowData.getCloseValue(series, item);
    return new CandleData(x, yHigh, yLow, yOpen, yClose);
}

private CoordinateData convertToCoordinates(CandleData candleData, ValueAxis domainAxis, 
                                          ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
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
                                 int series, int item, XYDataset dataset, XYPlot plot) {
    if (this.candleWidth > 0) {
        return this.candleWidth;
    }

    double xxWidth = calculateAutoWidth(horiz, dataArea, highLowData, series, item, dataset, plot);
    xxWidth -= 2 * this.autoWidthGap;
    xxWidth *= this.autoWidthFactor;
    xxWidth = Math.min(xxWidth, this.maxCandleWidth);
    
    return Math.max(Math.min(3, this.maxCandleWidth), xxWidth);
}

private double calculateAutoWidth(boolean horiz, Rectangle2D dataArea, OHLCDataset highLowData, 
                                 int series, int item, XYDataset dataset, XYPlot plot) {
    switch (this.autoWidthMethod) {
        case WIDTHMETHOD_AVERAGE:
            int itemCount = highLowData.getItemCount(series);
            return horiz ? dataArea.getHeight() / itemCount : dataArea.getWidth() / itemCount;

        case WIDTHMETHOD_SMALLEST:
            return calculateSmallestWidth(horiz, dataArea, highLowData, series, plot);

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
                                     int series, XYPlot plot) {
    int itemCount = highLowData.getItemCount(series);
    double lastPos = -1;
    double xxWidth = dataArea.getWidth();
    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    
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

private void drawVolumeIfNeeded(Graphics2D g2, boolean horiz, Rectangle2D dataArea, 
                               OHLCDataset highLowData, int series, int item, double stickWidth) {
    if (!this.drawVolume) {
        return;
    }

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
        g2.fill(new Rectangle2D.Double(min, 
               ((CoordinateData) null).xx - stickWidth / 2, zzVolume, stickWidth));
    } else {
        double xx = highLowData.getXValue(series, item);
        g2.fill(new Rectangle2D.Double(xx - stickWidth / 2, 
               max - zzVolume, stickWidth, zzVolume));
    }

    g2.setPaint(originalPaint);
    g2.setComposite(originalComposite);
}

private Paint getOutlinePaintIfNeeded(int series, int item) {
    if (this.useOutlinePaint) {
        return getItemOutlinePaint(series, item);
    }
    return null;
}

private void drawCandleBody(Graphics2D g2, boolean horiz, CoordinateData coords, 
                           double stickWidth, Paint p, Paint outlinePaint, CandleData candleData) {
    double yyMaxOpenClose = Math.max(coords.yyOpen, coords.yyClose);
    double yyMinOpenClose = Math.min(coords.yyOpen, coords.yyClose);

    drawShadows(g2, horiz, coords.xx, coords.yyHigh, coords.yyLow, yyMaxOpenClose, yyMinOpenClose, 
                candleData.yHigh, candleData.yLow, candleData.yOpen, candleData.yClose);

    Rectangle2D body = createBodyRectangle(horiz, coords.xx, yyMinOpenClose, yyMaxOpenClose, stickWidth);
    
    Paint fillPaint = candleData.yClose > candleData.yOpen ? 
        (this.upPaint != null ? this.upPaint : p) : 
        (this.downPaint != null ? this.downPaint : p);
        
    g2.setPaint(fillPaint);
    g2.fill(body);
    
    g2.setPaint(outlinePaint != null ? outlinePaint : p);
    g2.draw(body);
}

private void drawShadows(Graphics2D g2, boolean horiz, double xx, double yyHigh, double yyLow,
                        double yyMaxOpenClose, double yyMinOpenClose, double yHigh, double yLow,
                        double yOpen, double yClose) {
    // Draw upper shadow
    if (yHigh > Math.max(yOpen, yClose)) {
        if (horiz) {
            g2.draw(new Line2D.Double(yyHigh, xx, yyMaxOpenClose, xx));
        } else {
            g2.draw(new Line2D.Double(xx, yyHigh, xx, yyMaxOpenClose));
        }
    }

    // Draw lower shadow
    if (yLow < Math.min(yOpen, yClose)) {
        if (horiz) {
            g2.draw(new Line2D.Double(yyLow, xx, yyMinOpenClose, xx));
        } else {
            g2.draw(new Line2D.Double(xx, yyLow, xx, yyMinOpenClose));
        }
    }
}

private Rectangle2D createBodyRectangle(boolean horiz, double xx, double yyMinOpenClose, 
                                       double yyMaxOpenClose, double stickWidth) {
    if (horiz) {
        return new Rectangle2D.Double(yyMinOpenClose, xx - stickWidth / 2,
                yyMaxOpenClose - yyMinOpenClose, stickWidth);
    } else {
        return new Rectangle2D.Double(xx - stickWidth / 2, yyMinOpenClose,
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