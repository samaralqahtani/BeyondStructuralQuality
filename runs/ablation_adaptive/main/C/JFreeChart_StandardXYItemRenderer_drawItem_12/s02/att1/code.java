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

    EntityCollection entities = getEntities(info);
    setupGraphics2D(g2, series, item);
    double[] dataPoint = getDataPoint(dataset, series, item);
    double[] transDataPoint = getTransDataPoint(domainAxis, rangeAxis, dataArea, plot, dataPoint);

    if (getPlotLines()) {
        drawPlotLines(g2, state, series, item, dataset, plot, domainAxis, rangeAxis, dataArea, transDataPoint);
    }

    if (getBaseShapesVisible()) {
        drawBaseShapes(g2, series, item, plot, dataArea, transDataPoint, entities);
    }

    if (getPlotImages()) {
        drawPlotImages(g2, series, item, plot, transDataPoint, entities);
    }

    if (isItemLabelVisible(series, item)) {
        drawItemLabel(g2, dataset, series, item, transDataPoint);
    }

    updateCrosshairValues(crosshairState, dataPoint, transDataPoint, plot, domainAxis, rangeAxis);

    if (entities != null) {
        addEntity(entities, dataset, series, item, transDataPoint, dataArea);
    }
}