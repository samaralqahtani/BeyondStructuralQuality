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
    double y1 = handlePossibleNaNValue(dataset.getYValue(series, item));
    double ph1 = getPreviousHeight(tdataset, series, item);
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, plot.getDomainAxisEdge());
    double transY1 = rangeAxis.valueToJava2D(y1 + ph1, dataArea, plot.getRangeAxisEdge());

    Paint seriesPaint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);

    if (pass == 0) {
        handleFirstPass(g2, series, item, orientation, areaState, transX1, transY1, ph1, tdataset, dataArea, plot, domainAxis, rangeAxis, seriesPaint, seriesStroke, itemCount);
    } else if (pass == 1) {
        handleSecondPass(g2, series, item, orientation, areaState, transX1, transY1, seriesPaint, seriesStroke, state, plot);
    }
}

private double handlePossibleNaNValue(double value) {
    if (Double.isNaN(value)) {
        return 0.0;
    }
    return value;
}

private void handleFirstPass(Graphics2D g2, int series, int item, PlotOrientation orientation, StackedXYAreaRendererState areaState, double transX1, double transY1, double ph1, TableXYDataset tdataset, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, Paint seriesPaint, Stroke seriesStroke, int itemCount) {
    // ... code for first pass ...
}

private void handleSecondPass(Graphics2D g2, int series, int item, PlotOrientation orientation, StackedXYAreaRendererState areaState, double transX1, double transY1, Paint seriesPaint, Stroke seriesStroke, XYItemRendererState state, XYPlot plot) {
    // ... code for second pass ...
}