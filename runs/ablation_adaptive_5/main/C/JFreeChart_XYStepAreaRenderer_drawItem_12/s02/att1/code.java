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
            plottedY1, rangeAxis, dataArea, plot);

    if (this.pArea == null && !Double.isNaN(y1)) {
        this.pArea = new Polygon();
        addAreaPoint(orientation, transX1,
                translateRangeValue(getRangeBase(), rangeAxis,
                        dataArea, plot));
    }

    if (item > 0) {
        double x0 = dataset.getXValue(series, item - 1);
        double y0 = Double.isNaN(y1)
                ? y1 : dataset.getYValue(series, item - 1);
        double plottedY0 = Double.isNaN(y0) ? getRangeBase() : y0;

        double transX0 = domainAxis.valueToJava2D(
                x0, dataArea, plot.getDomainAxisEdge());
        double transY0 = translateRangeValue(
                plottedY0, rangeAxis, dataArea, plot);

        if (Double.isNaN(y1)) {
            transX1 = transX0;
            transY0 = transY1;
        }

        if (transY0 != transY1) {
            addAreaPoint(orientation, transX1, transY0);
        }
    }

    Shape shape = null;
    if (!Double.isNaN(y1)) {
        addAreaPoint(orientation, transX1, transY1);
        shape = createAndDrawItemShape(
                g2, orientation, series, item, transX1, transY1);
    }

    if (shouldCloseArea(item, itemCount, y1)) {
        closeArea(g2, plot, orientation, rangeAxis, dataArea, transX1);
    }

    if (!Double.isNaN(y1)) {
        updateCrosshairValues(
                crosshairState,
                x1,
                y1,
                plot.getDomainAxisIndex(domainAxis),
                plot.getRangeAxisIndex(rangeAxis),
                transX1,
                transY1,
                orientation);
    }

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, shape, dataset, series, item, transX1, transY1);
    }
}

private double translateRangeValue(double value,
                                   ValueAxis rangeAxis,
                                   Rectangle2D dataArea,
                                   XYPlot plot) {
    double translated = rangeAxis.valueToJava2D(
            value, dataArea, plot.getRangeAxisEdge());
    return restrictValueToDataArea(translated, plot, dataArea);
}

private void addAreaPoint(PlotOrientation orientation,
                          double translatedX,
                          double translatedY) {
    if (orientation == PlotOrientation.VERTICAL) {
        this.pArea.addPoint((int) translatedX, (int) translatedY);
    }
    else if (orientation == PlotOrientation.HORIZONTAL) {
        this.pArea.addPoint((int) translatedY, (int) translatedX);
    }
}

private Shape createAndDrawItemShape(Graphics2D g2,
                                     PlotOrientation orientation,
                                     int series,
                                     int item,
                                     double translatedX,
                                     double translatedY) {
    double shapeX = translatedX;
    double shapeY = translatedY;

    if (orientation == PlotOrientation.HORIZONTAL) {
        shapeX = translatedY;
        shapeY = translatedX;
    }

    if (!getShapesVisible()) {
        return new Rectangle2D.Double(
                shapeX - 2.0, shapeY - 2.0, 4.0, 4.0);
    }

    Shape shape = getItemShape(series, item);
    if (orientation == PlotOrientation.VERTICAL
            || orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, shapeX, shapeY);
    }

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

private void closeArea(Graphics2D g2,
                       XYPlot plot,
                       PlotOrientation orientation,
                       ValueAxis rangeAxis,
                       Rectangle2D dataArea,
                       double translatedX) {
    double translatedBase = translateRangeValue(
            getRangeBase(), rangeAxis, dataArea, plot);
    addAreaPoint(orientation, translatedX, translatedBase);

    g2.fill(this.pArea);

    if (isOutline()) {
        g2.setStroke(plot.getOutlineStroke());
        g2.setPaint(plot.getOutlinePaint());
        g2.draw(this.pArea);
    }

    this.pArea = null;
}