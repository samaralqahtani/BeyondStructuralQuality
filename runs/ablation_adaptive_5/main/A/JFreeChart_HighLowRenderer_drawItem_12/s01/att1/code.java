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

    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();
    double xx = domainAxis.valueToJava2D(x, dataArea, domainEdge);

    Paint itemPaint = getItemPaint(series, item);
    g2.setPaint(itemPaint);
    g2.setStroke(getItemStroke(series, item));

    Shape entityArea;
    if (dataset instanceof OHLCDataset) {
        entityArea = drawOhlcItem(
                g2, dataArea, domainAxis, rangeAxis,
                (OHLCDataset) dataset, series, item, xx,
                orientation, rangeEdge, itemPaint);
    } else {
        entityArea = null;
        if (!drawLineItem(g2, dataArea, domainAxis, rangeAxis, dataset,
                series, item, xx, orientation, domainEdge, rangeEdge)) {
            return;
        }
    }

    EntityCollection entities = getEntityCollection(info);
    if (entities != null) {
        addEntity(entities, entityArea, dataset, series, item, 0.0, 0.0);
    }
}

private Shape drawOhlcItem(Graphics2D g2,
                           Rectangle2D dataArea,
                           ValueAxis domainAxis,
                           ValueAxis rangeAxis,
                           OHLCDataset dataset,
                           int series,
                           int item,
                           double xx,
                           PlotOrientation orientation,
                           RectangleEdge rangeEdge,
                           Paint itemPaint) {

    Shape entityArea = drawHighLow(
            g2, dataArea, rangeAxis, dataset, series, item,
            xx, orientation, rangeEdge);

    double delta = domainAxis.isInverted()
            ? -getTickLength()
            : getTickLength();

    if (getDrawOpenTicks()) {
        drawOpenTick(g2, dataArea, rangeAxis, dataset, series, item,
                xx, delta, orientation, rangeEdge, itemPaint);
    }

    if (getDrawCloseTicks()) {
        drawCloseTick(g2, dataArea, rangeAxis, dataset, series, item,
                xx, delta, orientation, rangeEdge, itemPaint);
    }

    return entityArea;
}

private Shape drawHighLow(Graphics2D g2,
                          Rectangle2D dataArea,
                          ValueAxis rangeAxis,
                          OHLCDataset dataset,
                          int series,
                          int item,
                          double xx,
                          PlotOrientation orientation,
                          RectangleEdge rangeEdge) {

    double high = dataset.getHighValue(series, item);
    double low = dataset.getLowValue(series, item);
    if (Double.isNaN(high) || Double.isNaN(low)) {
        return null;
    }

    double yyHigh = rangeAxis.valueToJava2D(high, dataArea, rangeEdge);
    double yyLow = rangeAxis.valueToJava2D(low, dataArea, rangeEdge);

    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(yyLow, xx, yyHigh, xx));
        return new Rectangle2D.Double(
                Math.min(yyLow, yyHigh),
                xx - 1.0,
                Math.abs(yyHigh - yyLow),
                2.0);
    }

    if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(xx, yyLow, xx, yyHigh));
        return new Rectangle2D.Double(
                xx - 1.0,
                Math.min(yyLow, yyHigh),
                2.0,
                Math.abs(yyHigh - yyLow));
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
                          RectangleEdge rangeEdge,
                          Paint itemPaint) {

    double open = dataset.getOpenValue(series, item);
    if (Double.isNaN(open)) {
        return;
    }

    double yyOpen = rangeAxis.valueToJava2D(open, dataArea, rangeEdge);
    g2.setPaint(this.openTickPaint != null ? this.openTickPaint : itemPaint);

    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(yyOpen, xx + delta, yyOpen, xx));
    } else if (orientation == PlotOrientation.VERTICAL) {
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
                           RectangleEdge rangeEdge,
                           Paint itemPaint) {

    double close = dataset.getCloseValue(series, item);
    if (Double.isNaN(close)) {
        return;
    }

    double yyClose = rangeAxis.valueToJava2D(close, dataArea, rangeEdge);
    g2.setPaint(this.closeTickPaint != null ? this.closeTickPaint : itemPaint);

    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(yyClose, xx, yyClose, xx - delta));
    } else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(xx, yyClose, xx + delta, yyClose));
    }
}

private boolean drawLineItem(Graphics2D g2,
                             Rectangle2D dataArea,
                             ValueAxis domainAxis,
                             ValueAxis rangeAxis,
                             XYDataset dataset,
                             int series,
                             int item,
                             double xx,
                             PlotOrientation orientation,
                             RectangleEdge domainEdge,
                             RectangleEdge rangeEdge) {

    if (item == 0) {
        return true;
    }

    double previousX = dataset.getXValue(series, item - 1);
    double previousY = dataset.getYValue(series, item - 1);
    double currentY = dataset.getYValue(series, item);

    if (Double.isNaN(previousX)
            || Double.isNaN(previousY)
            || Double.isNaN(currentY)) {
        return false;
    }

    double previousXX = domainAxis.valueToJava2D(
            previousX, dataArea, domainEdge);
    double previousYY = rangeAxis.valueToJava2D(
            previousY, dataArea, rangeEdge);
    double currentYY = rangeAxis.valueToJava2D(
            currentY, dataArea, rangeEdge);

    if (orientation == PlotOrientation.HORIZONTAL) {
        g2.draw(new Line2D.Double(
                previousYY, previousXX, currentYY, xx));
    } else if (orientation == PlotOrientation.VERTICAL) {
        g2.draw(new Line2D.Double(
                previousXX, previousYY, xx, currentYY));
    }

    return true;
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return info != null ? info.getOwner().getEntityCollection() : null;
}