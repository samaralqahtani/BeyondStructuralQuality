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

    if (!getItemVisible(series, item)) {
        return;
    }

    EntityCollection entities = null;
    if (info != null) {
        entities = info.getOwner().getEntityCollection();
    }

    PlotOrientation orientation = plot.getOrientation();
    Paint paint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);
    g2.setPaint(paint);
    g2.setStroke(seriesStroke);

    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    if (Double.isNaN(x1) || Double.isNaN(y1)) {
        return;
    }

    RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, xAxisLocation);
    double transY1 = rangeAxis.valueToJava2D(y1, dataArea, yAxisLocation);

    if (getPlotLines()) {
        drawPlotLines(g2, state, series, item, dataset, plot, domainAxis, rangeAxis, dataArea, transX1, transY1, orientation, xAxisLocation, yAxisLocation);
    }

    if (getBaseShapesVisible()) {
        drawBaseShapes(g2, series, item, plot, dataArea, transX1, transY1, orientation, entities);
    }

    if (getPlotImages()) {
        drawPlotImages(g2, series, item, plot, transX1, transY1, entities);
    }

    if (isItemLabelVisible(series, item)) {
        drawItemLabel(g2, dataset, series, item, transX1, transY1, orientation, y1);
    }

    updateCrosshairValues(crosshairState, x1, y1, plot.getDomainAxisIndex(domainAxis),
            plot.getRangeAxisIndex(rangeAxis), transX1, transY1, orientation);

    if (entities != null && isPointInRect(dataArea, transX1, transY1)) {
        addEntity(entities, dataset, series, item, transX1, transY1);
    }
}

private void drawPlotLines(Graphics2D g2, XYItemRendererState state, int series, int item, XYDataset dataset, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, double transX1, double transY1, PlotOrientation orientation, RectangleEdge xAxisLocation, RectangleEdge yAxisLocation) {
    // implementation of drawPlotLines
}

private void drawBaseShapes(Graphics2D g2, int series, int item, XYPlot plot, Rectangle2D dataArea, double transX1, double transY1, PlotOrientation orientation, EntityCollection entities) {
    // implementation of drawBaseShapes
}

private void drawPlotImages(Graphics2D g2, int series, int item, XYPlot plot, double transX1, double transY1, EntityCollection entities) {
    // implementation of drawPlotImages
}

private void drawItemLabel(Graphics2D g2, XYDataset dataset, int series, int item, double transX1, double transY1, PlotOrientation orientation, double y1) {
    // implementation of drawItemLabel
}

private void addEntity(EntityCollection entities, XYDataset dataset, int series, int item, double transX1, double transY1) {
    // implementation of addEntity
}