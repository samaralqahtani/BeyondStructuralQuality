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
    Shape entityArea = null;
    EntityCollection entities = getEntities(info);

    setGraphicsAttributes(g2, series, item, plot);

    double[] dataPoint = getDataPoint(dataset, series, item);
    if (isDataPointInvalid(dataPoint)) {
        itemVisible = false;
    }

    double[] transDataPoint = getTransDataPoint(domainAxis, rangeAxis, dataArea, plot, dataPoint);

    if (getPlotLines()) {
        drawPlotLines(g2, state, series, item, dataset, domainAxis, rangeAxis, dataArea, plot, itemVisible, transDataPoint);
    }

    if (!itemVisible) {
        return;
    }

    if (getBaseShapesVisible()) {
        entityArea = drawBaseShapes(g2, series, item, plot, transDataPoint, dataArea);
    }

    if (getPlotImages()) {
        entityArea = drawPlotImages(g2, series, item, plot, transDataPoint);
    }

    double[] xy = getXY(plot.getOrientation(), transDataPoint);

    if (isItemLabelVisible(series, item)) {
        drawItemLabel(g2, plot.getOrientation(), dataset, series, item, xy[0], xy[1], (dataPoint[1] < 0.0));
    }

    updateCrosshairValues(crosshairState, dataPoint[0], dataPoint[1], plot.getDomainAxisIndex(domainAxis),
            plot.getRangeAxisIndex(rangeAxis), transDataPoint[0], transDataPoint[1], plot.getOrientation());

    if (entities != null && isPointInRect(dataArea, xy[0], xy[1])) {
        addEntity(entities, entityArea, dataset, series, item, xy[0], xy[1]);
    }
}