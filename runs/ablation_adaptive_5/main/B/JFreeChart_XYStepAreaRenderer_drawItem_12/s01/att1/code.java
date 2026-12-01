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

    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));

    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    double plottedY1 = Double.isNaN(y1) ? getRangeBase() : y1;

    double transX1 = domainAxis.valueToJava2D(
            x1, dataArea, plot.getDomainAxisEdge());
    double transY1 = translateRangeValue(
            plottedY1, rangeAxis, plot, dataArea);

    initialiseAreaIfRequired(
            y1, transX1, rangeAxis, plot, dataArea, orientation);

    if (item > 0) {
        double[] translatedPoint = addPreviousStep(
                dataset, series, item, y1, transX1, transY1,
                domainAxis, rangeAxis, plot, dataArea, orientation);
        transX1 = translatedPoint[0];
        transY1 = translatedPoint[1];
    }

    Shape shape = createItemShape(
            g2, series, item, y1, transX1, transY1, orientation);

    if (shouldCloseArea(item, itemCount, y1)) {
        closeAndDrawArea(
                g2, transX1, rangeAxis, plot, dataArea, orientation);
    }

    if (!Double.isNaN(y1)) {
        updateItemCrosshair(
                crosshairState, plot, domainAxis, rangeAxis,
                x1, y1, transX1, transY1, orientation);
    }

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(
                entities, shape, dataset, series, item, transX1, transY1);
    }
}

private double translateRangeValue(double value,
                                   ValueAxis rangeAxis,
                                   XYPlot plot,
                                   Rectangle2D dataArea) {
    double translated = rangeAxis.valueToJava2D(
            value, dataArea, plot.getRangeAxisEdge());
    return restrictValueToDataArea(translated, plot, dataArea);
}

private void initialiseAreaIfRequired(double y,
                                      double transX,
                                      ValueAxis rangeAxis,
                                      XYPlot plot,
                                      Rectangle2D dataArea,
                                      PlotOrientation orientation) {
    if (this.pArea != null || Double.isNaN(y)) {
        return;
    }

    this.pArea = new Polygon();
    double baseY = translateRangeValue(
            getRangeBase(), rangeAxis, plot, dataArea);
    addAreaPoint(this.pArea, transX, baseY, orientation);
}

private double[] addPreviousStep(XYDataset dataset,
                                 int series,
                                 int item,
                                 double y1,
                                 double transX1,
                                 double transY1,
                                 ValueAxis domainAxis,
                                 ValueAxis rangeAxis,
                                 XYPlot plot,
                                 Rectangle2D dataArea,
                                 PlotOrientation orientation) {

    double x0 = dataset.getXValue(series, item - 1);
    double y0 = Double.isNaN(y1)
            ? y1 : dataset.getYValue(series, item - 1);
    double plottedY0 = Double.isNaN(y0) ? getRangeBase() : y0;

    double transX0 = domainAxis.valueToJava2D(
            x0, dataArea, plot.getDomainAxisEdge());
    double transY0 = translateRangeValue(
            plottedY0, rangeAxis, plot, dataArea);

    if (Double.isNaN(y1)) {
        transX1 = transX0;
        transY0 = transY1;
    }

    if (transY0 != transY1) {
        addAreaPoint(this.pArea, transX1, transY0, orientation);
    }

    return new double[] {transX1, transY1};
}

private Shape createItemShape(Graphics2D g2,
                              int series,
                              int item,
                              double y,
                              double transX,
                              double transY,
                              PlotOrientation orientation) {
    if (Double.isNaN(y)) {
        return null;
    }

    addAreaPoint(this.pArea, transX, transY, orientation);

    double shapeX = transX;
    double shapeY = transY;
    if (orientation == PlotOrientation.HORIZONTAL) {
        shapeX = transY;
        shapeY = transX;
    }

    if (!getShapesVisible()) {
        return new Rectangle2D.Double(
                shapeX - 2.0, shapeY - 2.0, 4.0, 4.0);
    }

    Shape shape = ShapeUtilities.createTranslatedShape(
            getItemShape(series, item), shapeX, shapeY);
    if (isShapesFilled()) {
        g2.fill(shape);
    }
    else {
        g2.draw(shape);
    }
    return shape;
}

private boolean shouldCloseArea(int item, int itemCount, double y) {
    return getPlotArea()
            && item > 0
            && this.pArea != null
            && (item == itemCount - 1 || Double.isNaN(y));
}

private void closeAndDrawArea(Graphics2D g2,
                              double transX,
                              ValueAxis rangeAxis,
                              XYPlot plot,
                              Rectangle2D dataArea,
                              PlotOrientation orientation) {
    double baseY = translateRangeValue(
            getRangeBase(), rangeAxis, plot, dataArea);
    addAreaPoint(this.pArea, transX, baseY, orientation);

    g2.fill(this.pArea);
    if (isOutline()) {
        g2.setStroke(plot.getOutlineStroke());
        g2.setPaint(plot.getOutlinePaint());
        g2.draw(this.pArea);
    }
    this.pArea = null;
}

private void addAreaPoint(Polygon area,
                          double transX,
                          double transY,
                          PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        area.addPoint((int) transX, (int) transY);
    }
    else if (orientation == PlotOrientation.HORIZONTAL) {
        area.addPoint((int) transY, (int) transX);
    }
}

private void updateItemCrosshair(CrosshairState crosshairState,
                                 XYPlot plot,
                                 ValueAxis domainAxis,
                                 ValueAxis rangeAxis,
                                 double x,
                                 double y,
                                 double transX,
                                 double transY,
                                 PlotOrientation orientation) {
    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(
            crosshairState, x, y, domainAxisIndex, rangeAxisIndex,
            transX, transY, orientation);
}