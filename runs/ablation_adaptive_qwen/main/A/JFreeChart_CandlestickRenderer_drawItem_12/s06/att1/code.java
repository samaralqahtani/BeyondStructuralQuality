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

    CandleValues values = extractCandleValues(highLowData, series, item);
    CandleCoordinates coordinates = calculateCoordinates(values, domainAxis, rangeAxis, dataArea, plot);

    CandleDimensions dimensions = calculateCandleDimensions(horiz, dataArea, highLowData, series, item);

    Paint paint = getItemPaint(series, item);
    Stroke stroke = getItemStroke(series, item);
    Paint outlinePaint = getOutlinePaint(series, item);

    g2.setStroke(stroke);

    if (this.drawVolume) {
        drawVolume(g2, highLowData, series, item, horiz, dataArea, dimensions.volumeWidth);
    }

    drawCandleBodyAndShadows(g2, coordinates, dimensions, values, horiz, paint, outlinePaint);

    if (entities != null) {
        addEntity(entities, createHotspot(coordinates, dimensions, horiz), dataset, series, item, 0.0, 0.0);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    if (info != null) {
        return info.getOwner().getEntityCollection();
    }
    return null;
}

private static class CandleValues {
    final double x, yHigh, yLow, yOpen, yClose;

    CandleValues(double x, double yHigh, double yLow, double yOpen, double yClose) {
        this.x = x;
        this.yHigh = yHigh;
        this.yLow = yLow;
        this.yOpen = yOpen;
        this.yClose = yClose;
    }
}

private static class CandleCoordinates {
    final double xx, yyHigh, yyLow, yyOpen, yyClose;

