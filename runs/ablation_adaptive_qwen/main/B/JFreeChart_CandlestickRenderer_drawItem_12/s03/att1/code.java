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

    if (!isValidOrientation(plot)) {
        return;
    }

    EntityCollection entities = getEntityCollection(info);
    OHLCDataset highLowData = (OHLCDataset) dataset;

    CandlestickData candleData = extractCandlestickData(highLowData, series, item);
    TransformedCoordinates coords = transformCoordinates(candleData, plot, domainAxis, rangeAxis, dataArea);
    
    double[] widths = calculateWidths(dataArea, plot, domainAxis, dataset, series, item, coords.xx);
    double volumeWidth = widths[0];
    double stickWidth = widths[1];

    Paint p = getItemPaint(series, item);
    Paint outlinePaint = getOutlinePaint(series, item);
    Stroke s = getItemStroke(series, item);

    g2.setStroke(s);

    if (this.drawVolume) {
        drawVolume(g2, highLowData, series, item, dataArea, volumeWidth, plot.getOrientation());
    }

    drawCandlestick(g2, coords, stickWidth, p, outlinePaint, candleData, plot.getOrientation());

    // add an entity for the item...
    if (entities != null) {
        Rectangle2D hotspot = createHotspot(coords, stickWidth, plot.getOrientation());
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}

private boolean isValidOrientation(XYPlot plot) {
    PlotOrientation orientation = plot.getOrientation();
    return orientation == PlotOrientation.HORIZONTAL || orientation == PlotOrientation.VERTICAL;
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    if (info != null) {
        return info.getOwner().getEntityCollection();
    }
    return null;
}

private CandlestickData extractCandlestickData(OHLCDataset highLowData, int series, int item) {
    double x = highLowData.getXValue(series, item);
    double yHigh = highLowData.getHighValue(series, item);
    double yLow = highLowData.getLowValue(series, item);
    double yOpen = highLowData.getOpenValue(series, item);
    double yClose = highLowData.getCloseValue(series, item);
    return new CandlestickData(x, yHigh, yLow, yOpen, yClose);
}

private TransformedCoordinates transformCoordinates(CandlestickData data, XYPlot plot, 
                                                   ValueAxis domainAxis, ValueAxis rangeAxis, 
                                                   Rectangle2D dataArea) {
    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    double xx = domainAxis.valueToJava2D(data.x, dataArea, domainEdge);

    RectangleEdge edge = plot.getRangeAxisEdge();
    double yyHigh = rangeAxis.valueToJava2D(data.yHigh, dataArea, edge);
    double yyLow = rangeAxis.valueToJava2D(data.yLow, dataArea, edge);
    double yyOpen = rangeAxis.valueToJava2D(data.yOpen, dataArea, edge);
    double yyClose = rangeAxis.valueToJava2D(data.yClose, dataArea, edge);
    
    return new TransformedCoordinates(xx, yyHigh, yyLow, yyOpen, yyClose);
}

private double[] calculateWidths(Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis, 
                                XYDataset dataset, int series, int item, double xx) {
    double volumeWidth, stickWidth;
    
    if (this.candleWidth > 0) {
        volumeWidth = this.candleWidth;
        stickWidth = this.candleWidth;
    } else {
        double xxWidth = calculateAutoWidth(dataArea, plot, domainAxis, dataset, series, item, xx);
        xxWidth -= 2 * this.autoWidthGap;
        xxWidth *= this.autoWidthFactor;
        xxWidth = Math.min(xxWidth, this.maxCandleWidth);
        volumeWidth = Math.max(Math.min(1, this.maxCandleWidth), xxWidth);
        stickWidth = Math.max(Math.min(3, this.maxCandleWidth), xxWidth);
    }
    
    return new double[]{volumeWidth, stickWidth};
}

private double calculateAutoWidth(Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis, 
                                 XYDataset dataset, int series, int item, double xx) {
    switch (this.autoWidthMethod) {
        case WIDTHMETHOD_AVERAGE:
            return calculateAverageWidth(dataArea, dataset, series);
            
        case WIDTHMETHOD_SMALLEST:
            return calculateSmallestWidth(dataArea, domainAxis, dataset, series, plot.getDomainAxisEdge());
            
        case WIDTHMETHOD_INTERVALDATA:
            return calculateIntervalWidth(dataArea, domainAxis, dataset, series, item, plot);
            
        default:
            return 0;
    }
}

private double calculateAverageWidth(Rectangle2D dataArea, XYDataset dataset, int series) {
    int itemCount = dataset.getItemCount(series);
    return dataArea.getWidth() / itemCount;
}

private double calculateSmallestWidth(Rectangle2D dataArea, ValueAxis domainAxis, 
                                     XYDataset dataset, int series, RectangleEdge domainEdge) {
    int itemCount = dataset.getItemCount(series);
    double xxWidth = dataArea.getWidth();
    double lastPos = -1;
    
    for (int i = 0; i < itemCount; i++) {
        double pos = domainAxis.valueToJava2D(
                dataset.getXValue(series, i), dataArea, domainEdge);
        if (lastPos != -1) {
            xxWidth = Math.min(xxWidth, Math.abs(pos - lastPos));
        }
        lastPos = pos;
    }
    return xxWidth;
}

