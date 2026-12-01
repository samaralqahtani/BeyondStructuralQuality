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

    EntityCollection entities = getEntityCollection(info);
    OHLCDataset highLowData = (OHLCDataset) dataset;

    OHLCValues values = extractOHLCValues(highLowData, series, item);
    Java2DCoordinates coordinates = convertToJava2D(values, domainAxis, rangeAxis, dataArea, plot);

    CandleDimensions dimensions = calculateCandleDimensions(horiz, dataArea, highLowData, series, item);
    
    Paint p = getItemPaint(series, item);
    Paint outlinePaint = getOutlinePaint(series, item);
    Stroke s = getItemStroke(series, item);

    g2.setStroke(s);

    if (this.drawVolume) {
        drawVolumeBars(g2, horiz, dataArea, xx, highLowData, series, item, dimensions.volumeWidth);
    }

    drawCandleBody(g2, horiz, coordinates, dimensions.stickWidth, values, p, outlinePaint);
    
    if (entities != null) {
        addEntity(entities, createHotspotRectangle(horiz, coordinates, dimensions.stickWidth), 
                  dataset, series, item, 0.0, 0.0);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    if (info != null) {
        return info.getOwner().getEntityCollection();
    }
    return null;
}

private OHLCValues extractOHLCValues(OHLCDataset highLowData, int series, int item) {
    return new OHLCValues(
        highLowData.getXValue(series, item),
        highLowData.getHighValue(series, item),
        highLowData.getLowValue(series, item),
        highLowData.getOpenValue(series, item),
        highLowData.getCloseValue(series, item)
    );
}

private Java2DCoordinates convertToJava2D(OHLCValues values, ValueAxis domainAxis, 
                                       ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    double xx = domainAxis.valueToJava2D(values.x, dataArea, domainEdge);

    RectangleEdge edge = plot.getRangeAxisEdge();
    double yyHigh = rangeAxis.valueToJava2D(values.yHigh, dataArea, edge);
    double yyLow = rangeAxis.valueToJava2D(values.yLow, dataArea, edge);
    double yyOpen = rangeAxis.valueToJava2D(values.yOpen, dataArea, edge);
    double yyClose = rangeAxis.valueToJava2D(values.yClose, dataArea, edge);
    
    return new Java2DCoordinates(xx, yyHigh, yyLow, yyOpen, yyClose);
}

private CandleDimensions calculateCandleDimensions(boolean horiz, Rectangle2D dataArea, 
                                                   OHLCDataset highLowData, int series, int item) {
    double volumeWidth, stickWidth;
    
    if (this.candleWidth > 0) {
        volumeWidth = this.candleWidth;
        stickWidth = this.candleWidth;
    } else {
        double xxWidth = calculateAutoWidth(horiz, dataArea, highLowData, series, item);
        xxWidth -= 2 * this.autoWidthGap;
        xxWidth *= this.autoWidthFactor;
        xxWidth = Math.min(xxWidth, this.maxCandleWidth);
        volumeWidth = Math.max(Math.min(1, this.maxCandleWidth), xxWidth);
        stickWidth = Math.max(Math.min(3, this.maxCandleWidth), xxWidth);
    }
    
    return new CandleDimensions(volumeWidth, stickWidth);
}

private double calculateAutoWidth(boolean horiz, Rectangle2D dataArea, 
                                OHLCDataset highLowData, int series, int item) {
    int itemCount = highLowData.getItemCount(series);
    
    switch (this.autoWidthMethod) {
        case WIDTHMETHOD_AVERAGE:
            return horiz ? dataArea.getHeight() / itemCount : dataArea.getWidth() / itemCount;
            
        case WIDTHMETHOD_SMALLEST:
            return calculateSmallestWidth(dataArea, highLowData, series);
            
        case WIDTHMETHOD_INTERVALDATA:
            return calculateIntervalWidth(dataArea, (IntervalXYDataset) highLowData, series, item);
            
        default:
            return 0;
    }
}

private double calculateSmallestWidth(Rectangle2D dataArea, OHLCDataset highLowData, int series) {
    int itemCount = highLowData.getItemCount(series);
    double lastPos = -1;
    double xxWidth = dataArea.getWidth();
    
    for (int i = 0; i < itemCount; i++) {
        double pos = getXCoordinateForItem(highLowData, series, i, dataArea);
        if (lastPos != -1) {
            xxWidth = Math.min(xxWidth, Math.abs(pos - lastPos));
        }
        lastPos = pos;
    }
    return xxWidth;
}

private double calculateIntervalWidth(Rectangle2D dataArea, IntervalXYDataset intervalXYData, 
                                    int series, int item) {
    double startPos = getXCoordinate(intervalXYData, series, item, true, dataArea);
    double endPos = getXCoordinate(intervalXYData, series, item, false, dataArea);
    return Math.abs(endPos - startPos);
}

