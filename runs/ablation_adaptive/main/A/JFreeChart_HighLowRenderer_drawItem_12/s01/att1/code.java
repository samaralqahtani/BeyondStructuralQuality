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
    if (!isXWithinAxisRange(domainAxis, x)) {
        return;
    }
    double xx = domainAxis.valueToJava2D(x, dataArea, plot.getDomainAxisEdge());

    EntityCollection entities = getEntities(info);
    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge location = plot.getRangeAxisEdge();

    setGraphicsProperties(g2, series, item);

    if (dataset instanceof OHLCDataset) {
        drawOHLCDataset(g2, (OHLCDataset) dataset, series, item, dataArea, location, orientation, xx);
    } else {
        drawNonOHLCDataset(g2, dataset, series, item, dataArea, domainAxis, rangeAxis, location, orientation, xx);
    }

    if (entities != null) {
        addEntity(entities, entityArea, dataset, series, item, 0.0, 0.0);
    }
}

private boolean isXWithinAxisRange(ValueAxis domainAxis, double x) {
    return domainAxis.getRange().contains(x);
}

private EntityCollection getEntities(PlotRenderingInfo info) {
    return info != null ? info.getOwner().getEntityCollection() : null;
}

private void setGraphicsProperties(Graphics2D g2, int series, int item) {
    Paint itemPaint = getItemPaint(series, item);
    Stroke itemStroke = getItemStroke(series, item);
    g2.setPaint(itemPaint);
    g2.setStroke(itemStroke);
}

private void drawOHLCDataset(Graphics2D g2, OHLCDataset hld, int series, int item, Rectangle2D dataArea, RectangleEdge location, PlotOrientation orientation, double xx) {
    // The code for drawing OHLCDataset goes here
}

private void drawNonOHLCDataset(Graphics2D g2, XYDataset dataset, int series, int item, Rectangle2D dataArea, ValueAxis domainAxis, ValueAxis rangeAxis, RectangleEdge location, PlotOrientation orientation, double xx) {
    // The code for drawing non-OHLCDataset goes here
}