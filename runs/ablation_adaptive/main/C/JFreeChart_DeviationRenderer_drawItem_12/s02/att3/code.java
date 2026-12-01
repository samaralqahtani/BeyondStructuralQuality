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

    if (pass == 0) {
        drawFirstPass(g2, state, dataArea, info, plot, domainAxis, rangeAxis, dataset, series, item);
    } else if (isLinePass(pass)) {
        drawLinePass(g2, state, dataArea, plot, dataset, series, item, domainAxis, rangeAxis);
    } else if (isItemPass(pass)) {
        drawItemPass(g2, plot, dataset, pass, series, item, domainAxis, dataArea, rangeAxis, crosshairState, info);
    }
}

private void drawFirstPass(Graphics2D g2,
                           XYItemRendererState state,
                           Rectangle2D dataArea,
                           PlotRenderingInfo info,
                           XYPlot plot,
                           ValueAxis domainAxis,
                           ValueAxis rangeAxis,
                           XYDataset dataset,
                           int series,
                           int item) {
    // Code for first pass extracted from the original method
    // ...
}

private void drawLinePass(Graphics2D g2,
                          XYItemRendererState state,
                          Rectangle2D dataArea,
                          XYPlot plot,
                          XYDataset dataset,
                          int series,
                          int item,
                          ValueAxis domainAxis,
                          ValueAxis rangeAxis) {
    // Code for line pass extracted from the original method
    // ...
}

private void drawItemPass(Graphics2D g2,
                          XYPlot plot,
                          XYDataset dataset,
                          int pass,
                          int series,
                          int item,
                          ValueAxis domainAxis,
                          Rectangle2D dataArea,
                          ValueAxis rangeAxis,
                          CrosshairState crosshairState,
                          PlotRenderingInfo info) {
    // Code for item pass extracted from the original method
    // ...
}