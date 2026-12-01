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

    drawBoxAndWhisker(g2, xx, yyValues, width);

    List<Outlier> outliers = calculateOutliers(boxAndWhiskerData, series, item, rangeAxis, dataArea, plot, xx);
    OutlierListCollection outlierListCollection = processOutliers(outliers);

    drawOutliers(g2, outlierListCollection, width);
    drawFarOuts(g2, outlierListCollection, rangeAxis, dataArea, plot, xx);

    if (entities != null && box.intersects(dataArea)) {
        addEntity(entities, box, dataset, series, item, xx, yyValues[3]);
    }
}