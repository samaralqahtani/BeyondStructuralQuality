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
        drawPlotLines(g2, state, item, series, itemVisible, transX1, transY1, orientation, dataset, dataArea, plot, domainAxis, rangeAxis);
    }

    if (!itemVisible) {
        return;
    }

    if (getBaseShapesVisible()) {
        entityArea = drawBaseShapes(g2, series, item, transX1, transY1, orientation, dataArea);
    }

    if (getPlotImages()) {
        entityArea = drawPlotImages(g2, plot, series, item, transX1, transY1);
    }

    double xx = transX1;
    double yy = transY1;
    if (orientation == PlotOrientation.HORIZONTAL) {
        xx = transY1;
        yy = transX1;
    }

    if (isItemLabelVisible(series, item)) {
        drawItemLabel(g2, orientation, dataset, series, item, xx, yy, (y1 < 0.0));
    }

    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, x1, y1, domainAxisIndex, rangeAxisIndex, transX1, transY1, orientation);

    if (entities != null && isPointInRect(dataArea, xx, yy)) {
        addEntity(entities, entityArea, dataset, series, item, xx, yy);
    }
}

private void drawPlotLines(Graphics2D g2, XYItemRendererState state, int item, int series, boolean itemVisible, double transX1, double transY1, PlotOrientation orientation, XYDataset dataset, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis) {
    // Code for drawing plot lines
}

private Shape drawBaseShapes(Graphics2D g2, int series, int item, double transX1, double transY1, PlotOrientation orientation, Rectangle2D dataArea) {
    // Code for drawing base shapes
}

private Rectangle2D drawPlotImages(Graphics2D g2, XYPlot plot, int series, int item, double transX1, double transY1) {
    // Code for drawing plot images
}