protected void drawItemPass1(Graphics2D graphics, Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
                             ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, int series, int item,
                             CrosshairState crosshairState) {

    EntityCollection entities = getEntityCollection(info);
    Paint seriesPaint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);
    graphics.setPaint(seriesPaint);
    graphics.setStroke(seriesStroke);

    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge domainAxisLocation = plot.getDomainAxisEdge();
    RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();

    double x0 = dataset.getXValue(series, item);
    double y0 = dataset.getYValue(series, item);
    double x1 = domainAxis.valueToJava2D(x0, dataArea, domainAxisLocation);
    double y1 = rangeAxis.valueToJava2D(y0, dataArea, rangeAxisLocation);

    Shape entityArea = drawShapeIfVisible(graphics, dataArea, series, item, orientation, x1, y1);

    addEntity(entities, entityArea, dataset, series, item, x1, y1);

    drawItemLabelIfVisible(graphics, orientation, dataset, series, item, x1, y1);

    updateCrosshair(crosshairState, plot, domainAxis, rangeAxis, x0, y0, x1, y1, orientation);

    if (item > 0) {
        drawLineBetweenPoints(graphics, dataArea, dataset, series, item, domainAxis, rangeAxis, orientation, x1, y1,
                              domainAxisLocation, rangeAxisLocation);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return (info != null) ? info.getOwner().getEntityCollection() : null;
}

private Shape drawShapeIfVisible(Graphics2D graphics, Rectangle2D dataArea, int series, int item,
                                 PlotOrientation orientation, double x1, double y1) {
    if (!getShapesVisible()) {
        return null;
    }

    Shape shape = getItemShape(series, item);
    shape = (orientation == PlotOrientation.HORIZONTAL)
            ? ShapeUtilities.createTranslatedShape(shape, y1, x1)
            : ShapeUtilities.createTranslatedShape(shape, x1, y1);

    if (shape.intersects(dataArea)) {
        graphics.setPaint(getItemPaint(series, item));
        graphics.fill(shape);
    }
    return shape;
}

private void addEntity(EntityCollection entities, Shape entityArea, XYDataset dataset, int series, int item,
                       double x1, double y1) {
    if (entities == null) {
        return;
    }

    if (entityArea == null) {
        entityArea = new Rectangle2D.Double(x1 - 2, y1 - 2, 4, 4);
    }

    String tooltip = generateTooltip(dataset, series, item);
    String url = generateURL(dataset, series, item);

    XYItemEntity entity = new XYItemEntity(entityArea, dataset, series, item, tooltip, url);
    entities.add(entity);
}

private String generateTooltip(XYDataset dataset, int series, int item) {
    XYToolTipGenerator tooltipGenerator = getToolTipGenerator(series, item);
    return (tooltipGenerator != null) ? tooltipGenerator.generateToolTip(dataset, series, item) : null;
}

private String generateURL(XYDataset dataset, int series, int item) {
    XYURLGenerator urlGenerator = getURLGenerator();
    return (urlGenerator != null) ? urlGenerator.generateURL(dataset, series, item) : null;
}

private void drawItemLabelIfVisible(Graphics2D graphics, PlotOrientation orientation, XYDataset dataset, int series,
                                    int item, double x1, double y1) {
    if (isItemLabelVisible(series, item)) {
        drawItemLabel(graphics, orientation, dataset, series, item, x1, y1, y1 < 0.0);
    }
}

private void updateCrosshair(CrosshairState crosshairState, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis,
                             double x0, double y0, double x1, double y1, PlotOrientation orientation) {
    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, x0, y0, domainAxisIndex, rangeAxisIndex, x1, y1, orientation);
}

private void drawLineBetweenPoints(Graphics2D graphics, Rectangle2D dataArea, XYDataset dataset, int series, int item,
                                   ValueAxis domainAxis, ValueAxis rangeAxis, PlotOrientation orientation, double x1,
                                   double y1, RectangleEdge domainAxisLocation, RectangleEdge rangeAxisLocation) {
    double x2 = domainAxis.valueToJava2D(dataset.getXValue(series, item - 1), dataArea, domainAxisLocation);
    double y2 = rangeAxis.valueToJava2D(dataset.getYValue(series, item - 1), dataArea, rangeAxisLocation);

    Line2D line = (orientation == PlotOrientation.HORIZONTAL)
            ? new Line2D.Double(y1, x1, y2, x2)
            : new Line2D.Double(x1, y1, x2, y2);

    if (line.intersects(dataArea)) {
        graphics.setPaint(getItemPaint(series, item));
        graphics.setStroke(getItemStroke(series, item));
        graphics.draw(line);
    }
}