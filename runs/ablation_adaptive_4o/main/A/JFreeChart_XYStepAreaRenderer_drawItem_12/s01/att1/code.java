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
    double transY1 = rangeAxis.valueToJava2D(getValidYValue(y1), dataArea, plot.getRangeAxisEdge());
    transY1 = restrictValueToDataArea(transY1, plot, dataArea);

    initializeAreaIfNeeded(series, item, orientation, transX1, transY1, rangeAxis, dataArea, plot);

    double transX0 = 0;
    double transY0 = restrictValueToDataArea(getRangeBase(), plot, dataArea);

    if (item > 0) {
        transX0 = handlePreviousDataPoint(dataset, series, item, domainAxis, rangeAxis, dataArea, plot, orientation, transX1, transY1);
    }

    Shape shape = handleCurrentDataPoint(g2, series, item, orientation, transX1, transY1);

    finalizeAreaIfNeeded(g2, item, itemCount, y1, orientation, transX1, rangeAxis, dataArea, plot);

    updateCrosshairIfNeeded(crosshairState, plot, domainAxis, rangeAxis, x1, y1, transX1, transY1, orientation);

    collectEntityInfo(state, shape, dataset, series, item, transX1, transY1);
}

private void setupGraphics(Graphics2D g2, int series, int item) {
    Paint paint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);
    g2.setPaint(paint);
    g2.setStroke(seriesStroke);
}

private double getValidYValue(double y) {
    return Double.isNaN(y) ? getRangeBase() : y;
}

private void initializeAreaIfNeeded(int series, int item, PlotOrientation orientation, double transX1, double transY1, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    if (this.pArea == null && !Double.isNaN(transY1)) {
        this.pArea = new Polygon();
        double transYBase = rangeAxis.valueToJava2D(getRangeBase(), dataArea, plot.getRangeAxisEdge());
        transYBase = restrictValueToDataArea(transYBase, plot, dataArea);
        addPointToArea(orientation, transX1, transYBase);
    }
}

private double handlePreviousDataPoint(XYDataset dataset, int series, int item, ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot, PlotOrientation orientation, double transX1, double transY1) {
    double x0 = dataset.getXValue(series, item - 1);
    double y0 = dataset.getYValue(series, item - 1);
    double transX0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
    double transY0 = rangeAxis.valueToJava2D(getValidYValue(y0), dataArea, plot.getRangeAxisEdge());
    transY0 = restrictValueToDataArea(transY0, plot, dataArea);

    if (Double.isNaN(y0)) {
        transX1 = transX0;
        transY0 = transY1;
    }

    if (transY0 != transY1) {
        addPointToArea(orientation, transX1, transY0);
    }

    return transX0;
}

private Shape handleCurrentDataPoint(Graphics2D g2, int series, int item, PlotOrientation orientation, double transX1, double transY1) {
    Shape shape = null;
    if (!Double.isNaN(transY1)) {
        addPointToArea(orientation, transX1, transY1);

        if (getShapesVisible()) {
            shape = createTranslatedShape(series, item, orientation, transX1, transY1);
            drawShape(g2, shape);
        } else {
            shape = createDefaultShape(orientation, transX1, transY1);
        }
    }
    return shape;
}

private void finalizeAreaIfNeeded(Graphics2D g2, int item, int itemCount, double y1, PlotOrientation orientation, double transX1, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    if (getPlotArea() && item > 0 && this.pArea != null && (item == (itemCount - 1) || Double.isNaN(y1))) {
        double transYBase = rangeAxis.valueToJava2D(getRangeBase(), dataArea, plot.getRangeAxisEdge());
        transYBase = restrictValueToDataArea(transYBase, plot, dataArea);
        addPointToArea(orientation, transX1, transYBase);
        g2.fill(this.pArea);

        if (isOutline()) {
            g2.setStroke(plot.getOutlineStroke());
            g2.setPaint(plot.getOutlinePaint());
            g2.draw(this.pArea);
        }

        this.pArea = null;
    }
}

private void updateCrosshairIfNeeded(CrosshairState crosshairState, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, double x1, double y1, double transX1, double transY1, PlotOrientation orientation) {
    if (!Double.isNaN(y1)) {
        int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
        int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
        updateCrosshairValues(crosshairState, x1, y1, domainAxisIndex, rangeAxisIndex, transX1, transY1, orientation);
    }
}

private void collectEntityInfo(XYItemRendererState state, Shape shape, XYDataset dataset, int series, int item, double transX1, double transY1) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, shape, dataset, series, item, transX1, transY1);
    }
}

private void addPointToArea(PlotOrientation orientation, double x, double y) {
    if (orientation == PlotOrientation.VERTICAL) {
        this.pArea.addPoint((int) x, (int) y);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        this.pArea.addPoint((int) y, (int) x);
    }
}

private Shape createTranslatedShape(int series, int item, PlotOrientation orientation, double transX1, double transY1) {
    Shape shape = getItemShape(series, item);
    if (orientation == PlotOrientation.VERTICAL) {
        return ShapeUtilities.createTranslatedShape(shape, transX1, transY1);
    } else {
        return ShapeUtilities.createTranslatedShape(shape, transY1, transX1);
    }
}

private void drawShape(Graphics2D g2, Shape shape) {
    if (isShapesFilled()) {
        g2.fill(shape);
    } else {
        g2.draw(shape);
    }
}

private Shape createDefaultShape(PlotOrientation orientation, double transX1, double transY1) {
    if (orientation == PlotOrientation.VERTICAL) {
        return new Rectangle2D.Double(transX1 - 2, transY1 - 2, 4.0, 4.0);
    } else {
        return new Rectangle2D.Double(transY1 - 2, transX1 - 2, 4.0, 4.0);
    }
}