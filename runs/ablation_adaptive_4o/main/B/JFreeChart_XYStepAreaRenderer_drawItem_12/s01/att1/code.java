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
    int itemCount = dataset.getItemCount(series);

    setupGraphics(g2, series, item);

    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, plot.getDomainAxisEdge());
    double transY1 = restrictValueToDataArea(rangeAxis.valueToJava2D(getValidYValue(y1), dataArea, plot.getRangeAxisEdge()), plot, dataArea);

    initializePolygonIfNeeded(y1, transX1, transY1, rangeAxis, dataArea, plot, orientation);

    double transX0 = 0, transY0 = restrictValueToDataArea(getRangeBase(), plot, dataArea);
    if (item > 0) {
        transX0 = processPreviousDataPoint(dataset, series, item, domainAxis, rangeAxis, dataArea, plot, orientation, transX1, transY1);
    }

    Shape shape = processCurrentDataPoint(g2, orientation, series, item, transX1, transY1, y1);

    finalizePolygonIfNeeded(g2, item, itemCount, y1, transX1, rangeAxis, dataArea, plot, orientation);

    updateCrosshairAndEntities(state, crosshairState, dataset, series, item, x1, y1, transX1, transY1, orientation, shape);
}

private void setupGraphics(Graphics2D g2, int series, int item) {
    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));
}

private double getValidYValue(double y) {
    return Double.isNaN(y) ? getRangeBase() : y;
}

private void initializePolygonIfNeeded(double y1, double transX1, double transY1, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot, PlotOrientation orientation) {
    if (this.pArea == null && !Double.isNaN(y1)) {
        this.pArea = new Polygon();
        double transYBase = restrictValueToDataArea(rangeAxis.valueToJava2D(getRangeBase(), dataArea, plot.getRangeAxisEdge()), plot, dataArea);
        addPointToPolygon(transX1, transYBase, orientation);
    }
}

private double processPreviousDataPoint(XYDataset dataset, int series, int item, ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot, PlotOrientation orientation, double transX1, double transY1) {
    double x0 = dataset.getXValue(series, item - 1);
    double y0 = dataset.getYValue(series, item - 1);
    double transX0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
    double transY0 = restrictValueToDataArea(rangeAxis.valueToJava2D(getValidYValue(y0), dataArea, plot.getRangeAxisEdge()), plot, dataArea);

    if (Double.isNaN(y0)) {
        transX1 = transX0;
        transY0 = transY1;
    }

    if (transY0 != transY1) {
        addPointToPolygon(transX1, transY0, orientation);
    }

    return transX0;
}

private Shape processCurrentDataPoint(Graphics2D g2, PlotOrientation orientation, int series, int item, double transX1, double transY1, double y1) {
    Shape shape = null;
    if (!Double.isNaN(y1)) {
        addPointToPolygon(transX1, transY1, orientation);
        shape = createShapeForDataPoint(series, item, transX1, transY1, orientation);
        drawShape(g2, shape);
    }
    return shape;
}

private void finalizePolygonIfNeeded(Graphics2D g2, int item, int itemCount, double y1, double transX1, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot, PlotOrientation orientation) {
    if (getPlotArea() && item > 0 && this.pArea != null && (item == (itemCount - 1) || Double.isNaN(y1))) {
        double transYBase = restrictValueToDataArea(rangeAxis.valueToJava2D(getRangeBase(), dataArea, plot.getRangeAxisEdge()), plot, dataArea);
        addPointToPolygon(transX1, transYBase, orientation);
        g2.fill(this.pArea);
        drawOutlineIfNeeded(g2, plot);
        this.pArea = null;
    }
}

private void updateCrosshairAndEntities(XYItemRendererState state, CrosshairState crosshairState, XYDataset dataset, int series, int item, double x1, double y1, double transX1, double transY1, PlotOrientation orientation, Shape shape) {
    if (!Double.isNaN(y1)) {
        updateCrosshairValues(crosshairState, x1, y1, plot.getDomainAxisIndex(domainAxis), plot.getRangeAxisIndex(rangeAxis), transX1, transY1, orientation);
    }
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, shape, dataset, series, item, transX1, transY1);
    }
}

private void addPointToPolygon(double x, double y, PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        this.pArea.addPoint((int) x, (int) y);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        this.pArea.addPoint((int) y, (int) x);
    }
}

private Shape createShapeForDataPoint(int series, int item, double x, double y, PlotOrientation orientation) {
    Shape shape = getItemShape(series, item);
    if (orientation == PlotOrientation.VERTICAL) {
        return ShapeUtilities.createTranslatedShape(shape, x, y);
    } else {
        return ShapeUtilities.createTranslatedShape(shape, y, x);
    }
}

private void drawShape(Graphics2D g2, Shape shape) {
    if (isShapesFilled()) {
        g2.fill(shape);
    } else {
        g2.draw(shape);
    }
}

private void drawOutlineIfNeeded(Graphics2D g2, XYPlot plot) {
    if (isOutline()) {
        g2.setStroke(plot.getOutlineStroke());
        g2.setPaint(plot.getOutlinePaint());
        g2.draw(this.pArea);
    }
}