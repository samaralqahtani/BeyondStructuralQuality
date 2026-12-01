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

    PlotOrientation orientation = plot.getOrientation();
    StackedXYAreaRendererState areaState = (StackedXYAreaRendererState) state;
    TableXYDataset tdataset = (TableXYDataset) dataset;
    int itemCount = tdataset.getItemCount();

    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    boolean nullPoint = false;
    if (Double.isNaN(y1)) {
        y1 = 0.0;
        nullPoint = true;
    }

    double ph1 = getPreviousHeight(tdataset, series, item);
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, plot.getDomainAxisEdge());
    double transY1 = rangeAxis.valueToJava2D(y1 + ph1, dataArea, plot.getRangeAxisEdge());

    Paint seriesPaint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);

    if (pass == 0) {
        handlePass0(g2, series, item, orientation, areaState, itemCount, dataset, domainAxis, dataArea, plot, rangeAxis, ph1, transX1, transY1, seriesPaint, seriesStroke, crosshairState);
    } else if (pass == 1) {
        handlePass1(g2, series, item, orientation, areaState, nullPoint, transX1, transY1, seriesPaint, seriesStroke, state, dataset);
    }
}

private void handlePass0(Graphics2D g2, int series, int item, PlotOrientation orientation, StackedXYAreaRendererState areaState, int itemCount, XYDataset dataset, ValueAxis domainAxis, Rectangle2D dataArea, XYPlot plot, ValueAxis rangeAxis, double ph1, double transX1, double transY1, Paint seriesPaint, Stroke seriesStroke, CrosshairState crosshairState) {
    // code from the original method's pass == 0 block
}

private void handlePass1(Graphics2D g2, int series, int item, PlotOrientation orientation, StackedXYAreaRendererState areaState, boolean nullPoint, double transX1, double transY1, Paint seriesPaint, Stroke seriesStroke, XYItemRendererState state, XYDataset dataset) {
    // code from the original method's pass == 1 block
}