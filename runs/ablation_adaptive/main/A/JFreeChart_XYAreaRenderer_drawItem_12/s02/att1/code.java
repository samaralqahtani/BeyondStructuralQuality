public void drawItem(Graphics2D g2, XYItemRendererState state,
                     Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
                     ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset,
                     int series, int item, CrosshairState crosshairState, int pass) {

    if (!getItemVisible(series, item)) {
        return;
    }

    XYAreaRendererState areaState = (XYAreaRendererState) state;
    double[] dataPoint = getDataPoint(dataset, series, item);
    double[] prevPoint = getPrevPoint(dataset, series, item);
    double[] nextPoint = getNextPoint(dataset, series, item, dataset.getItemCount(series));

    double transZero = rangeAxis.valueToJava2D(0.0, dataArea, plot.getRangeAxisEdge());
    Polygon hotspot = getHotspot(plot, dataPoint, prevPoint, nextPoint, transZero);

    if (item == 0) {
        areaState.area = getNewAreaPolygon(plot, dataPoint, rangeAxis, dataArea);
    }

    addPointToArea(plot, areaState, dataPoint);

    PlotOrientation orientation = plot.getOrientation();
    Paint paint = getItemPaint(series, item);
    Stroke stroke = getItemStroke(series, item);
    g2.setPaint(paint);
    g2.setStroke(stroke);

    drawShape(g2, series, item, dataPoint, orientation);

    drawLine(g2, plot, areaState, item, prevPoint, dataPoint);

    if (getPlotArea() && item > 0 && item == (dataset.getItemCount(series) - 1)) {
        drawArea(g2, plot, areaState, series, dataPoint, transZero, dataArea);
    }

    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, dataPoint[0], dataPoint[1], domainAxisIndex,
            rangeAxisIndex, dataPoint[2], dataPoint[3], orientation);

    addEntityToCollection(state, hotspot, dataset, series, item);
}