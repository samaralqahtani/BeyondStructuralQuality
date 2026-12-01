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
    DataPoints dataPoints = extractDataPoints(highLowData, series, item);
    
    AxisConversion conversion = convertToJava2D(dataArea, domainAxis, rangeAxis, plot, dataPoints);

    WidthCalculation widthCalc = calculateWidths(horiz, dataArea, highLowData, series, item, dataset);
    
    renderGraphics(g2, horiz, dataArea, conversion, widthCalc, dataPoints);
    
    PaintSettings paintSettings = setupPaints(series, item);
    g2.setStroke(paintSettings.stroke);
    
    if (drawVolume) {
        drawVolumeBars(g2, horiz, dataArea, conversion, widthCalc, highLowData, series, item);
    }
    
    drawCandlestick(g2, horiz, conversion, widthCalc, dataPoints, paintSettings);
    
    if (entities != null) {
        Rectangle2D hotspot = createHotspotRectangle(horiz, conversion, widthCalc);
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}

private DataPoints extractDataPoints(OHLCDataset highLowData, int series, int item) {
    return new DataPoints(
        highLowData.getXValue(series, item),
        highLowData.getHighValue(series, item),
        highLowData.getLowValue(series, item),
        highLowData.getOpenValue(series, item),
        highLowData.getCloseValue(series, item),
        highLowData.getVolumeValue(series, item)
    );
}

private AxisConversion convertToJava2D(Rectangle2D dataArea, ValueAxis domainAxis, 
                                       ValueAxis rangeAxis, XYPlot plot, DataPoints dataPoints) {
    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    double xx = domainAxis.valueToJava2D(dataPoints.x, dataArea, domainEdge);

    RectangleEdge edge = plot.getRangeAxisEdge();
    double yyHigh = rangeAxis.valueToJava2D(dataPoints.yHigh, dataArea, edge);
    double yyLow = rangeAxis.valueToJava2D(dataPoints.yLow, dataArea, edge);
    double yyOpen = rangeAxis.valueToJava2D(dataPoints.yOpen, dataArea, edge);
    double yyClose = rangeAxis.valueToJava2D(dataPoints.yClose, dataArea, edge);

    return new AxisConversion(xx, yyHigh, yyLow, yyOpen, yyClose);
}

private WidthCalculation calculateWidths(boolean horiz, Rectangle2D dataArea, 
                                          OHLCDataset highLowData, int series, int item, 
                                          XYDataset dataset) {
    double volumeWidth, stickWidth;
    
    if (candleWidth > 0) {
        volumeWidth = candleWidth;
        stickWidth = candleWidth;
    } else {
        double xxWidth = calculateAutoWidth(horiz, dataArea, highLowData, series, item, dataset);
        xxWidth -= 2 * autoWidthGap;
        xxWidth *= autoWidthFactor;
        xxWidth = Math.min(xxWidth, maxCandleWidth);
        volumeWidth = Math.max(Math.min(1, maxCandleWidth), xxWidth);
        stickWidth = Math.max(Math.min(3, maxCandleWidth), xxWidth);
    }
    
    return new WidthCalculation(volumeWidth, stickWidth);
}

private double calculateAutoWidth(boolean horiz, Rectangle2D dataArea, OHLCDataset highLowData, 
                                  int series, int item, XYDataset dataset) {
    int itemCount = highLowData.getItemCount(series);
    
    switch (autoWidthMethod) {
        case WIDTHMETHOD_AVERAGE:
            return horiz ? dataArea.getHeight() / itemCount : dataArea.getWidth() / itemCount;
            
        case WIDTHMETHOD_SMALLEST:
            return calculateSmallestWidth(dataArea, highLowData, series, itemCount);
            
        case WIDTHMETHOD_INTERVALDATA:
            IntervalXYDataset intervalXYData = (IntervalXYDataset) dataset;
            double startPos = ((ValueAxis) domainAxis).valueToJava2D(
                intervalXYData.getStartXValue(series, item), dataArea, 
                ((XYPlot) plot).getDomainAxisEdge());
            double endPos = ((ValueAxis) domainAxis).valueToJava2D(
                intervalXYData.getEndXValue(series, item), dataArea, 
                ((XYPlot) plot).getDomainAxisEdge());
            return Math.abs(endPos - startPos);
            
        default:
            return 0;
    }
}

private double calculateSmallestWidth(Rectangle2D dataArea, OHLCDataset highLowData, 
                                      int series, int itemCount) {
    double lastPos = -1;
    double xxWidth = dataArea.getWidth();
    
    for (int i = 0; i < itemCount; i++) {
        double pos = domainAxis.valueToJava2D(highLowData.getXValue(series, i), 
                                             dataArea, plot.getDomainAxisEdge());
        if (lastPos != -1) {
            xxWidth = Math.min(xxWidth, Math.abs(pos - lastPos));
        }
        lastPos = pos;
    }
    return xxWidth;
}

private PaintSettings setupPaints(int series, int item) {
    Paint p = getItemPaint(series, item);
    Paint outlinePaint = useOutlinePaint ? getItemOutlinePaint(series, item) : null;
    Stroke s = getItemStroke(series, item);
    return new PaintSettings(p, outlinePaint, s);
}

