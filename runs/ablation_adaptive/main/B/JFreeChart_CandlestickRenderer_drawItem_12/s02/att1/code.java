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

    EntityCollection entities = getEntities(info);

    OHLCDataset highLowData = (OHLCDataset) dataset;

    double x = highLowData.getXValue(series, item);
    double yHigh = highLowData.getHighValue(series, item);
    double yLow = highLowData.getLowValue(series, item);
    double yOpen = highLowData.getOpenValue(series, item);
    double yClose = highLowData.getCloseValue(series, item);

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    double xx = domainAxis.valueToJava2D(x, dataArea, domainEdge);

    RectangleEdge edge = plot.getRangeAxisEdge();
    double yyHigh = rangeAxis.valueToJava2D(yHigh, dataArea, edge);
    double yyLow = rangeAxis.valueToJava2D(yLow, dataArea, edge);
    double yyOpen = rangeAxis.valueToJava2D(yOpen, dataArea, edge);
    double yyClose = rangeAxis.valueToJava2D(yClose, dataArea, edge);

    double[] widths = calculateCandleWidths(highLowData, series, item, orientation, dataArea, domainEdge);

    Paint p = getItemPaint(series, item);
    Paint outlinePaint = getOutlinePaint(series, item);
    Stroke s = getItemStroke(series, item);

    g2.setStroke(s);

    drawVolume(g2, highLowData, series, item, xx, orientation, dataArea, widths[0]);

    if (this.useOutlinePaint) {
        g2.setPaint(outlinePaint);
    } else {
        g2.setPaint(p);
    }

    double yyMaxOpenClose = Math.max(yyOpen, yyClose);
    double yyMinOpenClose = Math.min(yyOpen, yyClose);
    double maxOpenClose = Math.max(yOpen, yClose);
    double minOpenClose = Math.min(yOpen, yClose);

    drawUpperShadow(g2, yHigh, maxOpenClose, yyHigh, yyMaxOpenClose, xx, orientation);
    drawLowerShadow(g2, yLow, minOpenClose, yyLow, yyMinOpenClose, xx, orientation);

    Rectangle2D body = drawBody(g2, p, yClose, yOpen, yyMinOpenClose, yyMaxOpenClose, xx, widths[1], orientation);
    drawOutline(g2, outlinePaint, p, body);

    addEntity(entities, body, dataset, series, item);
}

private EntityCollection getEntities(PlotRenderingInfo info) {
    return info != null ? info.getOwner().getEntityCollection() : null;
}

private double[] calculateCandleWidths(OHLCDataset highLowData, int series, int item, PlotOrientation orientation, Rectangle2D dataArea, RectangleEdge domainEdge) {
    double volumeWidth;
    double stickWidth;
    if (this.candleWidth > 0) {
        volumeWidth = this.candleWidth;
        stickWidth = this.candleWidth;
    } else {
        double xxWidth = calculateXXWidth(highLowData, series, item, orientation, dataArea, domainEdge);
        volumeWidth = Math.max(Math.min(1, this.maxCandleWidth), xxWidth);
        stickWidth = Math.max(Math.min(3, this.maxCandleWidth), xxWidth);
    }
    return new double[]{volumeWidth, stickWidth};
}

private double calculateXXWidth(OHLCDataset highLowData, int series, int item, PlotOrientation orientation, Rectangle2D dataArea, RectangleEdge domainEdge) {
    double xxWidth = 0;
    switch (this.autoWidthMethod) {
        case WIDTHMETHOD_AVERAGE:
            xxWidth = calculateAverageWidth(highLowData, series, orientation, dataArea);
            break;
        case WIDTHMETHOD_SMALLEST:
            xxWidth = calculateSmallestWidth(highLowData, series, dataArea, domainEdge);
            break;
        case WIDTHMETHOD_INTERVALDATA:
            xxWidth = calculateIntervalDataWidth(highLowData, series, item, dataArea, domainEdge);
            break;
    }
    xxWidth -= 2 * this.autoWidthGap;
    xxWidth *= this.autoWidthFactor;
    return Math.min(xxWidth, this.maxCandleWidth);
}

