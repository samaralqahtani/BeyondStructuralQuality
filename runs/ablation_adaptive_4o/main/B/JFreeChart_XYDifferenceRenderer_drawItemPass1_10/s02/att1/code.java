protected void drawItemPass1(Graphics2D graphics, Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
                             ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, int series, int item,
                             CrosshairState crosshairState) {

    EntityCollection entities = (info != null) ? info.getOwner().getEntityCollection() : null;

    setupGraphics(graphics, series, item);

    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();

    double xValue = dataset.getXValue(series, item);
    double yValue = dataset.getYValue(series, item);
    double xJava2D = domainAxis.valueToJava2D(xValue, dataArea, domainEdge);
    double yJava2D = rangeAxis.valueToJava2D(yValue, dataArea, rangeEdge);

    Shape entityArea = drawShapeIfVisible(graphics, dataArea, series, item, orientation, xJava2D, yJava2D);

    addEntity(entities, entityArea, dataset, series, item, xJava2D, yJava2D);

    drawItemLabelIfVisible(graphics, orientation, dataset, series, item, xJava2D, yJava2D);

    updateCrosshair(crosshairState, plot, domainAxis, rangeAxis, xValue, yValue, xJava2D, yJava2D);

    if (item > 0) {
        drawLineBetweenPoints(graphics, dataArea, dataset, series, item, domainAxis, rangeAxis, orientation, xJava2D, yJava2D, domainEdge, rangeEdge);
    }
}

private void setupGraphics(Graphics2D graphics, int series, int item) {
    graphics.setPaint(getItemPaint(series, item));
    graphics.setStroke(getItemStroke(series, item));
}

private Shape drawShapeIfVisible(Graphics2D graphics, Rectangle2D dataArea, int series, int item,
                                 PlotOrientation orientation, double xJava2D, double yJava2D) {
    if (!getShapesVisible()) {
        return null;
    }

    Shape shape = getItemShape(series, item);
    shape = (orientation == PlotOrientation.HORIZONTAL)
            ? ShapeUtilities.createTranslatedShape(shape, yJava2D, xJava2D)
            : ShapeUtilities.createTranslatedShape(shape, xJava2D, yJava2D);

    if (shape.intersects(dataArea)) {
        graphics.fill(shape);
    }
    return shape;
}

private void addEntity(EntityCollection entities, Shape entityArea, XYDataset dataset, int series, int item,
                       double xJava2D, double yJava2D) {
    if (entities == null) {
        return;
    }

    if (entityArea == null) {
        entityArea = new Rectangle2D.Double(xJava2D - 2, yJava2D - 2, 4, 4);
    }

    String tooltip = getToolTip(dataset, series, item);
    String url = getURL(dataset, series, item);

    entities.add(new XYItemEntity(entityArea, dataset, series, item, tooltip, url));
}

private String getToolTip(XYDataset dataset, int series, int item) {
    XYToolTipGenerator generator = getToolTipGenerator(series, item);
    return (generator != null) ? generator.generateToolTip(dataset, series, item) : null;
}

private String getURL(XYDataset dataset, int series, int item) {
    XYURLGenerator generator = getURLGenerator();
    return (generator != null) ? generator.generateURL(dataset, series, item) : null;
}

private void drawItemLabelIfVisible(Graphics2D graphics, PlotOrientation orientation, XYDataset dataset, int series,
                                    int item, double xJava2D, double yJava2D) {
    if (isItemLabelVisible(series, item)) {
        drawItemLabel(graphics, orientation, dataset, series, item, xJava2D, yJava2D, yJava2D < 0.0);
    }
}

private void updateCrosshair(CrosshairState crosshairState, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis,
                             double xValue, double yValue, double xJava2D, double yJava2D) {
    int domainIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, xValue, yValue, domainIndex, rangeIndex, xJava2D, yJava2D, plot.getOrientation());
}

private void drawLineBetweenPoints(Graphics2D graphics, Rectangle2D dataArea, XYDataset dataset, int series, int item,
                                   ValueAxis domainAxis, ValueAxis rangeAxis, PlotOrientation orientation,
                                   double xJava2D, double yJava2D, RectangleEdge domainEdge, RectangleEdge rangeEdge) {
    double prevXJava2D = domainAxis.valueToJava2D(dataset.getXValue(series, item - 1), dataArea, domainEdge);
    double prevYJava2D = rangeAxis.valueToJava2D(dataset.getYValue(series, item - 1), dataArea, rangeEdge);

    Line2D line = (orientation == PlotOrientation.HORIZONTAL)
            ? new Line2D.Double(yJava2D, xJava2D, prevYJava2D, prevXJava2D)
            : new Line2D.Double(xJava2D, yJava2D, prevXJava2D, prevYJava2D);

    if (line.intersects(dataArea)) {
        graphics.draw(line);
    }
}