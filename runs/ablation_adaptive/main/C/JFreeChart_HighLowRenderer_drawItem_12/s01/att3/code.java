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

    double xx = calculateXValueJava2D(dataset, series, item, domainAxis, dataArea, plot);

    EntityCollection entities = getEntityCollection(info);

    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge location = plot.getRangeAxisEdge();

    setGraphicsProperties(g2, series, item);

    if (dataset instanceof OHLCDataset) {
        drawOHLCDataset(g2, (OHLCDataset) dataset, series, item, dataArea, location, orientation, xx, entities);
    } else {
        drawNonOHLCDataset(g2, dataset, series, item, dataArea, location, orientation, xx);
    }

    if (entities != null) {
        addEntity(entities, null, dataset, series, item, 0.0, 0.0);
    }
}

private boolean isXValueWithinAxisRange(XYDataset dataset, int series, int item, ValueAxis domainAxis) {
    double x = dataset.getXValue(series, item);
    return domainAxis.getRange().contains(x);
}

private double calculateXValueJava2D(XYDataset dataset, int series, int item, ValueAxis domainAxis, Rectangle2D dataArea, XYPlot plot) {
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

private void drawOHLCDataset(Graphics2D g2, OHLCDataset hld, int series, int item, Rectangle2D dataArea, RectangleEdge location, PlotOrientation orientation, double xx, EntityCollection entities) {
    // code for drawing OHLCDataset
    // The code from the original method that handles the drawing of OHLCDataset should be moved here.
}

private void drawNonOHLCDataset(Graphics2D g2, XYDataset dataset, int series, int item, Rectangle2D dataArea, RectangleEdge location, PlotOrientation orientation, double xx) {
    // code for drawing non-OHLCDataset
    // The code from the original method that handles the drawing of non-OHLCDataset should be moved here.
}