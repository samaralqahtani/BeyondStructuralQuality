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

    // setup for collecting optional entity info...
    Shape entityArea = null;
    EntityCollection entities = null;
    if (info != null) {
        entities = info.getOwner().getEntityCollection();
    }

    PlotOrientation orientation = plot.getOrientation();
    Paint paint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);
    g2.setPaint(paint);
    g2.setStroke(seriesStroke);

    // get the data point...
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
        drawPlotLines(g2, state, dataArea, info, plot, domainAxis, rangeAxis, dataset, series, item, crosshairState, pass, orientation, transX1, transY1);
    }

    if (getBaseShapesVisible()) {
        entityArea = drawBaseShapes(g2, series, item, dataArea, orientation, transX1, transY1);
    }

    if (getPlotImages()) {
        entityArea = drawPlotImages(g2, plot, series, item, transX1, transY1);
    }

    // draw the item label if there is one...
    if (isItemLabelVisible(series, item)) {
        drawItemLabel(g2, orientation, dataset, series, item, transX1, transY1, (y1 < 0.0));
    }

    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, x1, y1, domainAxisIndex, rangeAxisIndex, transX1, transY1, orientation);

    // add an entity for the item...
    if (entities != null && isPointInRect(dataArea, transX1, transY1)) {
        addEntity(entities, entityArea, dataset, series, item, transX1, transY1);
    }
}

private void drawPlotLines(Graphics2D g2, XYItemRendererState state, Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, int series, int item, CrosshairState crosshairState, int pass, PlotOrientation orientation, double transX1, double transY1) {
    // implementation of drawPlotLines method
}

private Shape drawBaseShapes(Graphics2D g2, int series, int item, Rectangle2D dataArea, PlotOrientation orientation, double transX1, double transY1) {
    // implementation of drawBaseShapes method
}

private Rectangle2D drawPlotImages(Graphics2D g2, XYPlot plot, int series, int item, double transX1, double transY1) {
    // implementation of drawPlotImages method
}