private double calculateAverageWidth(OHLCDataset highLowData, int series, PlotOrientation orientation, Rectangle2D dataArea) {
    int itemCount = highLowData.getItemCount(series);
    return orientation == PlotOrientation.HORIZONTAL ? dataArea.getHeight() / itemCount : dataArea.getWidth() / itemCount;
}

private double calculateSmallestWidth(OHLCDataset highLowData, int series, Rectangle2D dataArea, RectangleEdge domainEdge) {
    int itemCount = highLowData.getItemCount(series);
    double lastPos = -1;
    double xxWidth = dataArea.getWidth();
    for (int i = 0; i < itemCount; i++) {
        double pos = domainAxis.valueToJava2D(highLowData.getXValue(series, i), dataArea, domainEdge);
        if (lastPos != -1) {
            xxWidth = Math.min(xxWidth, Math.abs(pos - lastPos));
        }
        lastPos = pos;
    }
    return xxWidth;
}

private double calculateIntervalDataWidth(OHLCDataset highLowData, int series, int item, Rectangle2D dataArea, RectangleEdge domainEdge) {
    IntervalXYDataset intervalXYData = (IntervalXYDataset) dataset;
    double startPos = domainAxis.valueToJava2D(intervalXYData.getStartXValue(series, item), dataArea, plot.getDomainAxisEdge());
    double endPos = domainAxis.valueToJava2D(intervalXYData.getEndXValue(series, item), dataArea, plot.getDomainAxisEdge());
    return Math.abs(endPos - startPos);
}

private Paint getOutlinePaint(int series, int item) {
    return this.useOutlinePaint ? getItemOutlinePaint(series, item) : null;
}

private void drawVolume(Graphics2D g2, OHLCDataset highLowData, int series, int item, double xx, PlotOrientation orientation, Rectangle2D dataArea, double volumeWidth) {
    if (this.drawVolume) {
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
            g2.fill(new Rectangle2D.Double(min, xx - volumeWidth / 2, zzVolume, volumeWidth));
        } else {
            g2.fill(new Rectangle2D.Double(xx - volumeWidth / 2, max - zzVolume, volumeWidth, zzVolume));
        }

        g2.setComposite(originalComposite);
    }
}

private void drawUpperShadow(Graphics2D g2, double yHigh, double maxOpenClose, double yyHigh, double yyMaxOpenClose, double xx, PlotOrientation orientation) {
    if (yHigh > maxOpenClose) {
        if (orientation == PlotOrientation.HORIZONTAL) {
            g2.draw(new Line2D.Double(yyHigh, xx, yyMaxOpenClose, xx));
        } else {
            g2.draw(new Line2D.Double(xx, yyHigh, xx, yyMaxOpenClose));
        }
    }
}

private void drawLowerShadow(Graphics2D g2, double yLow, double minOpenClose, double yyLow, double yyMinOpenClose, double xx, PlotOrientation orientation) {
    if (yLow < minOpenClose) {
        if (orientation == PlotOrientation.HORIZONTAL) {
            g2.draw(new Line2D.Double(yyLow, xx, yyMinOpenClose, xx));
        } else {
            g2.draw(new Line2D.Double(xx, yyLow, xx, yyMinOpenClose));
        }
    }
}

private Rectangle2D drawBody(Graphics2D g2, Paint p, double yClose, double yOpen, double yyMinOpenClose, double yyMaxOpenClose, double xx, double stickWidth, PlotOrientation orientation) {
    Rectangle2D body;
    if (orientation == PlotOrientation.HORIZONTAL) {
        body = new Rectangle2D.Double(yyMinOpenClose, xx - stickWidth / 2, yyMaxOpenClose - yyMinOpenClose, stickWidth);
    } else {
        body = new Rectangle2D.Double(xx - stickWidth / 2, yyMinOpenClose, stickWidth, yyMaxOpenClose - yyMinOpenClose);
    }
    if (yClose > yOpen) {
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
    return body;
}

private void drawOutline(Graphics2D g2, Paint outlinePaint, Paint p, Rectangle2D body) {
    if (this.useOutlinePaint) {
        g2.setPaint(outlinePaint);
    } else {
        g2.setPaint(p);
    }
    g2.draw(body);
}

private void addEntity(EntityCollection entities, Rectangle2D body, XYDataset dataset, int series, int item) {
    if (entities != null) {
        addEntity(entities, body, dataset, series, item, 0.0, 0.0);
    }
}