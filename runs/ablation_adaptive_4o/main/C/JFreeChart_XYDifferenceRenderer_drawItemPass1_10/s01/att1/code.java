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

    addEntity(entities, dataset, series, item, entityArea, xJava2D, yJava2D);

    drawItemLabelIfVisible(graphics, orientation, dataset, series, item, xJava2D, yJava2D);

    updateCrosshair(crosshairState, plot, domainAxis, rangeAxis, xValue, yValue, xJava2D, yJava2D);

    if (item > 0) {
        drawLineBetweenItems(graphics, dataArea, dataset, series, item, domainAxis, rangeAxis, domainEdge, rangeEdge, orientation, xJava2D, yJava2D);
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
    shape = translateShape(shape, orientation, xJava2D, yJava2D);

    if (shape.intersects(dataArea)) {
        graphics.setPaint(getItemPaint(series, item));
        graphics.fill(shape);
    }

    return shape;
}

private Shape translateShape(Shape shape, PlotOrientation orientation, double xJava2D, double yJava2D) {
    return (orientation == PlotOrientation.HORIZONTAL)
            ? ShapeUtilities.createTranslatedShape(shape, yJava2D, xJava2D)
            : ShapeUtilities.createTranslatedShape(shape, xJava2D, yJava2D);
}

private void addEntity(EntityCollection entities, XYDataset dataset, int series, int item, Shape entityArea,
                       double xJava2D, double yJava2D) {
    if (entities == null) {
        return;
    }

    if (entityArea == null) {
        entityArea = new Rectangle2D.Double(xJava2D - 2, yJava2D - 2, 4, 4);
    }

    String tooltip = generateToolTip(dataset, series, item);
    String url = generateURL(dataset, series, item);

    entities.add(new XYItemEntity(entityArea, dataset, series, item, tooltip, url));
}

private String generateToolTip(XYDataset dataset, int series, int item) {
    XYToolTipGenerator generator = getToolTipGenerator(series, item);
    return (generator != null) ? generator.generateToolTip(dataset, series, item) : null;
}

private String generateURL(XYDataset dataset, int series, int item) {
    XYURLGenerator generator = getURLGenerator();
    return (generator != null) ? generator.generateURL(dataset, series, item) : null;
}

private void drawItemLabelIfVisible(Graphics2D graphics, PlotOrientation orientation, XYDataset dataset,
                                    int series, int item, double xJava2D, double yJava2D) {
    if (isItemLabelVisible(series, item)) {
        drawItemLabel(graphics, orientation, dataset, series, item, xJava2D, yJava2D, yJava2D < 0.0);
    }
}

private void updateCrosshair(CrosshairState crosshairState, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis,
                             double xValue, double yValue, double xJava2D, double yJava2D) {
    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, xValue, yValue, domainAxisIndex, rangeAxisIndex, xJava2D, yJava2D, plot.getOrientation());
}

private void drawLineBetweenItems(Graphics2D graphics, Rectangle2D dataArea, XYDataset dataset, int series, int item,
                                  ValueAxis domainAxis, ValueAxis rangeAxis, RectangleEdge domainEdge,
                                  RectangleEdge rangeEdge, PlotOrientation orientation, double xJava2D, double yJava2D) {
    double prevXJava2D = domainAxis.valueToJava2D(dataset.getXValue(series, item - 1), dataArea, domainEdge);
    double prevYJava2D = rangeAxis.valueToJava2D(dataset.getYValue(series, item - 1), dataArea, rangeEdge);

    Line2D line = createLine(orientation, xJava2D, yJava2D, prevXJava2D, prevYJava2D);

    if (line != null && line.intersects(dataArea)) {
        graphics.setPaint(getItemPaint(series, item));
        graphics.setStroke(getItemStroke(series, item));
        graphics.draw(line);
    }
}

private Line2D createLine(PlotOrientation orientation, double x1, double y1, double x2, double y2) {
    return (orientation == PlotOrientation.HORIZONTAL)
            ? new Line2D.Double(y1, x1, y2, x2)
            : new Line2D.Double(x1, y1, x2, y2);
}