private double getXCoordinateForItem(OHLCDataset dataset, int series, int item, 
                                   Rectangle2D dataArea) {
    return getXCoordinate(dataset, series, item, false, dataArea);
}

private double getXCoordinate(Object dataset, int series, int item, boolean isStart, 
                            Rectangle2D dataArea) {
    IntervalXYDataset intervalData = (IntervalXYDataset) dataset;
    ValueAxis domainAxis = getDomainAxis(); // Assuming this method exists
    RectangleEdge domainEdge = getDomainAxisEdge(); // Assuming this method exists
    
    double value = isStart ? intervalData.getStartXValue(series, item) : 
                           intervalData.getEndXValue(series, item);
    return domainAxis.valueToJava2D(value, dataArea, domainEdge);
}

private Paint getOutlinePaint(int series, int item) {
    return this.useOutlinePaint ? getItemOutlinePaint(series, item) : null;
}

private void drawVolumeBars(Graphics2D g2, boolean horiz, Rectangle2D dataArea, double xx,
                          OHLCDataset highLowData, int series, int item, double volumeWidth) {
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
    g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.3f));

    if (horiz) {
        g2.fill(new Rectangle2D.Double(min, xx - volumeWidth / 2, zzVolume, volumeWidth));
    } else {
        g2.fill(new Rectangle2D.Double(xx - volumeWidth / 2, max - zzVolume, volumeWidth, zzVolume));
    }

    g2.setComposite(originalComposite);
}

private void drawCandleBody(Graphics2D g2, boolean horiz, Java2DCoordinates coords, 
                          double stickWidth, OHLCValues values, Paint p, Paint outlinePaint) {
    double yyMaxOpenClose = Math.max(coords.yyOpen, coords.yyClose);
    double yyMinOpenClose = Math.min(coords.yyOpen, coords.yyClose);
    
    // Draw shadows
    drawShadows(g2, horiz, coords.xx, coords.yyHigh, coords.yyLow, yyMaxOpenClose, yyMinOpenClose, 
                values.yHigh, values.yLow, values.yOpen, values.yClose);
                
    // Draw body
    Rectangle2D body = createBodyRectangle(horiz, coords.xx, yyMinOpenClose, yyMaxOpenClose, stickWidth);
    
    if (values.yClose > values.yOpen) {
        g2.setPaint(this.upPaint != null ? this.upPaint : p);
    } else {
        g2.setPaint(this.downPaint != null ? this.downPaint : p);
    }
    g2.fill(body);
    
    g2.setPaint(this.useOutlinePaint ? outlinePaint : p);
    g2.draw(body);
}

private void drawShadows(Graphics2D g2, boolean horiz, double xx, double yyHigh, double yyLow,
                       double yyMaxOpenClose, double yyMinOpenClose, 
                       double yHigh, double yLow, double yOpen, double yClose) {
    double maxOpenClose = Math.max(yOpen, yClose);
    double minOpenClose = Math.min(yOpen, yClose);
    
    // Draw upper shadow
    if (yHigh > maxOpenClose) {
        if (horiz) {
            g2.draw(new Line2D.Double(yyHigh, xx, yyMaxOpenClose, xx));
        } else {
            g2.draw(new Line2D.Double(xx, yyHigh, xx, yyMaxOpenClose));
        }
    }

    // Draw lower shadow
    if (yLow < minOpenClose) {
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

private Rectangle2D createHotspotRectangle(boolean horiz, Java2DCoordinates coords, 
                                         double stickWidth) {
    double length = Math.abs(coords.yyHigh - coords.yyLow);
    double base = Math.min(coords.yyHigh, coords.yyLow);
    
    if (horiz) {
        return new Rectangle2D.Double(base, coords.xx - stickWidth / 2, length, stickWidth);
    } else {
        return new Rectangle2D.Double(coords.xx - stickWidth / 2, base, stickWidth, length);
    }
}

// Helper classes to encapsulate related data
private static class OHLCValues {
    final double x, yHigh, yLow, yOpen, yClose;
    
    OHLCValues(double x, double yHigh, double yLow, double yOpen, double yClose) {
        this.x = x;
        this.yHigh = yHigh;
        this.yLow = yLow;
        this.yOpen = yOpen;
        this.yClose = yClose;
    }
}

private static class Java2DCoordinates {
    final double xx, yyHigh, yyLow, yyOpen, yyClose;
    
    Java2DCoordinates(double xx, double yyHigh, double yyLow, double yyOpen, double yyClose) {
        this.xx = xx;
        this.yyHigh = yyHigh;
        this.yyLow = yyLow;
        this.yyOpen = yyOpen;
        this.yyClose = yyClose;
    }
}

private static class CandleDimensions {
    final double volumeWidth, stickWidth;
    
    CandleDimensions(double volumeWidth, double stickWidth) {
        this.volumeWidth = volumeWidth;
        this.stickWidth = stickWidth;
    }
}