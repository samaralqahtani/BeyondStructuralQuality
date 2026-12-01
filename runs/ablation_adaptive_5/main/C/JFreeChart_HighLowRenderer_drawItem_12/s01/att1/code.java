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

    Shape entityArea = null;
    if (dataset instanceof OHLCDataset) {
        entityArea = drawHighLowItem(
                g2, dataArea, orientation, domainAxis, rangeAxis,
                rangeAxisEdge, (OHLCDataset) dataset, series, item, xx,
                itemPaint);
    }
    else if (!drawConnectingLine(
            g2, dataArea, plot, domainAxis, rangeAxis, rangeAxisEdge,
            orientation, dataset, series, item, xx)) {
        return;
    }

    EntityCollection entities = getEntityCollection(info);
    if (entities != null) {
        addEntity(entities, entityArea, dataset, series, item, 0.0, 0.0);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    if (info == null) {
        return null;
    }
    return info.getOwner().getEntityCollection();
}

private Shape drawHighLowItem(Graphics2D g2,
                              Rectangle2D dataArea,
                              PlotOrientation orientation,
                              ValueAxis domainAxis,
                              ValueAxis rangeAxis,
                              RectangleEdge rangeAxisEdge,
                              OHLCDataset dataset,
                              int series,
                              int item,
                              double xx,
                              Paint itemPaint) {

    Shape entityArea = drawHighLowLine(
            g2, dataArea, orientation, rangeAxis, rangeAxisEdge,
            dataset, series, item, xx);

    double delta = getTickLength();
    if (domainAxis.isInverted()) {
        delta = -delta;
    }

    if (getDrawOpenTicks()) {
        drawTick(g2, dataArea, orientation, rangeAxis, rangeAxisEdge,
                dataset.getOpenValue(series, item), xx, delta, true,
                this.openTickPaint, itemPaint);
    }

    if (getDrawCloseTicks()) {
        drawTick(g2, dataArea, orientation, rangeAxis, rangeAxisEdge,
                dataset.getCloseValue(series, item), xx, delta, false,
                this.closeTickPaint, itemPaint);
    }

    return entityArea;
}

private Shape drawHighLowLine(Graphics2D g2,
                              Rectangle2D dataArea,
                              PlotOrientation orientation,
                              ValueAxis rangeAxis,
                              RectangleEdge rangeAxisEdge,
                              OHLCDataset dataset,
                              int series,
                              int item,
                              double xx) {

    double high = dataset.getHighValue(series, item);
    double low = dataset.getLowValue(series, item);
    if (Double.isNaN(high) || Double.isNaN(low)) {
        return null;
    }

    double highJava2D = rangeAxis.valueToJava2D(
            high, dataArea, rangeAxisEdge);
    double lowJava2D = rangeAxis.valueToJava2D(
            low, dataArea, rangeAxisEdge);

    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(
                lowJava2D, xx, highJava2D, xx));
        return new Rectangle2D.Double(
                Math.min(lowJava2D, highJava2D), xx - 1.0,
                Math.abs(highJava2D - lowJava2D), 2.0);
    }

    if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(
                xx, lowJava2D, xx, highJava2D));
        return new Rectangle2D.Double(
                xx - 1.0, Math.min(lowJava2D, highJava2D),
                2.0, Math.abs(highJava2D - lowJava2D));
    }

    return null;
}

private void drawTick(Graphics2D g2,
                      Rectangle2D dataArea,
                      PlotOrientation orientation,
                      ValueAxis rangeAxis,
                      RectangleEdge rangeAxisEdge,
                      double value,
                      double xx,
                      double delta,
                      boolean open,
                      Paint tickPaint,
                      Paint itemPaint) {

    if (Double.isNaN(value)) {
        return;
    }

    double yy = rangeAxis.valueToJava2D(
            value, dataArea, rangeAxisEdge);
    g2.setPaint(tickPaint != null ? tickPaint : itemPaint);

    if (orientation == PlotOrientation.HORIZONTAL) {
        double start = open ? xx + delta : xx;
        double end = open ? xx : xx - delta;
        g2.draw(new Line2D.Double(yy, start, yy, end));
    }
    else if (orientation == PlotOrientation.VERTICAL) {
        double start = open ? xx - delta : xx;
        double end = open ? xx : xx + delta;
        g2.draw(new Line2D.Double(start, yy, end, yy));
    }
}

private boolean drawConnectingLine(Graphics2D g2,
                                   Rectangle2D dataArea,
                                   XYPlot plot,
                                   ValueAxis domainAxis,
                                   ValueAxis rangeAxis,
                                   RectangleEdge rangeAxisEdge,
                                   PlotOrientation orientation,
                                   XYDataset dataset,
                                   int series,
                                   int item,
                                   double xx) {

    if (item == 0) {
        return true;
    }

    double previousX = dataset.getXValue(series, item - 1);
    double previousY = dataset.getYValue(series, item - 1);
    double y = dataset.getYValue(series, item);

    if (Double.isNaN(previousX)
            || Double.isNaN(previousY)
            || Double.isNaN(y)) {
        return false;
    }

    double previousXX = domainAxis.valueToJava2D(
            previousX, dataArea, plot.getDomainAxisEdge());
    double previousYY = rangeAxis.valueToJava2D(
            previousY, dataArea, rangeAxisEdge);
    double yy = rangeAxis.valueToJava2D(
            y, dataArea, rangeAxisEdge);

    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(previousYY, previousXX, yy, xx));
    }
    else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(previousXX, previousYY, xx, yy));
    }

    return true;
}