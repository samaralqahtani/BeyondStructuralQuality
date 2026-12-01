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
    setupGraphics(g2, series, item);

    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    if (Double.isNaN(x1) || Double.isNaN(y1)) {
        return;
    }

    double transX1 = getTransX1(domainAxis, dataArea, plot, x1);
    double transY1 = getTransY1(rangeAxis, dataArea, plot, y1);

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
        drawItemLabel(g2, plot, dataset, series, item, transX1, transY1, y1);
    }

    updateCrosshairValues(crosshairState, plot, domainAxis, rangeAxis, x1, y1, transX1, transY1);

    if (entities != null) {
        addEntity(entities, dataset, series, item, transX1, transY1, dataArea);
    }
}