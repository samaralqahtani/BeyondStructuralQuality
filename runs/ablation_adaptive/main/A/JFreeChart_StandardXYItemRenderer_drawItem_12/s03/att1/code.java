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
    setGraphicsProperties(g2, plot, series, item);

    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    itemVisible = validateDataPoint(x1, y1, itemVisible);

    RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, xAxisLocation);
    double transY1 = rangeAxis.valueToJava2D(y1, dataArea, yAxisLocation);

    if (getPlotLines()) {
        drawPlotLines(g2, state, plot, dataset, series, item, dataArea, domainAxis, rangeAxis, xAxisLocation, yAxisLocation, transX1, transY1, itemVisible);
    }

    if (!itemVisible) {
        return;
    }

    Shape entityArea = drawBaseShapes(g2, plot, series, item, dataArea, transX1, transY1);
    entityArea = drawPlotImages(g2, plot, series, item, transX1, transY1, entityArea);

    double xx = transX1;
    double yy = transY1;
    if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        xx = transY1;
        yy = transX1;
    }

    drawItemLabel(g2, plot, dataset, series, item, xx, yy, y1);
    updateCrosshairValues(crosshairState, plot, x1, y1, domainAxis, rangeAxis, transX1, transY1);
    addEntity(entities, entityArea, dataset, series, item, dataArea, xx, yy);
}