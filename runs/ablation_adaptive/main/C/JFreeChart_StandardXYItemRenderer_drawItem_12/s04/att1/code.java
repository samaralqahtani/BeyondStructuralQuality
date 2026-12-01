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

    double transX1 = getTranslatedValue(domainAxis, x1, dataArea, plot.getDomainAxisEdge());
    double transY1 = getTranslatedValue(rangeAxis, y1, dataArea, plot.getRangeAxisEdge());

    if (getPlotLines()) {
        drawPlotLines(g2, state, series, item, dataset, plot.getOrientation(), transX1, transY1, dataArea);
    }

    if (getBaseShapesVisible()) {
        drawBaseShapes(g2, series, item, plot.getOrientation(), transX1, transY1, dataArea);
    }

    if (getPlotImages()) {
        drawPlotImages(g2, plot, series, item, transX1, transY1);
    }

    if (isItemLabelVisible(series, item)) {
        drawItemLabel(g2, plot.getOrientation(), dataset, series, item, transX1, transY1, y1 < 0.0);
    }

    updateCrosshairValues(crosshairState, x1, y1, plot, domainAxis, rangeAxis, transX1, transY1);

    if (entities != null && isPointInRect(dataArea, transX1, transY1)) {
        addEntity(entities, null, dataset, series, item, transX1, transY1);
    }
}