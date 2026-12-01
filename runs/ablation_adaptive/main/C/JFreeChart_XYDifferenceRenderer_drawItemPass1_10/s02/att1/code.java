protected void drawItemPass1(Graphics2D graphics, Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, int series, int item, CrosshairState crosshairState) {
    EntityCollection entities = getEntityCollection(info);
    setGraphicsProperties(graphics, series, item);

    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge domainAxisLocation = plot.getDomainAxisEdge();
    RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();

    double x0 = dataset.getXValue(series, item);
    double y0 = dataset.getYValue(series, item);
    double x1 = domainAxis.valueToJava2D(x0, dataArea, domainAxisLocation);
    double y1 = rangeAxis.valueToJava2D(y0, dataArea, rangeAxisLocation);

    Shape entityArea = drawShapeIfVisible(graphics, series, item, orientation, x1, y1, dataArea);

    if (entities != null) {
        entityArea = addEntity(entities, dataset, series, item, x1, y1, entityArea);
    }

    if (isItemLabelVisible(series, item)) {
        drawItemLabel(graphics, orientation, dataset, series, item, x1, y1, (y1 < 0.0));
    }

    updateCrosshairValues(crosshairState, x0, y0, plot, domainAxis, rangeAxis, x1, y1, orientation);

    if (item != 0) {
        drawLineIfIntersects(graphics, series, item, dataArea, plot, domainAxis, rangeAxis, orientation, x1, y1);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return info != null ? info.getOwner().getEntityCollection() : null;
}

private void setGraphicsProperties(Graphics2D graphics, int series, int item) {
    Paint seriesPaint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);
    graphics.setPaint(seriesPaint);
    graphics.setStroke(seriesStroke);
}

private Shape drawShapeIfVisible(Graphics2D graphics, int series, int item, PlotOrientation orientation, double x1, double y1, Rectangle2D dataArea) {
    Shape entityArea = null;
    if (getShapesVisible()) {
        Shape shape = getItemShape(series, item);
        shape = createTranslatedShape(orientation, shape, x1, y1);
        if (shape.intersects(dataArea)) {
            graphics.setPaint(getItemPaint(series, item));
            graphics.fill(shape);
        }
        entityArea = shape;
    }
    return entityArea;
}

private Shape createTranslatedShape(PlotOrientation orientation, Shape shape, double x1, double y1) {
    return orientation == PlotOrientation.HORIZONTAL ? ShapeUtilities.createTranslatedShape(shape, y1, x1) : ShapeUtilities.createTranslatedShape(shape, x1, y1);
}

private Shape addEntity(EntityCollection entities, XYDataset dataset, int series, int item, double x1, double y1, Shape entityArea) {
    if (entityArea == null) {
        entityArea = new Rectangle2D.Double((x1 - 2), (y1 - 2), 4, 4);
    }
    String tip = null;
    XYToolTipGenerator tipGenerator = getToolTipGenerator(series, item);
    if (tipGenerator != null) {
        tip = tipGenerator.generateToolTip(dataset, series, item);
    }
    String url = null;
    XYURLGenerator urlGenerator = getURLGenerator();
    if (urlGenerator != null) {
        url = urlGenerator.generateURL(dataset, series, item);
    }
    XYItemEntity entity = new XYItemEntity(entityArea, dataset, series, item, tip, url);
    entities.add(entity);
    return entityArea;
}

private void updateCrosshairValues(CrosshairState crosshairState, double x0, double y0, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, double x1, double y1, PlotOrientation orientation) {
    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, x0, y0, domainAxisIndex, rangeAxisIndex, x1, y1, orientation);
}

private void drawLineIfIntersects(Graphics2D graphics, int series, int item, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, PlotOrientation orientation, double x1, double y1) {
    RectangleEdge domainAxisLocation = plot.getDomainAxisEdge();
    RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();
    double x2 = domainAxis.valueToJava2D(dataset.getXValue(series, (item - 1)), dataArea, domainAxisLocation);
    double y2 = rangeAxis.valueToJava2D(dataset.getYValue(series, (item - 1)), dataArea, rangeAxisLocation);

    Line2D line = createLine(orientation, x1, y1, x2, y2);
    if (line != null && line.intersects(dataArea)) {
        graphics.setPaint(getItemPaint(series, item));
        graphics.setStroke(getItemStroke(series, item));
        graphics.draw(line);
    }
}

private Line2D createLine(PlotOrientation orientation, double x1, double y1, double x2, double y2) {
    return orientation == PlotOrientation.HORIZONTAL ? new Line2D.Double(y1, x1, y2, x2) : new Line2D.Double(x1, y1, x2, y2);
}