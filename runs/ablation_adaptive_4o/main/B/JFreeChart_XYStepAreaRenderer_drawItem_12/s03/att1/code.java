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

    initializeAreaIfNeeded(transX1, transY1, orientation, rangeAxis, dataArea, plot);

    double transX0 = 0, transY0 = restrictValueToDataArea(rangeAxis.valueToJava2D(getRangeBase(), dataArea, plot.getRangeAxisEdge()), plot, dataArea);

    if (item > 0) {
        transX0 = handlePreviousPoint(dataset, series, item, domainAxis, rangeAxis, dataArea, plot, orientation, transX1, transY1);
    }

    Shape shape = drawShapeIfNeeded(g2, orientation, series, item, transX1, transY1);

    handleAreaFilling(g2, item, itemCount, transX1, transY1, orientation, rangeAxis, dataArea, plot);

    updateCrosshair(crosshairState, x1, y1, plot, domainAxis, rangeAxis, transX1, transY1, orientation);

    collectEntity(state, shape, dataset, series, item, transX1, transY1);
}

private void setupGraphics(Graphics2D g2, int series, int item) {
    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));
}

private double getValidYValue(double y) {
    return Double.isNaN(y) ? getRangeBase() : y;
}

private void initializeAreaIfNeeded(double transX1, double transY1, PlotOrientation orientation, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    if (this.pArea == null) {
        this.pArea = new Polygon();
        double transYBase = restrictValueToDataArea(rangeAxis.valueToJava2D(getRangeBase(), dataArea, plot.getRangeAxisEdge()), plot, dataArea);
        addPointToArea(transX1, transYBase, orientation);
    }
}

private double handlePreviousPoint(XYDataset dataset, int series, int item, ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot, PlotOrientation orientation, double transX1, double transY1) {
    double x0 = dataset.getXValue(series, item - 1);
    double y0 = dataset.getYValue(series, item - 1);
    double transX0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
    double transY0 = restrictValueToDataArea(rangeAxis.valueToJava2D(getValidYValue(y0), dataArea, plot.getRangeAxisEdge()), plot, dataArea);

    if (Double.isNaN(y0)) {
        transX1 = transX0;
        transY0 = transY1;
    }

    if (transY0 != transY1) {
        addPointToArea(transX1, transY0, orientation);
    }

    return transX0;
}

private Shape drawShapeIfNeeded(Graphics2D g2, PlotOrientation orientation, int series, int item, double transX1, double transY1) {
    Shape shape = null;
    if (!Double.isNaN(transY1)) {
        addPointToArea(transX1, transY1, orientation);

        if (getShapesVisible()) {
            shape = createTranslatedShape(getItemShape(series, item), transX1, transY1, orientation);
            if (isShapesFilled()) {
                g2.fill(shape);
            } else {
                g2.draw(shape);
            }
        }
    }
    return shape;
}

private void handleAreaFilling(Graphics2D g2, int item, int itemCount, double transX1, double transY1, PlotOrientation orientation, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    if (getPlotArea() && item > 0 && this.pArea != null && (item == (itemCount - 1) || Double.isNaN(transY1))) {
        double transYBase = restrictValueToDataArea(rangeAxis.valueToJava2D(getRangeBase(), dataArea, plot.getRangeAxisEdge()), plot, dataArea);
        addPointToArea(transX1, transYBase, orientation);

        g2.fill(this.pArea);

        if (isOutline()) {
            g2.setStroke(plot.getOutlineStroke());
            g2.setPaint(plot.getOutlinePaint());
            g2.draw(this.pArea);
        }

        this.pArea = null;
    }
}

private void updateCrosshair(CrosshairState crosshairState, double x1, double y1, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, double transX1, double transY1, PlotOrientation orientation) {
    if (!Double.isNaN(y1)) {
        int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
        int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
        updateCrosshairValues(crosshairState, x1, y1, domainAxisIndex, rangeAxisIndex, transX1, transY1, orientation);
    }
}

private void collectEntity(XYItemRendererState state, Shape shape, XYDataset dataset, int series, int item, double transX1, double transY1) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, shape, dataset, series, item, transX1, transY1);
    }
}

private void addPointToArea(double x, double y, PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        this.pArea.addPoint((int) x, (int) y);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        this.pArea.addPoint((int) y, (int) x);
    }
}

private Shape createTranslatedShape(Shape shape, double x, double y, PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        return ShapeUtilities.createTranslatedShape(shape, x, y);
    } else {
        return ShapeUtilities.createTranslatedShape(shape, y, x);
    }
}