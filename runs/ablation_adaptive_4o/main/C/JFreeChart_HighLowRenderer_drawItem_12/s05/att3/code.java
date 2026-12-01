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

    Shape entityArea = null;
    EntityCollection entities = (info != null) ? info.getOwner().getEntityCollection() : null;

    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge location = plot.getRangeAxisEdge();

    Paint itemPaint = getItemPaint(series, item);
    Stroke itemStroke = getItemStroke(series, item);
    g2.setPaint(itemPaint);
    g2.setStroke(itemStroke);

    if (dataset instanceof OHLCDataset) {
        drawHighLowItem(g2, (OHLCDataset) dataset, series, item, xx, dataArea, rangeAxis, location, orientation, itemPaint);
    } else {
        drawLineConnectingPreviousPoint(g2, dataset, series, item, xx, dataArea, domainAxis, rangeAxis, location, orientation);
    }

    if (entities != null) {
        addEntity(entities, entityArea, dataset, series, item, 0.0, 0.0);
    }
}

private void drawHighLowItem(Graphics2D g2, OHLCDataset dataset, int series, int item, double xx,
                             Rectangle2D dataArea, ValueAxis rangeAxis, RectangleEdge location,
                             PlotOrientation orientation, Paint itemPaint) {

    double yHigh = dataset.getHighValue(series, item);
    double yLow = dataset.getLowValue(series, item);

    if (!Double.isNaN(yHigh) && !Double.isNaN(yLow)) {
        double yyHigh = rangeAxis.valueToJava2D(yHigh, dataArea, location);
        double yyLow = rangeAxis.valueToJava2D(yLow, dataArea, location);
        drawHighLowLine(g2, xx, yyHigh, yyLow, orientation);
    }

    double delta = getTickLength() * (rangeAxis.isInverted() ? -1 : 1);

    if (getDrawOpenTicks()) {
        drawTick(g2, dataset.getOpenValue(series, item), xx, delta, dataArea, rangeAxis, location, orientation, this.openTickPaint, itemPaint, true);
    }

    if (getDrawCloseTicks()) {
        drawTick(g2, dataset.getCloseValue(series, item), xx, delta, dataArea, rangeAxis, location, orientation, this.closeTickPaint, itemPaint, false);
    }
}

private void drawHighLowLine(Graphics2D g2, double xx, double yyHigh, double yyLow, PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(yyLow, xx, yyHigh, xx));
    } else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(xx, yyLow, xx, yyHigh));
    }
}

private void drawTick(Graphics2D g2, double yValue, double xx, double delta,
                      Rectangle2D dataArea, ValueAxis rangeAxis, RectangleEdge location,
                      PlotOrientation orientation, Paint tickPaint, Paint itemPaint, boolean isOpenTick) {

    if (!Double.isNaN(yValue)) {
        double yy = rangeAxis.valueToJava2D(yValue, dataArea, location);
        g2.setPaint((tickPaint != null) ? tickPaint : itemPaint);
        if (orientation == PlotOrientation.HORIZONTAL) {
            g2.draw(new Line2D.Double(yy, xx + (isOpenTick ? delta : -delta), yy, xx));
        } else if (orientation == PlotOrientation.VERTICAL) {
            g2.draw(new Line2D.Double(xx + (isOpenTick ? -delta : delta), yy, xx, yy));
        }
    }
}

private void drawLineConnectingPreviousPoint(Graphics2D g2, XYDataset dataset, int series, int item, double xx,
                                             Rectangle2D dataArea, ValueAxis domainAxis, ValueAxis rangeAxis,
                                             RectangleEdge location, PlotOrientation orientation) {

    if (item > 0) {
        double x0 = dataset.getXValue(series, item - 1);
        double y0 = dataset.getYValue(series, item - 1);
        double y = dataset.getYValue(series, item);

        if (!Double.isNaN(x0) && !Double.isNaN(y0) && !Double.isNaN(y)) {
            double xx0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
            double yy0 = rangeAxis.valueToJava2D(y0, dataArea, location);
            double yy = rangeAxis.valueToJava2D(y, dataArea, location);

            if (orientation == PlotOrientation.HORIZONTAL) {
                g2.draw(new Line2D.Double(yy0, xx0, yy, xx));
            } else if (orientation == PlotOrientation.VERTICAL) {
                g2.draw(new Line2D.Double(xx0, yy0, xx, yy));
            }
        }
    }
}