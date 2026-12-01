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

    if (!isXValueWithinAxisRange(dataset, series, item, domainAxis)) {
        return;
    }

    double xx = calculateXValue(dataset, series, item, domainAxis, dataArea, plot);
    EntityCollection entities = getEntityCollection(info);
    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge location = plot.getRangeAxisEdge();

    setGraphicsProperties(g2, series, item);

    if (dataset instanceof OHLCDataset) {
        drawOHLCItem(g2, dataArea, plot, domainAxis, rangeAxis, dataset, series, item, orientation, location, xx);
    } else {
        drawNonOHLCItem(g2, dataArea, plot, domainAxis, rangeAxis, dataset, series, item, orientation, location, xx);
    }

    if (entities != null) {
        addEntity(entities, entityArea, dataset, series, item, 0.0, 0.0);
    }
}

private boolean isXValueWithinAxisRange(XYDataset dataset, int series, int item, ValueAxis domainAxis) {
    double x = dataset.getXValue(series, item);
    return domainAxis.getRange().contains(x);
}

private double calculateXValue(XYDataset dataset, int series, int item, ValueAxis domainAxis, Rectangle2D dataArea, XYPlot plot) {
    double x = dataset.getXValue(series, item);
    return domainAxis.valueToJava2D(x, dataArea, plot.getDomainAxisEdge());
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    if (info != null) {
        return info.getOwner().getEntityCollection();
    }
    return null;
}

private void setGraphicsProperties(Graphics2D g2, int series, int item) {
    Paint itemPaint = getItemPaint(series, item);
    Stroke itemStroke = getItemStroke(series, item);
    g2.setPaint(itemPaint);
    g2.setStroke(itemStroke);
}

private void drawOHLCItem(Graphics2D g2, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, int series, int item, PlotOrientation orientation, RectangleEdge location, double xx) {
    OHLCDataset hld = (OHLCDataset) dataset;
    drawHighLowLine(g2, dataArea, plot, domainAxis, rangeAxis, hld, series, item, orientation, location, xx);
    drawOpenTick(g2, dataArea, plot, domainAxis, rangeAxis, hld, series, item, orientation, location, xx);
    drawCloseTick(g2, dataArea, plot, domainAxis, rangeAxis, hld, series, item, orientation, location, xx);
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
            if (orientation == PlotOrientation.HORIZONTAL) {
                g2.draw(new Line2D.Double(yy0, xx0, yy, xx));
            } else if (orientation == PlotOrientation.VERTICAL) {
                g2.draw(new Line2D.Double(xx0, yy0, xx, yy));
            }
        }
    }
}