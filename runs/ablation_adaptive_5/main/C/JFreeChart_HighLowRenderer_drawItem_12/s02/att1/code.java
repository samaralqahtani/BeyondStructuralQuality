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
        return;
    }

    double xx = domainAxis.valueToJava2D(
            x, dataArea, plot.getDomainAxisEdge());
    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    Paint itemPaint = getItemPaint(series, item);

    g2.setPaint(itemPaint);
    g2.setStroke(getItemStroke(series, item));

    Shape entityArea;
    if (dataset instanceof OHLCDataset) {
        entityArea = drawHighLowItem(
                g2, dataArea, domainAxis, rangeAxis,
                (OHLCDataset) dataset, series, item, xx,
                orientation, rangeAxisEdge, itemPaint);
    }
    else {
        entityArea = null;
        if (!drawLineItem(g2, dataArea, plot, domainAxis, rangeAxis,
                dataset, series, item, xx, orientation, rangeAxisEdge)) {
            return;
        }
    }

    EntityCollection entities = getEntityCollection(info);
    if (entities != null) {
        addEntity(entities, entityArea, dataset, series, item, 0.0, 0.0);
    }
}

private Shape drawHighLowItem(Graphics2D g2,
                              Rectangle2D dataArea,
                              ValueAxis domainAxis,
                              ValueAxis rangeAxis,
                              OHLCDataset dataset,
                              int series,
                              int item,
                              double xx,
                              PlotOrientation orientation,
                              RectangleEdge rangeAxisEdge,
                              Paint itemPaint) {

    Shape entityArea = drawHighLowLine(
            g2, dataArea, rangeAxis, dataset, series, item,
            xx, orientation, rangeAxisEdge);

    double delta = getTickLength();
    if (domainAxis.isInverted()) {
        delta = -delta;
    }

    if (getDrawOpenTicks()) {
        drawOpenTick(g2, dataArea, rangeAxis, dataset, series, item,
                xx, delta, orientation, rangeAxisEdge, itemPaint);
    }
    if (getDrawCloseTicks()) {
        drawCloseTick(g2, dataArea, rangeAxis, dataset, series, item,
                xx, delta, orientation, rangeAxisEdge, itemPaint);
    }

    return entityArea;
}

private Shape drawHighLowLine(Graphics2D g2,
                              Rectangle2D dataArea,
                              ValueAxis rangeAxis,
                              OHLCDataset dataset,
                              int series,
                              int item,
                              double xx,
                              PlotOrientation orientation,
                              RectangleEdge rangeAxisEdge) {

    double high = dataset.getHighValue(series, item);
    double low = dataset.getLowValue(series, item);
    if (Double.isNaN(high) || Double.isNaN(low)) {
        return null;
    }

    double yyHigh = rangeAxis.valueToJava2D(
            high, dataArea, rangeAxisEdge);
    double yyLow = rangeAxis.valueToJava2D(
            low, dataArea, rangeAxisEdge);

    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(yyLow, xx, yyHigh, xx));
        return new Rectangle2D.Double(
                Math.min(yyLow, yyHigh), xx - 1.0,
                Math.abs(yyHigh - yyLow), 2.0);
    }

    if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(xx, yyLow, xx, yyHigh));
        return new Rectangle2D.Double(
                xx - 1.0, Math.min(yyLow, yyHigh),
                2.0, Math.abs(yyHigh - yyLow));
    }

    return null;
}

private void drawOpenTick(Graphics2D g2,
                          Rectangle2D dataArea,
                          ValueAxis rangeAxis,
                          OHLCDataset dataset,
                          int series,
                          int item,
                          double xx,
                          double delta,
                          PlotOrientation orientation,
                          RectangleEdge rangeAxisEdge,
                          Paint itemPaint) {

    double open = dataset.getOpenValue(series, item);
    if (Double.isNaN(open)) {
        return;
    }

    double yyOpen = rangeAxis.valueToJava2D(
            open, dataArea, rangeAxisEdge);
    g2.setPaint(getOpenTickPaint() != null
            ? getOpenTickPaint() : itemPaint);

    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(yyOpen, xx + delta, yyOpen, xx));
    }
    else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(xx - delta, yyOpen, xx, yyOpen));
    }
}

private void drawCloseTick(Graphics2D g2,
                           Rectangle2D dataArea,
                           ValueAxis rangeAxis,
                           OHLCDataset dataset,
                           int series,
                           int item,
                           double xx,
                           double delta,
                           PlotOrientation orientation,
                           RectangleEdge rangeAxisEdge,
                           Paint itemPaint) {

    double close = dataset.getCloseValue(series, item);
    if (Double.isNaN(close)) {
        return;
    }

    double yyClose = rangeAxis.valueToJava2D(
            close, dataArea, rangeAxisEdge);
    g2.setPaint(getCloseTickPaint() != null
            ? getCloseTickPaint() : itemPaint);

    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(yyClose, xx, yyClose, xx - delta));
    }
    else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(xx, yyClose, xx + delta, yyClose));
    }
}

private boolean drawLineItem(Graphics2D g2,
                             Rectangle2D dataArea,
                             XYPlot plot,
                             ValueAxis domainAxis,
                             ValueAxis rangeAxis,
                             XYDataset dataset,
                             int series,
                             int item,
                             double xx,
                             PlotOrientation orientation,
                             RectangleEdge rangeAxisEdge) {

    if (item == 0) {
        return true;
    }

    double x0 = dataset.getXValue(series, item - 1);
    double y0 = dataset.getYValue(series, item - 1);
    double y = dataset.getYValue(series, item);
    if (Double.isNaN(x0) || Double.isNaN(y0) || Double.isNaN(y)) {
        return false;
    }

    double xx0 = domainAxis.valueToJava2D(
            x0, dataArea, plot.getDomainAxisEdge());
    double yy0 = rangeAxis.valueToJava2D(
            y0, dataArea, rangeAxisEdge);
    double yy = rangeAxis.valueToJava2D(
            y, dataArea, rangeAxisEdge);

    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(yy0, xx0, yy, xx));
    }
    else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(xx0, yy0, xx, yy));
    }

    return true;
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    if (info == null) {
        return null;
    }
    return info.getOwner().getEntityCollection();
}