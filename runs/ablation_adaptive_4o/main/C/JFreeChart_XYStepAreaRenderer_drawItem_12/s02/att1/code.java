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
    double transY1 = restrictValueToDataArea(
            rangeAxis.valueToJava2D(Double.isNaN(y1) ? getRangeBase() : y1, dataArea, plot.getRangeAxisEdge()),
            plot, dataArea);

    initializeAreaIfNeeded(transX1, transY1, orientation, rangeAxis, dataArea, plot);

    if (item > 0) {
        handleStepArea(dataset, series, item, x1, y1, transX1, transY1, orientation, domainAxis, rangeAxis, dataArea, plot);
    }

    Shape shape = drawShapeIfNeeded(g2, series, item, transX1, transY1, orientation, y1);

    finalizeAreaIfNeeded(g2, item, itemCount, transX1, transY1, orientation, rangeAxis, dataArea, plot);

    updateCrosshairIfNeeded(crosshairState, x1, y1, transX1, transY1, plot, domainAxis, rangeAxis, orientation);

    collectEntityInfo(state, shape, dataset, series, item, transX1, transY1);
}

private void setupGraphics(Graphics2D g2, int series, int item) {
    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));
}

private void initializeAreaIfNeeded(double transX1, double transY1, PlotOrientation orientation,
                                    ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    if (this.pArea == null && !Double.isNaN(transY1)) {
        this.pArea = new Polygon();
        double transYBase = restrictValueToDataArea(
                rangeAxis.valueToJava2D(getRangeBase(), dataArea, plot.getRangeAxisEdge()), plot, dataArea);

        if (orientation == PlotOrientation.VERTICAL) {
            this.pArea.addPoint((int) transX1, (int) transYBase);
        } else {
            this.pArea.addPoint((int) transYBase, (int) transX1);
        }
    }
}

private void handleStepArea(XYDataset dataset, int series, int item, double x1, double y1,
                            double transX1, double transY1, PlotOrientation orientation,
                            ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    double x0 = dataset.getXValue(series, item - 1);
    double y0 = dataset.getYValue(series, item - 1);
    double transX0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
    double transY0 = restrictValueToDataArea(
            rangeAxis.valueToJava2D(Double.isNaN(y0) ? getRangeBase() : y0, dataArea, plot.getRangeAxisEdge()),
            plot, dataArea);

    if (Double.isNaN(y1)) {
        transX1 = transX0;
        transY0 = transY1;
    }

    if (transY0 != transY1) {
        addPointToArea(transX1, transY0, orientation);
    }
}

private void addPointToArea(double x, double y, PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        this.pArea.addPoint((int) x, (int) y);
    } else {
        this.pArea.addPoint((int) y, (int) x);
    }
}

private Shape drawShapeIfNeeded(Graphics2D g2, int series, int item, double transX1, double transY1,
                                PlotOrientation orientation, double y1) {
    Shape shape = null;
    if (!Double.isNaN(y1)) {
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

private Shape createTranslatedShape(Shape shape, double x, double y, PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        return ShapeUtilities.createTranslatedShape(shape, x, y);
    } else {
        return ShapeUtilities.createTranslatedShape(shape, y, x);
    }
}

private void finalizeAreaIfNeeded(Graphics2D g2, int item, int itemCount, double transX1, double transY1,
                                  PlotOrientation orientation, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    if (getPlotArea() && item > 0 && this.pArea != null && (item == itemCount - 1 || Double.isNaN(transY1))) {
        double transYBase = restrictValueToDataArea(
                rangeAxis.valueToJava2D(getRangeBase(), dataArea, plot.getRangeAxisEdge()), plot, dataArea);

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

private void updateCrosshairIfNeeded(CrosshairState crosshairState, double x1, double y1,
                                     double transX1, double transY1, XYPlot plot,
                                     ValueAxis domainAxis, ValueAxis rangeAxis, PlotOrientation orientation) {
    if (!Double.isNaN(y1)) {
        int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
        int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
        updateCrosshairValues(crosshairState, x1, y1, domainAxisIndex, rangeAxisIndex, transX1, transY1, orientation);
    }
}

private void collectEntityInfo(XYItemRendererState state, Shape shape, XYDataset dataset,
                               int series, int item, double transX1, double transY1) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, shape, dataset, series, item, transX1, transY1);
    }
}