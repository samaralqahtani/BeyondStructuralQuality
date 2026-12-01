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
    boolean isHorizontal = orientation == PlotOrientation.HORIZONTAL;

    EntityCollection entities = getEntityCollection(info);
    OHLCDataset highLowData = (OHLCDataset) dataset;

    CandlestickData candleData = extractCandlestickData(highLowData, series, item);
    CoordinateData coordinates = calculateCoordinates(candleData, domainAxis, rangeAxis, dataArea, plot);

    WidthCalculation widthCalc = calculateWidths(isHorizontal, highLowData, series, item, dataset, domainAxis, dataArea, plot);
    
    Paint paint = getItemPaint(series, item);
    Stroke stroke = getItemStroke(series, item);
    g2.setStroke(stroke);

    if (this.drawVolume) {
        drawVolumeBar(g2, highLowData, series, item, isHorizontal, dataArea, coordinates.xx, widthCalc.volumeWidth);
    }

    Paint outlinePaint = getOutlinePaint(series, item);
    drawCandlestick(g2, coordinates, candleData, widthCalc.stickWidth, isHorizontal, paint, outlinePaint);

    if (entities != null) {
        Rectangle2D hotspot = createHotspot(coordinates, widthCalc.stickWidth, isHorizontal);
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
    
    CoordinateData(double xx, double yyHigh, double yyLow, double yyOpen, double yyClose) {
        this.xx = xx;
        this.yyHigh = yyHigh;
        this.yyLow = yyLow;
        this.yyOpen = yyOpen;
        this.yyClose = yyClose;
    }
}

private static class WidthCalculation {
    final double volumeWidth, stickWidth;
    
    WidthCalculation(double volumeWidth, double stickWidth) {
        this.volumeWidth = volumeWidth;
        this.stickWidth = stickWidth;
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

private CoordinateData calculateCoordinates(CandlestickData data, ValueAxis domainAxis, 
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

private WidthCalculation calculateWidths(boolean isHorizontal, OHLCDataset highLowData, int series, int item,
                                       XYDataset dataset, ValueAxis domainAxis, Rectangle2D dataArea, XYPlot plot) {
    if (this.candleWidth > 0) {
        return new WidthCalculation(this.candleWidth, this.candleWidth);
    }

    double xxWidth = calculateAutoWidth(isHorizontal, highLowData, series, item, dataset, domainAxis, dataArea, plot);
    xxWidth -= 2 * this.autoWidthGap;
    xxWidth *= this.autoWidthFactor;
    xxWidth = Math.min(xxWidth, this.maxCandleWidth);
    
    double volumeWidth = Math.max(Math.min(1, this.maxCandleWidth), xxWidth);
    double stickWidth = Math.max(Math.min(3, this.maxCandleWidth), xxWidth);
    
    return new WidthCalculation(volumeWidth, stickWidth);
}

private double calculateAutoWidth(boolean isHorizontal, OHLCDataset highLowData, int series, int item,
                                XYDataset dataset, ValueAxis domainAxis, Rectangle2D dataArea, XYPlot plot) {
    switch (this.autoWidthMethod) {
        case WIDTHMETHOD_AVERAGE:
            int itemCount = highLowData.getItemCount(series);
            return isHorizontal ? dataArea.getHeight() / itemCount : dataArea.getWidth() / itemCount;

        case WIDTHMETHOD_SMALLEST:
            return calculateSmallestWidth(highLowData, series, domainAxis, dataArea, plot);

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

private double calculateSmallestWidth(OHLCDataset highLowData, int series, 
                                    ValueAxis domainAxis, Rectangle2D dataArea, XYPlot plot) {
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

private Paint getOutlinePaint(int series, int item) {
    if (this.useOutlinePaint) {
        return getItemOutlinePaint(series, item);
    }
    return null;
}

private void drawVolumeBar(Graphics2D g2, OHLCDataset highLowData, int series, int item, 
                         boolean isHorizontal, Rectangle2D dataArea, double xx, double volumeWidth) {
    int volume = (int) highLowData.getVolumeValue(series, item);
    double volumeHeight = volume / this.maxVolume;

    double min, max;
    if (isHorizontal) {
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

    if (isHorizontal) {
        g2.fill(new Rectangle2D.Double(min, xx - volumeWidth / 2, zzVolume, volumeWidth));
    } else {
        g2.fill(new Rectangle2D.Double(xx - volumeWidth / 2, max - zzVolume, volumeWidth, zzVolume));
    }

    g2.setPaint(originalPaint);
    g2.setComposite(originalComposite);
}

private void drawCandlestick(Graphics2D g2, CoordinateData coords, CandlestickData data,
                           double stickWidth, boolean isHorizontal, Paint paint, Paint outlinePaint) {
    double yyMaxOpenClose = Math.max(coords.yyOpen, coords.yyClose);
    double yyMinOpenClose = Math.min(coords.yyOpen, coords.yyClose);
    double maxOpenClose = Math.max(data.yOpen, data.yClose);
    double minOpenClose = Math.min(data.yOpen, data.yClose);

    // Draw upper shadow
    if (data.yHigh > maxOpenClose) {
        drawLine(g2, isHorizontal, coords.xx, coords.yyHigh, coords.xx, yyMaxOpenClose);
    }

    // Draw lower shadow
    if (data.yLow < minOpenClose) {
        drawLine(g2, isHorizontal, coords.xx, coords.yyLow, coords.xx, yyMinOpenClose);
    }

    // Draw body
    Rectangle2D body = createBodyRectangle(coords, stickWidth, isHorizontal, yyMinOpenClose, yyMaxOpenClose);
    Paint bodyPaint = determineBodyPaint(data.yClose > data.yOpen, paint);
    g2.setPaint(bodyPaint);
    g2.fill(body);

    if (outlinePaint != null) {
        g2.setPaint(outlinePaint);
    } else {
        g2.setPaint(paint);
    }
    g2.draw(body);
}

private void drawLine(Graphics2D g2, boolean isHorizontal, double x1, double y1, double x2, double y2) {
    if (isHorizontal) {
        g2.draw(new Line2D.Double(y1, x1, y2, x2));
    } else {
        g2.draw(new Line2D.Double(x1, y1, x2, y2));
    }
}

private Rectangle2D createBodyRectangle(CoordinateData coords, double stickWidth, boolean isHorizontal,
                                      double yyMinOpenClose, double yyMaxOpenClose) {
    if (isHorizontal) {
        return new Rectangle2D.Double(yyMinOpenClose, coords.xx - stickWidth / 2,
                                    yyMaxOpenClose - yyMinOpenClose, stickWidth);
    } else {
        return new Rectangle2D.Double(coords.xx - stickWidth / 2, yyMinOpenClose,
                                    stickWidth, yyMaxOpenClose - yyMinOpenClose);
    }
}

private Paint determineBodyPaint(boolean isUp, Paint defaultPaint) {
    if (isUp) {
        return this.upPaint != null ? this.upPaint : defaultPaint;
    } else {
        return this.downPaint != null ? this.downPaint : defaultPaint;
    }
}

private Rectangle2D createHotspot(CoordinateData coords, double stickWidth, boolean isHorizontal) {
    double length = Math.abs(coords.yyHigh - coords.yyLow);
    double base = Math.min(coords.yyHigh, coords.yyLow);
    
    if (isHorizontal) {
        return new Rectangle2D.Double(base, coords.xx - stickWidth / 2, length, stickWidth);
    } else {
        return new Rectangle2D.Double(coords.xx - stickWidth / 2, base, stickWidth, length);
    }
}