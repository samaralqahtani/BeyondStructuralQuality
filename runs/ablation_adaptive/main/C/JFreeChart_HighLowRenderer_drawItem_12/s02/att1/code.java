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

    if (!isXValueInDomainAxisRange(dataset, series, item, domainAxis)) {
        return;
    }

    double xx = calculateXValueInJava2D(dataset, series, item, domainAxis, dataArea, plot);

    EntityCollection entities = getEntityCollection(info);

    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge location = plot.getRangeAxisEdge();

    setGraphics2DProperties(g2, series, item);

    if (dataset instanceof OHLCDataset) {
        OHLCDataset hld = (OHLCDataset) dataset;
        drawOHLCItem(g2, dataArea, plot, domainAxis, rangeAxis, hld, series, item, entities, orientation, location, xx);
    } else {
        drawNonOHLCItem(g2, dataArea, plot, domainAxis, rangeAxis, dataset, series, item, orientation, location, xx);
    }

    if (entities != null) {
        addEntity(entities, null, dataset, series, item, 0.0, 0.0);
    }
}

private boolean isXValueInDomainAxisRange(XYDataset dataset, int series, int item, ValueAxis domainAxis) {
    double x = dataset.getXValue(series, item);
    return domainAxis.getRange().contains(x);
}

private double calculateXValueInJava2D(XYDataset dataset, int series, int item, ValueAxis domainAxis, Rectangle2D dataArea, XYPlot plot) {
    double x = dataset.getXValue(series, item);
    return domainAxis.valueToJava2D(x, dataArea, plot.getDomainAxisEdge());
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    if (info != null) {
        return info.getOwner().getEntityCollection();
    }
    return null;
}

private void setGraphics2DProperties(Graphics2D g2, int series, int item) {
    Paint itemPaint = getItemPaint(series, item);
    Stroke itemStroke = getItemStroke(series, item);
    g2.setPaint(itemPaint);
    g2.setStroke(itemStroke);
}

private void drawOHLCItem(Graphics2D g2, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, OHLCDataset hld, int series, int item, EntityCollection entities, PlotOrientation orientation, RectangleEdge location, double xx) {
    drawHighLowLine(g2, dataArea, plot, domainAxis, rangeAxis, hld, series, item, entities, orientation, location, xx);
    drawOpenTick(g2, dataArea, plot, domainAxis, rangeAxis, hld, series, item, entities, orientation, location, xx);
    drawCloseTick(g2, dataArea, plot, domainAxis, rangeAxis, hld, series, item, entities, orientation, location, xx);
}

private void drawNonOHLCItem(Graphics2D g2, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, int series, int item, PlotOrientation orientation, RectangleEdge location, double xx) {
    if (item > 0) {
        double x0 = dataset.getXValue(series, item - 1);
        double y0 = dataset.getYValue(series, item - 1);
        double y = dataset.getYValue(series, item);
        if (!Double.isNaN(x0) && !Double.isNaN(y0) && !Double.isNaN(y)) {
            double xx0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
            double yy0 = rangeAxis.valueToJava2D(y0, dataArea, location);
            double yy = rangeAxis.valueToJava2D(y, dataArea, location);
            drawLine(g2, orientation, xx0, yy0, xx, yy);
        }
    }
}

private void drawHighLowLine(Graphics2D g2, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, OHLCDataset hld, int series, int item, EntityCollection entities, PlotOrientation orientation, RectangleEdge location, double xx) {
    double yHigh = hld.getHighValue(series, item);
    double yLow = hld.getLowValue(series, item);
    if (!Double.isNaN(yHigh) && !Double.isNaN(yLow)) {
        double yyHigh = rangeAxis.valueToJava2D(yHigh, dataArea, location);
        double yyLow = rangeAxis.valueToJava2D(yLow, dataArea, location);
        drawLine(g2, orientation, xx, yyLow, xx, yyHigh);
    }
}

private void drawOpenTick(Graphics2D g2, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, OHLCDataset hld, int series, int item, EntityCollection entities, PlotOrientation orientation, RectangleEdge location, double xx) {
    if (getDrawOpenTicks()) {
        double yOpen = hld.getOpenValue(series, item);
        if (!Double.isNaN(yOpen)) {
            double yyOpen = rangeAxis.valueToJava2D(yOpen, dataArea, location);
            if (this.openTickPaint != null) {
                g2.setPaint(this.openTickPaint);
            }
            double delta = getTickLength();
            if (domainAxis.isInverted()) {
                delta = -delta;
            }
            drawLine(g2, orientation, xx, yyOpen, xx + delta, yyOpen);
        }
    }
}

private void drawCloseTick(Graphics2D g2, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, OHLCDataset hld, int series, int item, EntityCollection entities, PlotOrientation orientation, RectangleEdge location, double xx) {
    if (getDrawCloseTicks()) {
        double yClose = hld.getCloseValue(series, item);
        if (!Double.isNaN(yClose)) {
            double yyClose = rangeAxis.valueToJava2D(yClose, dataArea, location);
            if (this.closeTickPaint != null) {
                g2.setPaint(this.closeTickPaint);
            }
            double delta = getTickLength();
            if (domainAxis.isInverted()) {
                delta = -delta;
            }
            drawLine(g2, orientation, xx, yyClose, xx - delta, yyClose);
        }
    }
}

private void drawLine(Graphics2D g2, PlotOrientation orientation, double x1, double y1, double x2, double y2) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(y1, x1, y2, x2));
    } else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(x1, y1, x2, y2));
    }
}