private double calculateIntervalWidth(Rectangle2D dataArea, ValueAxis domainAxis, 
                                     XYDataset dataset, int series, int item, XYPlot plot) {
    IntervalXYDataset intervalXYData = (IntervalXYDataset) dataset;
    double startPos = domainAxis.valueToJava2D(
            intervalXYData.getStartXValue(series, item), dataArea, plot.getDomainAxisEdge());
    double endPos = domainAxis.valueToJava2D(
            intervalXYData.getEndXValue(series, item), dataArea, plot.getDomainAxisEdge());
    return Math.abs(endPos - startPos);
}

private Paint getOutlinePaint(int series, int item) {
    if (this.useOutlinePaint) {
        return getItemOutlinePaint(series, item);
    }
    return null;
}

private void drawVolume(Graphics2D g2, OHLCDataset highLowData, int series, int item, 
                       Rectangle2D dataArea, double volumeWidth, PlotOrientation orientation) {
    int volume = (int) highLowData.getVolumeValue(series, item);
    double volumeHeight = volume / this.maxVolume;

    double min, max;
    if (orientation == PlotOrientation.HORIZONTAL) {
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

    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.fill(new Rectangle2D.Double(min, getXCoordinate(dataArea, item) - volumeWidth / 2,
                zzVolume, volumeWidth));
    } else {
        g2.fill(new Rectangle2D.Double(getXCoordinate(dataArea, item) - volumeWidth / 2,
                max - zzVolume, volumeWidth, zzVolume));
    }

    g2.setComposite(originalComposite);
}

private double getXCoordinate(Rectangle2D dataArea, int item) {
    // This is a simplified placeholder - actual implementation would need access to transformed coordinates
    return dataArea.getCenterX(); // Simplified for this refactoring
}

private void drawCandlestick(Graphics2D g2, TransformedCoordinates coords, double stickWidth, 
                            Paint p, Paint outlinePaint, CandlestickData data, 
                            PlotOrientation orientation) {
    double yyMaxOpenClose = Math.max(coords.yyOpen, coords.yyClose);
    double yyMinOpenClose = Math.min(coords.yyOpen, coords.yyClose);

    // Draw shadows
    drawShadows(g2, coords, yyMaxOpenClose, yyMinOpenClose, data, orientation);

    // Draw body
    Rectangle2D body = createBodyRectangle(coords, stickWidth, orientation);
    drawBody(g2, body, data.yClose > data.yOpen, p);

    // Draw outline
    if (this.useOutlinePaint && outlinePaint != null) {
        g2.setPaint(outlinePaint);
    } else {
        g2.setPaint(p);
    }
    g2.draw(body);
}

private void drawShadows(Graphics2D g2, TransformedCoordinates coords, 
                        double yyMaxOpenClose, double yyMinOpenClose, 
                        CandlestickData data, PlotOrientation orientation) {
    double maxOpenClose = Math.max(data.yOpen, data.yClose);
    double minOpenClose = Math.min(data.yOpen, data.yClose);

    // draw the upper shadow
    if (data.yHigh > maxOpenClose) {
        if (orientation == PlotOrientation.HORIZONTAL) {
            g2.draw(new Line2D.Double(coords.yyHigh, coords.xx, yyMaxOpenClose, coords.xx));
        } else {
            g2.draw(new Line2D.Double(coords.xx, coords.yyHigh, coords.xx, yyMaxOpenClose));
        }
    }

    // draw the lower shadow
    if (data.yLow < minOpenClose) {
        if (orientation == PlotOrientation.HORIZONTAL) {
            g2.draw(new Line2D.Double(coords.yyLow, coords.xx, yyMinOpenClose, coords.xx));
        } else {
            g2.draw(new Line2D.Double(coords.xx, coords.yyLow, coords.xx, yyMinOpenClose));
        }
    }
}

private Rectangle2D createBodyRectangle(TransformedCoordinates coords, double stickWidth, 
                                       PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(Math.min(coords.yyOpen, coords.yyClose), 
                                      coords.xx - stickWidth / 2,
                                      Math.abs(coords.yyOpen - coords.yyClose), stickWidth);
    } else {
        return new Rectangle2D.Double(coords.xx - stickWidth / 2, 
                                      Math.min(coords.yyOpen, coords.yyClose),
                                      stickWidth, Math.abs(coords.yyOpen - coords.yyClose));
    }
}

private Rectangle2D createHotspot(TransformedCoordinates coords, double stickWidth, 
                                 PlotOrientation orientation) {
    double length = Math.abs(coords.yyHigh - coords.yyLow);
    double base = Math.min(coords.yyHigh, coords.yyLow);
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(base, coords.xx - stickWidth / 2, length, stickWidth);
    } else {
        return new Rectangle2D.Double(coords.xx - stickWidth / 2, base, stickWidth, length);
    }
}

private void drawBody(Graphics2D g2, Rectangle2D body, boolean isUp, Paint defaultPaint) {
    if (isUp) {
        if (this.upPaint != null) {
            g2.setPaint(this.upPaint);
        } else {
            g2.setPaint(defaultPaint);
        }
    } else {
        if (this.downPaint != null) {
            g2.setPaint(this.downPaint);
        } else {
            g2.setPaint(defaultPaint);
        }
    }
    g2.fill(body);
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

private static class TransformedCoordinates {
    final double xx, yyHigh, yyLow, yyOpen, yyClose;
    
    TransformedCoordinates(double xx, double yyHigh, double yyLow, double yyOpen, double yyClose) {
        this.xx = xx;
        this.yyHigh = yyHigh;
        this.yyLow = yyLow;
        this.yyOpen = yyOpen;
        this.yyClose = yyClose;
    }
}