    CandleCoordinates(double xx, double yyHigh, double yyLow, double yyOpen, double yyClose) {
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

private CandleValues extractCandleValues(OHLCDataset highLowData, int series, int item) {
    return new CandleValues(
        highLowData.getXValue(series, item),
        highLowData.getHighValue(series, item),
        highLowData.getLowValue(series, item),
        highLowData.getOpenValue(series, item),
        highLowData.getCloseValue(series, item)
    );
}

private CandleCoordinates calculateCoordinates(CandleValues values, ValueAxis domainAxis, 
                                               ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    double xx = domainAxis.valueToJava2D(values.x, dataArea, plot.getDomainAxisEdge());
    double yyHigh = rangeAxis.valueToJava2D(values.yHigh, dataArea, plot.getRangeAxisEdge());
    double yyLow = rangeAxis.valueToJava2D(values.yLow, dataArea, plot.getRangeAxisEdge());
    double yyOpen = rangeAxis.valueToJava2D(values.yOpen, dataArea, plot.getRangeAxisEdge());
    double yyClose = rangeAxis.valueToJava2D(values.yClose, dataArea, plot.getRangeAxisEdge());
    
    return new CandleCoordinates(xx, yyHigh, yyLow, yyOpen, yyClose);
}

private CandleDimensions calculateCandleDimensions(boolean horiz, Rectangle2D dataArea, 
                                                    OHLCDataset highLowData, int series, int item) {
    if (this.candleWidth > 0) {
        return new CandleDimensions(this.candleWidth, this.candleWidth);
    }

    double xxWidth = calculateAutoWidth(horiz, dataArea, highLowData, series, item);
    xxWidth -= 2 * this.autoWidthGap;
    xxWidth *= this.autoWidthFactor;
    xxWidth = Math.min(xxWidth, this.maxCandleWidth);
    
    double volumeWidth = Math.max(Math.min(1, this.maxCandleWidth), xxWidth);
    double stickWidth = Math.max(Math.min(3, this.maxCandleWidth), xxWidth);
    
    return new CandleDimensions(volumeWidth, stickWidth);
}

private double calculateAutoWidth(boolean horiz, Rectangle2D dataArea, 
                                  OHLCDataset highLowData, int series, int item) {
    int itemCount = highLowData.getItemCount(series);
    
    switch (this.autoWidthMethod) {
        case WIDTHMETHOD_AVERAGE:
            return horiz ? dataArea.getHeight() / itemCount : dataArea.getWidth() / itemCount;

        case WIDTHMETHOD_SMALLEST:
            return calculateSmallestWidth(dataArea, highLowData, series, horiz);

        case WIDTHMETHOD_INTERVALDATA:
            return calculateIntervalWidth(dataArea, (IntervalXYDataset) highLowData, series, item);

        default:
            return 0;
    }
}

private double calculateSmallestWidth(Rectangle2D dataArea, OHLCDataset highLowData, 
                                     int series, boolean horiz) {
    int itemCount = highLowData.getItemCount(series);
    double lastPos = -1;
    double xxWidth = dataArea.getWidth();
    
    for (int i = 0; i < itemCount; i++) {
        double pos = getValueToJava2D(highLowData.getXValue(series, i), dataArea);
        if (lastPos != -1) {
            xxWidth = Math.min(xxWidth, Math.abs(pos - lastPos));
        }
        lastPos = pos;
    }
    return xxWidth;
}

private double calculateIntervalWidth(Rectangle2D dataArea, IntervalXYDataset intervalXYData, 
                                      int series, int item) {
    double startPos = getValueToJava2D(intervalXYData.getStartXValue(series, item), dataArea);
    double endPos = getValueToJava2D(intervalXYData.getEndXValue(series, item), dataArea);
    return Math.abs(endPos - startPos);
}

private double getValueToJava2D(double value, Rectangle2D dataArea) {
    // Simplified - would need actual axis reference in real implementation
    return value;
}

private Paint getOutlinePaint(int series, int item) {
    if (this.useOutlinePaint) {
        return getItemOutlinePaint(series, item);
    }
    return null;
}

private void drawVolume(Graphics2D g2, OHLCDataset highLowData, int series, int item, 
                       boolean horiz, Rectangle2D dataArea, double volumeWidth) {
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

    double xx = getValueToJava2D(highLowData.getXValue(series, item), dataArea);
    
    if (horiz) {
        g2.fill(new Rectangle2D.Double(min, xx - volumeWidth / 2, zzVolume, volumeWidth));
    } else {
        g2.fill(new Rectangle2D.Double(xx - volumeWidth / 2, max - zzVolume, volumeWidth, zzVolume));
    }

    g2.setPaint(originalPaint);
    g2.setComposite(originalComposite);
}

private void drawCandleBodyAndShadows(Graphics2D g2, CandleCoordinates coords, CandleDimensions dims,
                                      CandleValues values, boolean horiz, Paint paint, Paint outlinePaint) {
    double yyMaxOpenClose = Math.max(coords.yyOpen, coords.yyClose);
    double yyMinOpenClose = Math.min(coords.yyOpen, coords.yyClose);
    double maxOpenClose = Math.max(values.yOpen, values.yClose);
    double minOpenClose = Math.min(values.yOpen, values.yClose);

    // Draw upper shadow
    if (values.yHigh > maxOpenClose) {
        drawLine(g2, horiz, coords.yyHigh, coords.xx, yyMaxOpenClose, coords.xx);
    }

    // Draw lower shadow
    if (values.yLow < minOpenClose) {
        drawLine(g2, horiz, coords.yyLow, coords.xx, yyMinOpenClose, coords.xx);
    }

    // Draw body
    Rectangle2D body = createCandleBody(coords, dims, horiz);
    Paint bodyPaint = (values.yClose > values.yOpen) ? 
        (this.upPaint != null ? this.upPaint : paint) : 
        (this.downPaint != null ? this.downPaint : paint);

    g2.setPaint(bodyPaint);
    g2.fill(body);

    if (this.useOutlinePaint && outlinePaint != null) {
        g2.setPaint(outlinePaint);
    } else {
        g2.setPaint(paint);
    }
    g2.draw(body);
}

private void drawLine(Graphics2D g2, boolean horiz, double x1, double y1, double x2, double y2) {
    if (horiz) {
        g2.draw(new Line2D.Double(x1, y1, x2, y2));
    } else {
        g2.draw(new Line2D.Double(y1, x1, y2, x2));
    }
}

private Rectangle2D createCandleBody(CandleCoordinates coords, CandleDimensions dims, boolean horiz) {
    double yyMinOpenClose = Math.min(coords.yyOpen, coords.yyClose);
    double yyMaxOpenClose = Math.max(coords.yyOpen, coords.yyClose);
    
    if (horiz) {
        return new Rectangle2D.Double(yyMinOpenClose, coords.xx - dims.stickWidth / 2,
                                     yyMaxOpenClose - yyMinOpenClose, dims.stickWidth);
    } else {
        return new Rectangle2D.Double(coords.xx - dims.stickWidth / 2, yyMinOpenClose,
                                     dims.stickWidth, yyMaxOpenClose - yyMinOpenClose);
    }
}

private Rectangle2D createHotspot(CandleCoordinates coords, CandleDimensions dims, boolean horiz) {
    double length = Math.abs(coords.yyHigh - coords.yyLow);
    double base = Math.min(coords.yyHigh, coords.yyLow);
    
    if (horiz) {
        return new Rectangle2D.Double(base, coords.xx - dims.stickWidth / 2, length, dims.stickWidth);
    } else {
        return new Rectangle2D.Double(coords.xx - dims.stickWidth / 2, base, dims.stickWidth, length);
    }
}