private void renderGraphics(Graphics2D g2, boolean horiz, Rectangle2D dataArea, 
                            AxisConversion conversion, WidthCalculation widthCalc, 
                            DataPoints dataPoints) {
    // Draw upper shadow
    double maxOpenClose = Math.max(dataPoints.yOpen, dataPoints.yClose);
    double yyMaxOpenClose = Math.max(conversion.yyOpen, conversion.yyClose);
    
    if (dataPoints.yHigh > maxOpenClose) {
        if (horiz) {
            g2.draw(new Line2D.Double(conversion.yyHigh, conversion.xx, 
                                     yyMaxOpenClose, conversion.xx));
        } else {
            g2.draw(new Line2D.Double(conversion.xx, conversion.yyHigh, 
                                     conversion.xx, yyMaxOpenClose));
        }
    }

    // Draw lower shadow
    double minOpenClose = Math.min(dataPoints.yOpen, dataPoints.yClose);
    double yyMinOpenClose = Math.min(conversion.yyOpen, conversion.yyClose);
    
    if (dataPoints.yLow < minOpenClose) {
        if (horiz) {
            g2.draw(new Line2D.Double(conversion.yyLow, conversion.xx, 
                                     yyMinOpenClose, conversion.xx));
        } else {
            g2.draw(new Line2D.Double(conversion.xx, conversion.yyLow, 
                                     conversion.xx, yyMinOpenClose));
        }
    }
}

private void drawVolumeBars(Graphics2D g2, boolean horiz, Rectangle2D dataArea, 
                            AxisConversion conversion, WidthCalculation widthCalc, 
                            OHLCDataset highLowData, int series, int item) {
    int volume = (int) highLowData.getVolumeValue(series, item);
    double volumeHeight = volume / maxVolume;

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
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.3f));

    if (horiz) {
        g2.fill(new Rectangle2D.Double(min, conversion.xx - widthCalc.volumeWidth / 2,
                zzVolume, widthCalc.volumeWidth));
    } else {
        g2.fill(new Rectangle2D.Double(conversion.xx - widthCalc.volumeWidth / 2,
                max - zzVolume, widthCalc.volumeWidth, zzVolume));
    }

    g2.setComposite(originalComposite);
}

private void drawCandlestick(Graphics2D g2, boolean horiz, AxisConversion conversion, 
                             WidthCalculation widthCalc, DataPoints dataPoints, 
                             PaintSettings paintSettings) {
    double yyMinOpenClose = Math.min(conversion.yyOpen, conversion.yyClose);
    double yyMaxOpenClose = Math.max(conversion.yyOpen, conversion.yyClose);
    
    Rectangle2D body = createBodyRectangle(horiz, conversion, widthCalc, yyMinOpenClose, yyMaxOpenClose);
    
    if (dataPoints.yClose > dataPoints.yOpen) {
        g2.setPaint(upPaint != null ? upPaint : paintSettings.paint);
    } else {
        g2.setPaint(downPaint != null ? downPaint : paintSettings.paint);
    }
    g2.fill(body);
    
    if (useOutlinePaint) {
        g2.setPaint(paintSettings.outlinePaint);
    } else {
        g2.setPaint(paintSettings.paint);
    }
    g2.draw(body);
}

private Rectangle2D createBodyRectangle(boolean horiz, AxisConversion conversion, 
                                         WidthCalculation widthCalc, 
                                         double yyMinOpenClose, double yyMaxOpenClose) {
    if (horiz) {
        return new Rectangle2D.Double(yyMinOpenClose, conversion.xx - widthCalc.stickWidth / 2,
                yyMaxOpenClose - yyMinOpenClose, widthCalc.stickWidth);
    } else {
        return new Rectangle2D.Double(conversion.xx - widthCalc.stickWidth / 2, yyMinOpenClose,
                widthCalc.stickWidth, yyMaxOpenClose - yyMinOpenClose);
    }
}

private Rectangle2D createHotspotRectangle(boolean horiz, AxisConversion conversion, 
                                            WidthCalculation widthCalc) {
    double length = Math.abs(conversion.yyHigh - conversion.yyLow);
    double base = Math.min(conversion.yyHigh, conversion.yyLow);
    
    if (horiz) {
        return new Rectangle2D.Double(base, conversion.xx - widthCalc.stickWidth / 2,
                length, widthCalc.stickWidth);
    } else {
        return new Rectangle2D.Double(conversion.xx - widthCalc.stickWidth / 2,
                base, widthCalc.stickWidth, length);
    }
}

// Helper classes to encapsulate related data
private static class DataPoints {
    final double x, yHigh, yLow, yOpen, yClose, volume;
    
    DataPoints(double x, double yHigh, double yLow, double yOpen, double yClose, double volume) {
        this.x = x;
        this.yHigh = yHigh;
        this.yLow = yLow;
        this.yOpen = yOpen;
        this.yClose = yClose;
        this.volume = volume;
    }
}

private static class AxisConversion {
    final double xx, yyHigh, yyLow, yyOpen, yyClose;
    
    AxisConversion(double xx, double yyHigh, double yyLow, double yyOpen, double yyClose) {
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

private static class PaintSettings {
    final Paint paint, outlinePaint;
    final Stroke stroke;
    
    PaintSettings(Paint paint, Paint outlinePaint, Stroke stroke) {
        this.paint = paint;
        this.outlinePaint = outlinePaint;
        this.stroke = stroke;
    }
}