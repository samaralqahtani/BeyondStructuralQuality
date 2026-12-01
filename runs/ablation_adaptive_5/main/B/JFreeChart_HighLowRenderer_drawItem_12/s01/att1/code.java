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
        entityArea = drawHighLowItem(g2, dataArea, rangeAxis,
                (OHLCDataset) dataset, series, item, xx, orientation,
                rangeAxisEdge, domainAxis.isInverted(), itemPaint);
    }
    else {
        if (!drawLineItem(g2, dataArea, plot, domainAxis, rangeAxis,
                dataset, series, item, xx, orientation, rangeAxisEdge)) {
            return;
        }
        entityArea = null;
    }

    EntityCollection entities = getEntityCollection(info);
    if (entities != null) {
        addEntity(entities, entityArea, dataset, series, item, 0.0, 0.0);
    }
}

private Shape drawHighLowItem(Graphics2D g2,
                              Rectangle2D dataArea,
                              ValueAxis rangeAxis,
                              OHLCDataset dataset,
                              int series,
                              int item,
                              double xx,
                              PlotOrientation orientation,
                              RectangleEdge rangeAxisEdge,
                              boolean domainAxisInverted,
                              Paint itemPaint) {

    Shape entityArea = drawHighLowRange(g2, dataArea, rangeAxis, dataset,
            series, item, xx, orientation, rangeAxisEdge);

    double delta = getTickLength();
    if (domainAxisInverted) {
        delta = -delta;
    }

    if (getDrawOpenTicks()) {
        drawOpenTick(g2, dataArea, rangeAxis, dataset, series, item, xx,
                delta, orientation, rangeAxisEdge, itemPaint);
    }
    if (getDrawCloseTicks()) {
        drawCloseTick(g2, dataArea, rangeAxis, dataset, series, item, xx,
                delta, orientation, rangeAxisEdge, itemPaint);
    }

    return entityArea;
}

private Shape drawHighLowRange(Graphics2D g2,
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

    drawOrientedLine(g2, orientation, xx, yyLow, xx, yyHigh);
    return createHighLowEntityArea(
            orientation, xx, yyLow, yyHigh);
}

private Shape createHighLowEntityArea(PlotOrientation orientation,
                                      double xx,
                                      double yyLow,
                                      double yyHigh) {

    double minimum = Math.min(yyLow, yyHigh);
    double length = Math.abs(yyHigh - yyLow);

    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(minimum, xx - 1.0, length, 2.0);
    }
    if (orientation == PlotOrientation.VERTICAL) {
        return new Rectangle2D.Double(xx - 1.0, minimum, 2.0, length);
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
    g2.setPaint(getTickPaint(this.openTickPaint, itemPaint));

    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(
                yyOpen, xx + delta, yyOpen, xx));
    }
    else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(
                xx - delta, yyOpen, xx, yyOpen));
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
    g2.setPaint(getTickPaint(this.closeTickPaint, itemPaint));

    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(
                yyClose, xx, yyClose, xx - delta));
    }
    else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(
                xx, yyClose, xx + delta, yyClose));
    }
}

private Paint getTickPaint(Paint tickPaint, Paint itemPaint) {
    if (tickPaint != null) {
        return tickPaint;
    }
    return itemPaint;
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
    double yy = rangeAxis.valueToJava2D(y, dataArea, rangeAxisEdge);

    drawOrientedLine(g2, orientation,
            previousXX, previousYY, xx, yy);
    return true;
}

private void drawOrientedLine(Graphics2D g2,
                              PlotOrientation orientation,
                              double x1,
                              double y1,
                              double x2,
                              double y2) {

    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(y1, x1, y2, x2));
    }
    else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(x1, y1, x2, y2));
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    if (info == null) {
        return null;
    }
    return info.getOwner().getEntityCollection();
}