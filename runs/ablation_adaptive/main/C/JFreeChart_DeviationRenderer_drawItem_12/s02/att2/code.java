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
        drawLinePass(g2, state, dataArea, info, plot, domainAxis, rangeAxis, dataset, series, item);
    } else if (isItemPass(pass)) {
        drawItemPass(g2, state, dataArea, info, plot, domainAxis, rangeAxis, dataset, series, item, crosshairState);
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
}

private void drawLinePass(Graphics2D g2,
                          XYItemRendererState state,
                          Rectangle2D dataArea,
                          PlotRenderingInfo info,
                          XYPlot plot,
                          ValueAxis domainAxis,
                          ValueAxis rangeAxis,
                          XYDataset dataset,
                          int series,
                          int item) {
    // Code for line pass extracted from the original method
}

private void drawItemPass(Graphics2D g2,
                          XYItemRendererState state,
                          Rectangle2D dataArea,
                          PlotRenderingInfo info,
                          XYPlot plot,
                          ValueAxis domainAxis,
                          ValueAxis rangeAxis,
                          XYDataset dataset,
                          int series,
                          int item,
                          CrosshairState crosshairState) {
    // Code for item pass extracted from the original method
}