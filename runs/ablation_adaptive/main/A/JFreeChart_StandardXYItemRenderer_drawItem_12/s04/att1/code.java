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
    if (isDataPointInvalid(dataPoint)) {
        itemVisible = false;
    }

    double[] transDataPoint = getTransDataPoint(dataPoint, dataArea, plot, domainAxis, rangeAxis);

    if (getPlotLines()) {
        drawPlotLines(g2, state, series, item, dataset, dataArea, plot, domainAxis, rangeAxis, transDataPoint, itemVisible);
    }

    if (!itemVisible) {
        return;
    }

    if (getBaseShapesVisible()) {
        drawBaseShapes(g2, series, item, dataArea, plot, transDataPoint);
    }

    if (getPlotImages()) {
        drawPlotImages(g2, plot, series, item, transDataPoint);
    }

    drawItemLabel(g2, series, item, dataset, plot, transDataPoint);

    updateCrosshairValues(crosshairState, dataPoint, plot, domainAxis, rangeAxis, transDataPoint);

    if (entities != null) {
        addEntity(entities, dataset, series, item, transDataPoint, dataArea);
    }
}