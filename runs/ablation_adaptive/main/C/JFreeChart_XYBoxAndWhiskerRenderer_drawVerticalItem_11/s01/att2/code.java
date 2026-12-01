public void drawVerticalItem(Graphics2D g2,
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

    EntityCollection entities = getEntities(info);
    BoxAndWhiskerXYDataset boxAndWhiskerData = (BoxAndWhiskerXYDataset) dataset;

    double xx = calculateXPosition(boxAndWhiskerData, series, item, domainAxis, dataArea, plot);
    double[] yyValues = calculateYValues(boxAndWhiskerData, series, item, rangeAxis, dataArea, plot);
    double width = calculateBoxWidth(boxAndWhiskerData, series, dataArea);

    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));

    drawBoxAndWhisker(g2, xx, yyValues, width, series, item);
    drawOutliers(g2, boxAndWhiskerData, series, item, xx, width, yyValues, dataArea, rangeAxis, plot, entities);
}

private void drawBoxAndWhisker(Graphics2D g2, double xx, double[] yyValues, double width, int series, int item) {
    // the rest of the code is the same
}

private void drawOutliers(Graphics2D g2, BoxAndWhiskerXYDataset data, int series, int item, double xx, double width, double[] yyValues, Rectangle2D dataArea, ValueAxis rangeAxis, XYPlot plot, EntityCollection entities) {
    // the rest of the code is the same
}