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
    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);

    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));

    double transX1 = domainAxis.valueToJava2D(
            x1, dataArea, plot.getDomainAxisEdge());
    double transY1 = transformRangeValue(
            Double.isNaN(y1) ? getRangeBase() : y1,
            rangeAxis, dataArea, plot);

    startAreaIfNecessary(
            y1, transX1, rangeAxis, dataArea, plot, orientation);

    transX1 = addPreviousStep(
            dataset, series, item, y1, transX1, transY1,
            domainAxis, rangeAxis, dataArea, plot, orientation);

    Shape shape = createAndDrawItemShape(
            g2, series, item, y1, transX1, transY1, orientation);

    completeAreaIfNecessary(
            g2, dataset.getItemCount(series), item, y1,
            transX1, rangeAxis, dataArea, plot, orientation);

    updateItemCrosshair(
            crosshairState, plot, domainAxis, rangeAxis, orientation,
            x1, y1, transX1, transY1);

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, shape, dataset, series, item, transX1, transY1);
    }
}

private double transformRangeValue(double value,
                                   ValueAxis rangeAxis,
                                   Rectangle2D dataArea,
                                   XYPlot plot) {
    double transformed = rangeAxis.valueToJava2D(
            value, dataArea, plot.getRangeAxisEdge());
    return restrictValueToDataArea(transformed, plot, dataArea);
}

private void startAreaIfNecessary(double y,
                                  double transX,
                                  ValueAxis rangeAxis,
                                  Rectangle2D dataArea,
                                  XYPlot plot,
                                  PlotOrientation orientation) {
    if (this.pArea != null || Double.isNaN(y)) {
        return;
    }

    this.pArea = new Polygon();
    double baseY = transformRangeValue(
            getRangeBase(), rangeAxis, dataArea, plot);
    addAreaPoint(this.pArea, transX, baseY, orientation);
}

private double addPreviousStep(XYDataset dataset,
                               int series,
                               int item,
                               double currentY,
                               double currentTransX,
                               double currentTransY,
                               ValueAxis domainAxis,
                               ValueAxis rangeAxis,
                               Rectangle2D dataArea,
                               XYPlot plot,
                               PlotOrientation orientation) {
    if (item <= 0) {
        return currentTransX;
    }

    double previousX = dataset.getXValue(series, item - 1);
    double previousY = Double.isNaN(currentY)
            ? currentY : dataset.getYValue(series, item - 1);

    double previousTransX = domainAxis.valueToJava2D(
            previousX, dataArea, plot.getDomainAxisEdge());
    double previousTransY = transformRangeValue(
            Double.isNaN(previousY) ? getRangeBase() : previousY,
            rangeAxis, dataArea, plot);

    if (Double.isNaN(currentY)) {
        currentTransX = previousTransX;
        previousTransY = currentTransY;
    }

    if (previousTransY != currentTransY) {
        addAreaPoint(
                this.pArea, currentTransX, previousTransY, orientation);
    }

    return currentTransX;
}

private Shape createAndDrawItemShape(Graphics2D g2,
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

    if (!getShapesVisible()) {
        return createEntityArea(transX, transY, orientation);
    }

    Shape shape = getItemShape(series, item);
    shape = translateShape(shape, transX, transY, orientation);

    if (isShapesFilled()) {
        g2.fill(shape);
    }
    else {
        g2.draw(shape);
    }
    return shape;
}

private Shape translateShape(Shape shape,
                             double transX,
                             double transY,
                             PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        return ShapeUtilities.createTranslatedShape(shape, transX, transY);
    }
    if (orientation == PlotOrientation.HORIZONTAL) {
        return ShapeUtilities.createTranslatedShape(shape, transY, transX);
    }
    return shape;
}

private Shape createEntityArea(double transX,
                               double transY,
                               PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                transY - 2.0, transX - 2.0, 4.0, 4.0);
    }
    return new Rectangle2D.Double(
            transX - 2.0, transY - 2.0, 4.0, 4.0);
}

private void completeAreaIfNecessary(Graphics2D g2,
                                     int itemCount,
                                     int item,
                                     double y,
                                     double transX,
                                     ValueAxis rangeAxis,
                                     Rectangle2D dataArea,
                                     XYPlot plot,
                                     PlotOrientation orientation) {
    if (!getPlotArea()
            || item <= 0
            || this.pArea == null
            || (item != itemCount - 1 && !Double.isNaN(y))) {
        return;
    }

    double baseY = transformRangeValue(
            getRangeBase(), rangeAxis, dataArea, plot);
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
    if (area == null) {
        return;
    }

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
                                 PlotOrientation orientation,
                                 double x,
                                 double y,
                                 double transX,
                                 double transY) {
    if (Double.isNaN(y)) {
        return;
    }

    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(
            crosshairState, x, y, domainAxisIndex, rangeAxisIndex,
            transX, transY, orientation);
}