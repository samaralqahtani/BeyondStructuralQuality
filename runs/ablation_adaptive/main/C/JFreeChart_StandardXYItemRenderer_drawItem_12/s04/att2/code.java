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

    EntityCollection entities = null;
    if (info != null) {
        entities = info.getOwner().getEntityCollection();
    }

    setupGraphics(g2, series, item);

    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    if (Double.isNaN(x1) || Double.isNaN(y1)) {
        return;
    }

    RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, xAxisLocation);
    double transY1 = rangeAxis.valueToJava2D(y1, dataArea, yAxisLocation);

    if (getPlotLines()) {
        drawPlotLines(g2, state, series, item, dataset, plot.getOrientation(), transX1, transY1, dataArea);
    }

    if (getBaseShapesVisible()) {
        drawBaseShapes(g2, series, item, plot.getOrientation(), transX1, transY1, dataArea);
    }

    if (getPlotImages()) {
        drawPlotImages(g2, plot, series, item, transX1, transY1);
    }

    if (isItemLabelVisible(series, item)) {
        drawItemLabel(g2, plot.getOrientation(), dataset, series, item, transX1, transY1, y1 < 0.0);
    }

    updateCrosshairValues(crosshairState, x1, y1, plot, domainAxis, rangeAxis, transX1, transY1);

    if (entities != null && isPointInRect(dataArea, transX1, transY1)) {
        addEntity(entities, null, dataset, series, item, transX1, transY1);
    }
}

private void setupGraphics(Graphics2D g2, int series, int item) {
    Paint paint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);
    g2.setPaint(paint);
    g2.setStroke(seriesStroke);
}

private void drawPlotLines(Graphics2D g2, XYItemRendererState state, int series, int item, XYDataset dataset, PlotOrientation orientation, double transX1, double transY1, Rectangle2D dataArea) {
    // logic for drawing plot lines
}

private void drawBaseShapes(Graphics2D g2, int series, int item, PlotOrientation orientation, double transX1, double transY1, Rectangle2D dataArea) {
    // logic for drawing base shapes
}

private void drawPlotImages(Graphics2D g2, XYPlot plot, int series, int item, double transX1, double transY1) {
    // logic for drawing plot images
}

private void drawItemLabel(Graphics2D g2, PlotOrientation orientation, XYDataset dataset, int series, int item, double x, double y, boolean negative) {
    // logic for drawing item labels
}

private void updateCrosshairValues(CrosshairState crosshairState, double x1, double y1, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, double transX1, double transY1) {
    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, x1, y1, domainAxisIndex, rangeAxisIndex, transX1, transY1, plot.getOrientation());
}