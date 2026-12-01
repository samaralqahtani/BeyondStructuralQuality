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

    double[] dataValues = getDataValues(dataset, series, item);
    double x1 = dataValues[0];
    double y1 = dataValues[1];
    boolean nullPoint = dataValues[2] == 1.0;

    double ph1 = getPreviousHeight(tdataset, series, item);
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, plot.getDomainAxisEdge());
    double transY1 = rangeAxis.valueToJava2D(y1 + ph1, dataArea, plot.getRangeAxisEdge());

    Paint seriesPaint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);

    if (pass == 0) {
        handleFirstPass(g2, series, item, orientation, areaState, transX1, transY1, plot, dataArea, rangeAxis, tdataset, itemCount, seriesPaint, seriesStroke, domainAxis, crosshairState);
    } else if (pass == 1) {
        handleSecondPass(g2, series, item, plot, orientation, transX1, transY1, nullPoint, seriesPaint, seriesStroke, state, dataset);
    }
}

private double[] getDataValues(XYDataset dataset, int series, int item) {
    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    boolean nullPoint = false;
    if (Double.isNaN(y1)) {
        y1 = 0.0;
        nullPoint = true;
    }
    return new double[]{x1, y1, nullPoint ? 1.0 : 0.0};
}

private void handleFirstPass(Graphics2D g2, int series, int item, PlotOrientation orientation, StackedXYAreaRendererState areaState, double transX1, double transY1, XYPlot plot, Rectangle2D dataArea, ValueAxis rangeAxis, TableXYDataset tdataset, int itemCount, Paint seriesPaint, Stroke seriesStroke, ValueAxis domainAxis, CrosshairState crosshairState) {
    // Code from the first pass in the original method
}

private void handleSecondPass(Graphics2D g2, int series, int item, XYPlot plot, PlotOrientation orientation, double transX1, double transY1, boolean nullPoint, Paint seriesPaint, Stroke seriesStroke, XYItemRendererState state, XYDataset dataset) {
    // Code from the second pass in the original method
}