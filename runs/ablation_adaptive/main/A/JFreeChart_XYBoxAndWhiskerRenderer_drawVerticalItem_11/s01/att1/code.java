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
    double xx = getDomainAxisLocation(domainAxis, dataArea, plot, boxAndWhiskerData.getX(series, item));
    RectangleEdge location = plot.getRangeAxisEdge();
    double width = calculateBoxWidth(dataArea, boxAndWhiskerData, series, xx);
    setGraphicsProperties(g2, series, item);
    drawBox(g2, boxAndWhiskerData, series, item, dataArea, location, xx, width);
    drawMedian(g2, boxAndWhiskerData, series, item, dataArea, location, xx, width);
    drawAverage(g2, boxAndWhiskerData, series, item, dataArea, location, xx, width);
    OutlierListCollection outlierListCollection = getOutlierListCollection(boxAndWhiskerData, series, item, dataArea, location, xx, width);
    drawOutliers(g2, rangeAxis, dataArea, location, xx, width, outlierListCollection);
    drawFarOuts(g2, rangeAxis, dataArea, location, xx, width, outlierListCollection);
    addEntities(entities, boxAndWhiskerData, series, item, dataArea, xx, location);
}

private EntityCollection getEntities(PlotRenderingInfo info) {
    return info != null ? info.getOwner().getEntityCollection() : null;
}

private double getDomainAxisLocation(ValueAxis domainAxis, Rectangle2D dataArea, XYPlot plot, Number x) {
    return domainAxis.valueToJava2D(x.doubleValue(), dataArea, plot.getDomainAxisEdge());
}

private double calculateBoxWidth(Rectangle2D dataArea, BoxAndWhiskerXYDataset boxAndWhiskerData, int series, double xx) {
    // calculation logic here
}

private void setGraphicsProperties(Graphics2D g2, int series, int item) {
    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));
}

private void drawBox(Graphics2D g2, BoxAndWhiskerXYDataset boxAndWhiskerData, int series, int item, Rectangle2D dataArea, RectangleEdge location, double xx, double width) {
    // drawing logic here
}

private void drawMedian(Graphics2D g2, BoxAndWhiskerXYDataset boxAndWhiskerData, int series, int item, Rectangle2D dataArea, RectangleEdge location, double xx, double width) {
    // drawing logic here
}

private void drawAverage(Graphics2D g2, BoxAndWhiskerXYDataset boxAndWhiskerData, int series, int item, Rectangle2D dataArea, RectangleEdge location, double xx, double width) {
    // drawing logic here
}

private OutlierListCollection getOutlierListCollection(BoxAndWhiskerXYDataset boxAndWhiskerData, int series, int item, Rectangle2D dataArea, RectangleEdge location, double xx, double width) {
    // outlier collection logic here
}

private void drawOutliers(Graphics2D g2, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location, double xx, double width, OutlierListCollection outlierListCollection) {
    // drawing logic here
}

private void drawFarOuts(Graphics2D g2, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location, double xx, double width, OutlierListCollection outlierListCollection) {
    // drawing logic here
}

private void addEntities(EntityCollection entities, BoxAndWhiskerXYDataset boxAndWhiskerData, int series, int item, Rectangle2D dataArea, double xx, RectangleEdge location) {
    // entity addition logic here
}