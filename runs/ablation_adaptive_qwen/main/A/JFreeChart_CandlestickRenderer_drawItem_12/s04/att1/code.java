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

    EntityCollection entities = getInfoEntities(info);
    OHLCDataset highLowData = (OHLCDataset) dataset;

    CandleValues values = extractCandleValues(highLowData, series, item);
    Coordinates coordinates = calculateCoordinates(values, domainAxis, rangeAxis, dataArea, plot);

    double stickWidth = calculateStickWidth(horiz, dataArea, highLowData, series, item, dataset, plot);
    
    renderVolume(g2, horiz, dataArea, highLowData, series, item, stickWidth, coordinates);
    renderCandleBody(g2, horiz, dataArea, coordinates, stickWidth, values, entities, dataset, series, item);
}

private EntityCollection getInfoEntities(PlotRenderingInfo info) {
    return info != null ? info.getOwner().getEntityCollection() : null;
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

private static class Coordinates {
    final double xx, yyHigh, yyLow, yyOpen, yyClose;
    
    Coordinates(double xx, double yyHigh, double yyLow, double yyOpen, double yyClose) {
        this.xx = xx;
        this.yyHigh = yyHigh;
        this.yyLow = yyLow;
        this.yyOpen = yyOpen;
        this.yyClose = yyClose;
    }
}

private CandleValues extractCandleValues(OHLCDataset highLowData, int series, int item) {
    double x = highLowData.getXValue(series, item);
    double yHigh = highLowData.getHighValue(series, item);
    double yLow = highLowData.getLowValue(series, item);
    double yOpen = highLowData.getOpenValue(series, item);
    double yClose = highLowData.getCloseValue(series, item);
    return new CandleValues(x, yHigh, yLow, yOpen, yClose);
}

private Coordinates calculateCoordinates(CandleValues values, ValueAxis domainAxis, 
                                       ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    double xx = domainAxis.valueToJava2D(values.x, dataArea, domainEdge);

    RectangleEdge edge = plot.getRangeAxisEdge();
    double yyHigh = rangeAxis.valueToJava2D(values.yHigh, dataArea, edge);
    double yyLow = rangeAxis.valueToJava2D(values.yLow, dataArea, edge);
    double yyOpen = rangeAxis.valueToJava2D(values.yOpen, dataArea, edge);
    double yyClose = rangeAxis.valueToJava2D(values.yClose, dataArea, edge);
    
    return new Coordinates(xx, yyHigh, yyLow, yyOpen, yyClose);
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
            double startPos = plot.getDomainAxis().valueToJava2D(
                    intervalXYData.getStartXValue(series, item), dataArea, plot.getDomainAxisEdge());
            double endPos = plot.getDomainAxis().valueToJava2D(
                    intervalXYData.getEndXValue(series, item), dataArea, plot.getDomainAxisEdge());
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

private void renderVolume(Graphics2D g2, boolean horiz, Rectangle2D dataArea, 
                          OHLCDataset highLowData, int series, int item, 
                          double stickWidth, Coordinates coordinates) {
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
        g2.fill(new Rectangle2D.Double(min, coordinates.xx - stickWidth / 2, zzVolume, stickWidth));
    } else {
        g2.fill(new Rectangle2D.Double(coordinates.xx - stickWidth / 2, max - zzVolume, stickWidth, zzVolume));
    }

    g2.setComposite(originalComposite);
    g2.setPaint(originalPaint);
}

private void renderCandleBody(Graphics2D g2, boolean horiz, Rectangle2D dataArea, 
                              Coordinates coordinates, double stickWidth, CandleValues values,
                              EntityCollection entities, XYDataset dataset, int series, int item) {
    Paint p = getItemPaint(series, item);
    Stroke s = getItemStroke(series, item);
    g2.setStroke(s);

    Paint outlinePaint = this.useOutlinePaint ? getItemOutlinePaint(series, item) : null;
    setPaintForOutline(g2, p, outlinePaint);

    drawShadows(g2, horiz, coordinates, values);
    
    Rectangle2D body = createCandleBody(horiz, coordinates, stickWidth, values);
    Rectangle2D hotspot = createHotspot(horiz, coordinates, stickWidth, values);
    
    fillCandleBody(g2, body, values, p);
    drawCandleOutline(g2, body, p, outlinePaint);
    
    if (entities != null) {
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}

private void setPaintForOutline(Graphics2D g2, Paint p, Paint outlinePaint) {
    g2.setPaint(this.useOutlinePaint && outlinePaint != null ? outlinePaint : p);
}

private void drawShadows(Graphics2D g2, boolean horiz, Coordinates coordinates, CandleValues values) {
    double yyMaxOpenClose = Math.max(coordinates.yyOpen, coordinates.yyClose);
    double yyMinOpenClose = Math.min(coordinates.yyOpen, coordinates.yyClose);
    double maxOpenClose = Math.max(values.yOpen, values.yClose);
    double minOpenClose = Math.min(values.yOpen, values.yClose);

    // Draw upper shadow
    if (values.yHigh > maxOpenClose) {
        if (horiz) {
            g2.draw(new Line2D.Double(coordinates.yyHigh, coordinates.xx, yyMaxOpenClose, coordinates.xx));
        } else {
            g2.draw(new Line2D.Double(coordinates.xx, coordinates.yyHigh, coordinates.xx, yyMaxOpenClose));
        }
    }

    // Draw lower shadow
    if (values.yLow < minOpenClose) {
        if (horiz) {
            g2.draw(new Line2D.Double(coordinates.yyLow, coordinates.xx, yyMinOpenClose, coordinates.xx));
        } else {
            g2.draw(new Line2D.Double(coordinates.xx, coordinates.yyLow, coordinates.xx, yyMinOpenClose));
        }
    }
}

private Rectangle2D createCandleBody(boolean horiz, Coordinates coordinates, double stickWidth, CandleValues values) {
    double yyMinOpenClose = Math.min(coordinates.yyOpen, coordinates.yyClose);
    double yyMaxOpenClose = Math.max(coordinates.yyOpen, coordinates.yyClose);
    
    if (horiz) {
        return new Rectangle2D.Double(yyMinOpenClose, coordinates.xx - stickWidth / 2,
                yyMaxOpenClose - yyMinOpenClose, stickWidth);
    } else {
        return new Rectangle2D.Double(coordinates.xx - stickWidth / 2, yyMinOpenClose,
                stickWidth, yyMaxOpenClose - yyMinOpenClose);
    }
}

private Rectangle2D createHotspot(boolean horiz, Coordinates coordinates, double stickWidth, CandleValues values) {
    double length = Math.abs(coordinates.yyHigh - coordinates.yyLow);
    double base = Math.min(coordinates.yyHigh, coordinates.yyLow);
    
    if (horiz) {
        return new Rectangle2D.Double(base, coordinates.xx - stickWidth / 2, length, stickWidth);
    } else {
        return new Rectangle2D.Double(coordinates.xx - stickWidth / 2, base, stickWidth, length);
    }
}

private void fillCandleBody(Graphics2D g2, Rectangle2D body, CandleValues values, Paint p) {
    if (values.yClose > values.yOpen) {
        g2.setPaint(this.upPaint != null ? this.upPaint : p);
    } else {
        g2.setPaint(this.downPaint != null ? this.downPaint : p);
    }
    g2.fill(body);
}

private void drawCandleOutline(Graphics2D g2, Rectangle2D body, Paint p, Paint outlinePaint) {
    g2.setPaint(this.useOutlinePaint && outlinePaint != null ? outlinePaint : p);
    g2.draw(body);
}