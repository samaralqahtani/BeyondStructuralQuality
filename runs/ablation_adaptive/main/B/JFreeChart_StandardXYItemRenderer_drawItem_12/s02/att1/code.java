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

    boolean itemVisible = getItemVisible(series, item);
    Shape entityArea = null;
    EntityCollection entities = null;
    if (info != null) {
        entities = info.getOwner().getEntityCollection();
    }

    PlotOrientation orientation = plot.getOrientation();
    Paint paint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);
    g2.setPaint(paint);
    g2.setStroke(seriesStroke);

    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    if (Double.isNaN(x1) || Double.isNaN(y1)) {
        itemVisible = false;
    }

    RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, xAxisLocation);
    double transY1 = rangeAxis.valueToJava2D(y1, dataArea, yAxisLocation);

    if (getPlotLines()) {
        drawPlotLines(g2, state, itemVisible, series, item, dataset, orientation, transX1, transY1);
    }

    if (!itemVisible) {
        return;
    }

    if (getBaseShapesVisible()) {
        entityArea = drawBaseShapes(g2, series, item, orientation, transX1, transY1, dataArea);
    }

    if (getPlotImages()) {
        entityArea = drawPlotImages(g2, plot, series, item, transX1, transY1);
    }

    drawItemLabelAndAddEntity(g2, dataset, series, item, orientation, entities, dataArea, transX1, transY1, y1, plot, domainAxis, rangeAxis, crosshairState, entityArea);
}

private void drawPlotLines(Graphics2D g2, XYItemRendererState state, boolean itemVisible, int series, int item, XYDataset dataset, PlotOrientation orientation, double transX1, double transY1) {
    // Code for drawing plot lines
}

private Shape drawBaseShapes(Graphics2D g2, int series, int item, PlotOrientation orientation, double transX1, double transY1, Rectangle2D dataArea) {
    // Code for drawing base shapes
}

private Rectangle2D drawPlotImages(Graphics2D g2, XYPlot plot, int series, int item, double transX1, double transY1) {
    // Code for drawing plot images
}

private void drawItemLabelAndAddEntity(Graphics2D g2, XYDataset dataset, int series, int item, PlotOrientation orientation, EntityCollection entities, Rectangle2D dataArea, double transX1, double transY1, double y1, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, CrosshairState crosshairState, Shape entityArea) {
    // Code for drawing item label and adding entity
}