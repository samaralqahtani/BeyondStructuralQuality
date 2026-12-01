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
    double y1 = handleNullPoint(dataset.getYValue(series, item));

    double ph1 = getPreviousHeight(tdataset, series, item);
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, plot.getDomainAxisEdge());
    double transY1 = rangeAxis.valueToJava2D(y1 + ph1, dataArea, plot.getRangeAxisEdge());

    Paint seriesPaint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);

    if (pass == 0) {
        handleFirstPass(item, orientation, areaState, transX1, transY1, rangeAxis, ph1, dataArea, plot, seriesPaint, seriesStroke, series, g2, x1, y1, domainAxis, crosshairState, itemCount, dataset);
    } else if (pass == 1) {
        handleSecondPass(series, item, orientation, transX1, transY1, seriesPaint, seriesStroke, g2, state, dataset);
    }
}

private double handleNullPoint(double y1) {
    if (Double.isNaN(y1)) {
        y1 = 0.0;
    }
    return y1;
}

private void handleFirstPass(int item, PlotOrientation orientation, StackedXYAreaRendererState areaState, double transX1, double transY1, ValueAxis rangeAxis, double ph1, Rectangle2D dataArea, XYPlot plot, Paint seriesPaint, Stroke seriesStroke, int series, Graphics2D g2, double x1, double y1, ValueAxis domainAxis, CrosshairState crosshairState, int itemCount, XYDataset dataset) {
    // ... code for first pass
}

private void handleSecondPass(int series, int item, PlotOrientation orientation, double transX1, double transY1, Paint seriesPaint, Stroke seriesStroke, Graphics2D g2, XYItemRendererState state, XYDataset dataset) {
    // ... code for second pass
}