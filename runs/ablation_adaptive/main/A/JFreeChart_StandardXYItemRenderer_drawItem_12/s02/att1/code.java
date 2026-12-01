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

    boolean itemVisible = getItemVisible(series, item);
    EntityCollection entities = getEntities(info);
    setupGraphics(g2, series, item, plot);
    double[] dataPoint = getDataPoint(dataset, series, item);
    itemVisible = validateDataPoint(dataPoint, itemVisible);
    double[] transDataPoint = getTransDataPoint(dataPoint, dataArea, plot, domainAxis, rangeAxis);
    drawPlotLines(g2, state, dataArea, plot, dataset, series, item, transDataPoint);
    if (!itemVisible) return;
    drawBaseShapes(g2, series, item, dataArea, plot, transDataPoint);
    drawPlotImages(g2, plot, series, item, transDataPoint);
    drawItemLabel(g2, dataset, series, item, transDataPoint, plot);
    updateCrosshairValues(crosshairState, dataPoint, plot, domainAxis, rangeAxis, transDataPoint);
    addEntity(entities, dataset, series, item, dataArea, transDataPoint);
}

private EntityCollection getEntities(PlotRenderingInfo info) {
    return info != null ? info.getOwner().getEntityCollection() : null;
}

private void setupGraphics(Graphics2D g2, int series, int item, XYPlot plot) {
    Paint paint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);
    g2.setPaint(paint);
    g2.setStroke(seriesStroke);
}

private double[] getDataPoint(XYDataset dataset, int series, int item) {
    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    return new double[]{x1, y1};
}

private boolean validateDataPoint(double[] dataPoint, boolean itemVisible) {
    return Double.isNaN(dataPoint[0]) || Double.isNaN(dataPoint[1]) ? false : itemVisible;
}

private double[] getTransDataPoint(double[] dataPoint, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis) {
    RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    double transX1 = domainAxis.valueToJava2D(dataPoint[0], dataArea, xAxisLocation);
    double transY1 = rangeAxis.valueToJava2D(dataPoint[1], dataArea, yAxisLocation);
    return new double[]{transX1, transY1};
}

private void drawPlotLines(Graphics2D g2, XYItemRendererState state, Rectangle2D dataArea, XYPlot plot, XYDataset dataset, int series, int item, double[] transDataPoint) {
    // Implementation of drawPlotLines method
}

private void drawBaseShapes(Graphics2D g2, int series, int item, Rectangle2D dataArea, XYPlot plot, double[] transDataPoint) {
    // Implementation of drawBaseShapes method
}

private void drawPlotImages(Graphics2D g2, XYPlot plot, int series, int item, double[] transDataPoint) {
    // Implementation of drawPlotImages method
}

private void drawItemLabel(Graphics2D g2, XYDataset dataset, int series, int item, double[] transDataPoint, XYPlot plot) {
    // Implementation of drawItemLabel method
}

private void updateCrosshairValues(CrosshairState crosshairState, double[] dataPoint, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, double[] transDataPoint) {
    // Implementation of updateCrosshairValues method
}

private void addEntity(EntityCollection entities, XYDataset dataset, int series, int item, Rectangle2D dataArea, double[] transDataPoint) {
    // Implementation of addEntity method
}