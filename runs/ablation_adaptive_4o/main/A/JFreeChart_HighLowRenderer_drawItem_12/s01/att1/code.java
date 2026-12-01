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

    double x = dataset.getXValue(series, item);
    if (!domainAxis.getRange().contains(x)) {
        return; // x value is out of range
    }

    double xx = domainAxis.valueToJava2D(x, dataArea, plot.getDomainAxisEdge());
    EntityCollection entities = (info != null) ? info.getOwner().getEntityCollection() : null;
    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();

    setupGraphics(g2, series, item);

    if (dataset instanceof OHLCDataset) {
        drawOHLCItem(g2, (OHLCDataset) dataset, series, item, xx, dataArea, rangeAxis, rangeAxisEdge, orientation);
    } else {
        drawLineItem(g2, dataset, series, item, xx, dataArea, domainAxis, rangeAxis, rangeAxisEdge, orientation);
    }

    if (entities != null) {
        addEntity(entities, null, dataset, series, item, 0.0, 0.0);
    }
}

private void setupGraphics(Graphics2D g2, int series, int item) {
    Paint itemPaint = getItemPaint(series, item);
    Stroke itemStroke = getItemStroke(series, item);
    g2.setPaint(itemPaint);
    g2.setStroke(itemStroke);
}

private void drawOHLCItem(Graphics2D g2, OHLCDataset dataset, int series, int item, double xx,
                          Rectangle2D dataArea, ValueAxis rangeAxis, RectangleEdge rangeAxisEdge,
                          PlotOrientation orientation) {

    double yHigh = dataset.getHighValue(series, item);
    double yLow = dataset.getLowValue(series, item);

    if (!Double.isNaN(yHigh) && !Double.isNaN(yLow)) {
        double yyHigh = rangeAxis.valueToJava2D(yHigh, dataArea, rangeAxisEdge);
        double yyLow = rangeAxis.valueToJava2D(yLow, dataArea, rangeAxisEdge);
        drawVerticalOrHorizontalLine(g2, xx, yyHigh, yyLow, orientation);
    }

    double delta = getTickLength() * (domainAxis.isInverted() ? -1 : 1);

    if (getDrawOpenTicks()) {
        drawTick(g2, dataset.getOpenValue(series, item), xx, delta, dataArea, rangeAxis, rangeAxisEdge, orientation, this.openTickPaint);
    }

    if (getDrawCloseTicks()) {
        drawTick(g2, dataset.getCloseValue(series, item), xx, -delta, dataArea, rangeAxis, rangeAxisEdge, orientation, this.closeTickPaint);
    }
}

private void drawLineItem(Graphics2D g2, XYDataset dataset, int series, int item, double xx,
                          Rectangle2D dataArea, ValueAxis domainAxis, ValueAxis rangeAxis,
                          RectangleEdge rangeAxisEdge, PlotOrientation orientation) {

    if (item > 0) {
        double x0 = dataset.getXValue(series, item - 1);
        double y0 = dataset.getYValue(series, item - 1);
        double y = dataset.getYValue(series, item);

        if (!Double.isNaN(x0) && !Double.isNaN(y0) && !Double.isNaN(y)) {
            double xx0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
            double yy0 = rangeAxis.valueToJava2D(y0, dataArea, rangeAxisEdge);
            double yy = rangeAxis.valueToJava2D(y, dataArea, rangeAxisEdge);
            drawVerticalOrHorizontalLine(g2, xx0, yy0, xx, yy, orientation);
        }
    }
}

private void drawVerticalOrHorizontalLine(Graphics2D g2, double x1, double y1, double x2, double y2, PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(y1, x1, y2, x2));
    } else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(x1, y1, x2, y2));
    }
}

private void drawTick(Graphics2D g2, double value, double xx, double delta,
                      Rectangle2D dataArea, ValueAxis rangeAxis, RectangleEdge rangeAxisEdge,
                      PlotOrientation orientation, Paint tickPaint) {

    if (!Double.isNaN(value)) {
        double yy = rangeAxis.valueToJava2D(value, dataArea, rangeAxisEdge);
        g2.setPaint((tickPaint != null) ? tickPaint : g2.getPaint());
        if (orientation == PlotOrientation.HORIZONTAL) {
            g2.draw(new Line2D.Double(yy, xx + delta, yy, xx));
        } else if (orientation == PlotOrientation.VERTICAL) {
            g2.draw(new Line2D.Double(xx - delta, yy, xx, yy));
        }
    }
}