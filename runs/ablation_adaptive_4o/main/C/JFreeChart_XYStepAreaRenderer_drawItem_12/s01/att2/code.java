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

    initializeAreaIfNeeded(y1, transX1, transY1, rangeAxis, dataArea, plot, orientation);

    double transX0 = 0;
    double transY0 = restrictValueToDataArea(rangeAxis.valueToJava2D(getRangeBase(), dataArea, plot.getRangeAxisEdge()), plot, dataArea);

    if (item > 0) {
        transX0 = calculatePreviousPoint(dataset, series, item, domainAxis, rangeAxis, dataArea, plot, orientation, transX1, transY1);
        transY0 = restrictValueToDataArea(rangeAxis.valueToJava2D(getValidYValue(dataset.getYValue(series, item - 1)), dataArea, plot.getRangeAxisEdge()), plot, dataArea);
        handleStepIfNeeded(y1, transX1, transY1, transX0, transY0, orientation);
    }

    Shape shape = drawShapeIfVisible(g2, series, item, transX1, transY1, orientation, y1);

    finalizeAreaIfNeeded(g2, item, itemCount, y1, transX1, rangeAxis, dataArea, plot, orientation);

    updateCrosshair(crosshairState, x1, y1, domainAxis, rangeAxis, transX1, transY1, orientation);

    collectEntity(state, shape, dataset, series, item, transX1, transY1);
}

private void setupGraphics(Graphics2D g2, int series, int item) {
    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));
}

private double getValidYValue(double y) {
    return Double.isNaN(y) ? getRangeBase() : y;
}

private void initializeAreaIfNeeded(double y1, double transX1, double transY1, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot, PlotOrientation orientation) {
    if (this.pArea == null && !Double.isNaN(y1)) {
        this.pArea = new Polygon();
        double transYBase = restrictValueToDataArea(rangeAxis.valueToJava2D(getRangeBase(), dataArea, plot.getRangeAxisEdge()), plot, dataArea);
        addPointToArea(transX1, transYBase, orientation);
    }
}

private double calculatePreviousPoint(XYDataset dataset, int series, int item, ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot, PlotOrientation orientation, double transX1, double transY1) {
    double x0 = dataset.getXValue(series, item - 1);
    double transX0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
    return transX0;
}

private void handleStepIfNeeded(double y1, double transX1, double transY1, double transX0, double transY0, PlotOrientation orientation) {
    if (!Double.isNaN(y1) && transY1 != transY0) {
        addPointToArea(transX1, transY0, orientation);
    }
}

private Shape drawShapeIfVisible(Graphics2D g2, int series, int item, double transX1, double transY1, PlotOrientation orientation, double y1) {
    Shape shape = null;
    if (!Double.isNaN(y1)) {
        addPointToArea(transX1, transY1, orientation);
        if (getShapesVisible()) {
            shape = createTranslatedShape(series, item, transX1, transY1, orientation);
            drawShape(g2, shape);
        }
    }
    return shape;
}

private Shape createTranslatedShape(int series, int item, double transX1, double transY1, PlotOrientation orientation) {
    Shape shape = getItemShape(series, item);
    return orientation == PlotOrientation.VERTICAL
            ? ShapeUtilities.createTranslatedShape(shape, transX1, transY1)
            : ShapeUtilities.createTranslatedShape(shape, transY1, transX1);
}

private void drawShape(Graphics2D g2, Shape shape) {
    if (isShapesFilled()) {
        g2.fill(shape);
    } else {
        g2.draw(shape);
    }
}

private void finalizeAreaIfNeeded(Graphics2D g2, int item, int itemCount, double y1, double transX1, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot, PlotOrientation orientation) {
    if (getPlotArea() && item > 0 && this.pArea != null && (item == itemCount - 1 || Double.isNaN(y1))) {
        double transYBase = restrictValueToDataArea(rangeAxis.valueToJava2D(getRangeBase(), dataArea, plot.getRangeAxisEdge()), plot, dataArea);
        addPointToArea(transX1, transYBase, orientation);
        g2.fill(this.pArea);
        drawOutlineIfNeeded(g2, plot);
        this.pArea = null;
    }
}

private void drawOutlineIfNeeded(Graphics2D g2, XYPlot plot) {
    if (isOutline()) {
        g2.setStroke(plot.getOutlineStroke());
        g2.setPaint(plot.getOutlinePaint());
        g2.draw(this.pArea);
    }
}

private void addPointToArea(double x, double y, PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        this.pArea.addPoint((int) x, (int) y);
    } else {
        this.pArea.addPoint((int) y, (int) x);
    }
}

private void updateCrosshair(CrosshairState crosshairState, double x1, double y1, ValueAxis domainAxis, ValueAxis rangeAxis, double transX1, double transY1, PlotOrientation orientation) {
    if (!Double.isNaN(y1)) {
        int domainAxisIndex = getPlot().getDomainAxisIndex(domainAxis);
        int rangeAxisIndex = getPlot().getRangeAxisIndex(rangeAxis);
        updateCrosshairValues(crosshairState, x1, y1, domainAxisIndex, rangeAxisIndex, transX1, transY1, orientation);
    }
}

private void collectEntity(XYItemRendererState state, Shape shape, XYDataset dataset, int series, int item, double transX1, double transY1) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, shape, dataset, series, item, transX1, transY1);
    }
}