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
        entityArea = drawOhlcItem(
                g2,
                (OHLCDataset) dataset,
                series,
                item,
                xx,
                dataArea,
                domainAxis,
                rangeAxis,
                rangeAxisEdge,
                orientation,
                itemPaint);
    } else if (!drawConnectingLine(
            g2,
            dataset,
            series,
            item,
            xx,
            dataArea,
            plot,
            domainAxis,
            rangeAxis,
            rangeAxisEdge,
            orientation)) {
        return;
    }

    EntityCollection entities = getEntityCollection(info);
    if (entities != null) {
        addEntity(entities, entityArea, dataset, series, item, 0.0, 0.0);
    }
}

private Shape drawOhlcItem(Graphics2D g2,
                           OHLCDataset dataset,
                           int series,
                           int item,
                           double xx,
                           Rectangle2D dataArea,
                           ValueAxis domainAxis,
                           ValueAxis rangeAxis,
                           RectangleEdge rangeAxisEdge,
                           PlotOrientation orientation,
                           Paint itemPaint) {

    Shape entityArea = drawHighLowLine(
            g2,
            dataset,
            series,
            item,
            xx,
            dataArea,
            rangeAxis,
            rangeAxisEdge,
            orientation);

    double delta = domainAxis.isInverted()
            ? -getTickLength()
            : getTickLength();

    if (getDrawOpenTicks()) {
        drawTick(
                g2,
                dataset.getOpenValue(series, item),
                xx,
                delta,
                true,
                dataArea,
                rangeAxis,
                rangeAxisEdge,
                orientation,
                this.openTickPaint,
                itemPaint);
    }

    if (getDrawCloseTicks()) {
        drawTick(
                g2,
                dataset.getCloseValue(series, item),
                xx,
                delta,
                false,
                dataArea,
                rangeAxis,
                rangeAxisEdge,
                orientation,
                this.closeTickPaint,
                itemPaint);
    }

    return entityArea;
}

private Shape drawHighLowLine(Graphics2D g2,
                              OHLCDataset dataset,
                              int series,
                              int item,
                              double xx,
                              Rectangle2D dataArea,
                              ValueAxis rangeAxis,
                              RectangleEdge rangeAxisEdge,
                              PlotOrientation orientation) {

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

private void drawTick(Graphics2D g2,
                      double value,
                      double xx,
                      double delta,
                      boolean open,
                      Rectangle2D dataArea,
                      ValueAxis rangeAxis,
                      RectangleEdge rangeAxisEdge,
                      PlotOrientation orientation,
                      Paint tickPaint,
                      Paint itemPaint) {

    if (Double.isNaN(value)) {
        return;
    }

    double yy = rangeAxis.valueToJava2D(
            value, dataArea, rangeAxisEdge);
    g2.setPaint(tickPaint != null ? tickPaint : itemPaint);

    if (orientation == PlotOrientation.HORIZONTAL) {
        double outerX = open ? xx + delta : xx - delta;
        g2.draw(open
                ? new Line2D.Double(yy, outerX, yy, xx)
                : new Line2D.Double(yy, xx, yy, outerX));
    } else if (orientation == PlotOrientation.VERTICAL) {
        double outerX = open ? xx - delta : xx + delta;
        g2.draw(open
                ? new Line2D.Double(outerX, yy, xx, yy)
                : new Line2D.Double(xx, yy, outerX, yy));
    }
}

private boolean drawConnectingLine(Graphics2D g2,
                                   XYDataset dataset,
                                   int series,
                                   int item,
                                   double xx,
                                   Rectangle2D dataArea,
                                   XYPlot plot,
                                   ValueAxis domainAxis,
                                   ValueAxis rangeAxis,
                                   RectangleEdge rangeAxisEdge,
                                   PlotOrientation orientation) {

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
            previousX, dataArea, plot.getDomainAxisEdge());
    double previousYY = rangeAxis.valueToJava2D(
            previousY, dataArea, rangeAxisEdge);
    double currentYY = rangeAxis.valueToJava2D(
            currentY, dataArea, rangeAxisEdge);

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