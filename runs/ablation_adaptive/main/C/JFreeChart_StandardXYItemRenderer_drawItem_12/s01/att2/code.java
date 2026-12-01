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

    setupGraphics(g2, series, item);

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
        drawPlotLines(g2, state, series, item, dataset, plot, dataArea, domainAxis, rangeAxis, transX1, transY1);
    }

    if (getBaseShapesVisible()) {
        drawBaseShapes(g2, series, item, plot, dataArea, transX1, transY1);
    }

    if (getPlotImages()) {
        drawPlotImages(g2, plot, series, item, transX1, transY1);
    }

    if (isItemLabelVisible(series, item)) {
        drawItemLabel(g2, plot.getOrientation(), dataset, series, item, transX1, transY1, (y1 < 0.0));
    }

    updateCrosshairValues(crosshairState, plot.getDomainAxisIndex(domainAxis), plot.getRangeAxisIndex(rangeAxis), x1, y1, transX1, transY1, plot.getOrientation());

    if (entities != null) {
        addEntity(entities, null, dataset, series, item, transX1, transY1);
    }
}

private void setupGraphics(Graphics2D g2, int series, int item) {
    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));
}

private void drawPlotLines(Graphics2D g2, XYItemRendererState state, int series, int item, XYDataset dataset, XYPlot plot, Rectangle2D dataArea, ValueAxis domainAxis, ValueAxis rangeAxis, double transX1, double transY1) {
    // implementation omitted for brevity
}

private void drawBaseShapes(Graphics2D g2, int series, int item, XYPlot plot, Rectangle2D dataArea, double transX1, double transY1) {
    // implementation omitted for brevity
}

private void drawPlotImages(Graphics2D g2, XYPlot plot, int series, int item, double transX1, double transY1) {
    // implementation omitted for brevity
}

private void drawItemLabel(Graphics2D g2, PlotOrientation orientation, XYDataset dataset, int series, int item, double x, double y, boolean negative) {
    // implementation omitted for brevity
}

private void updateCrosshairValues(CrosshairState crosshairState, int domainAxisIndex, int rangeAxisIndex, double x, double y, double transX1, double transY1, PlotOrientation orientation) {
    // implementation omitted for brevity
}

private void addEntity(EntityCollection entities, Shape area, XYDataset dataset, int series, int item, double x, double y) {
    // implementation omitted for brevity
}