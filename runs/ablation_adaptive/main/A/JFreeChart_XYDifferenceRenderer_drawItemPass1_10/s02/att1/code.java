protected void drawItemPass1(Graphics2D graphics,
                             Rectangle2D dataArea,
                             PlotRenderingInfo info,
                             XYPlot plot,
                             ValueAxis domainAxis,
                             ValueAxis rangeAxis,
                             XYDataset dataset,
                             int series,
                             int item,
                             CrosshairState crosshairState) {

    EntityCollection entities = getEntities(info);
    setGraphicsProperties(graphics, series, item);
    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge domainAxisLocation = plot.getDomainAxisEdge();
    RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();

    double x0 = dataset.getXValue(series, item);
    double y0 = dataset.getYValue(series, item);
    double x1 = domainAxis.valueToJava2D(x0, dataArea, domainAxisLocation);
    double y1 = rangeAxis.valueToJava2D(y0, dataArea, rangeAxisLocation);

    Shape entityArea = getEntityArea(graphics, series, item, orientation, x1, y1, dataArea);
    addEntity(entities, entityArea, dataset, series, item);
    drawItemLabel(graphics, orientation, dataset, series, item, x1, y1);
    updateCrosshairValues(crosshairState, x0, y0, plot, domainAxis, rangeAxis, x1, y1, orientation);
    drawLine(graphics, series, item, plot, domainAxis, rangeAxis, dataArea, orientation, x1, y1);
}

private EntityCollection getEntities(PlotRenderingInfo info) {
    return info != null ? info.getOwner().getEntityCollection() : null;
}

private void setGraphicsProperties(Graphics2D graphics, int series, int item) {
    Paint seriesPaint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);
    graphics.setPaint(seriesPaint);
    graphics.setStroke(seriesStroke);
}

private Shape getEntityArea(Graphics2D graphics, int series, int item, PlotOrientation orientation, double x1, double y1, Rectangle2D dataArea) {
    Shape entityArea = null;
    if (getShapesVisible()) {
        Shape shape = getItemShape(series, item);
        shape = createTranslatedShape(shape, orientation, x1, y1);
        if (shape.intersects(dataArea)) {
            graphics.setPaint(getItemPaint(series, item));
            graphics.fill(shape);
        }
        entityArea = shape;
    }
    return entityArea;
}

private Shape createTranslatedShape(Shape shape, PlotOrientation orientation, double x1, double y1) {
    return orientation == PlotOrientation.HORIZONTAL ?
            ShapeUtilities.createTranslatedShape(shape, y1, x1) :
            ShapeUtilities.createTranslatedShape(shape, x1, y1);
}

private void addEntity(EntityCollection entities, Shape entityArea, XYDataset dataset, int series, int item) {
    if (entities != null) {
        if (entityArea == null) {
            entityArea = new Rectangle2D.Double((x1 - 2), (y1 - 2), 4, 4);
        }
        String tip = getToolTip(dataset, series, item);
        String url = getURL(dataset, series, item);
        XYItemEntity entity = new XYItemEntity(entityArea, dataset, series, item, tip, url);
        entities.add(entity);
    }
}

private String getToolTip(XYDataset dataset, int series, int item) {
    XYToolTipGenerator tipGenerator = getToolTipGenerator(series, item);
    return tipGenerator != null ? tipGenerator.generateToolTip(dataset, series, item) : null;
}

private String getURL(XYDataset dataset, int series, int item) {
    XYURLGenerator urlGenerator = getURLGenerator();
    return urlGenerator != null ? urlGenerator.generateURL(dataset, series, item) : null;
}

private void drawItemLabel(Graphics2D graphics, PlotOrientation orientation, XYDataset dataset, int series, int item, double x1, double y1) {
    if (isItemLabelVisible(series, item)) {
        drawItemLabel(graphics, orientation, dataset, series, item, x1, y1, (y1 < 0.0));
    }
}

private void updateCrosshairValues(CrosshairState crosshairState, double x0, double y0, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, double x1, double y1, PlotOrientation orientation) {
    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, x0, y0, domainAxisIndex, rangeAxisIndex, x1, y1, orientation);
}

private void drawLine(Graphics2D graphics, int series, int item, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, PlotOrientation orientation, double x1, double y1) {
    if (item == 0) {
        return;
    }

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
    return orientation == PlotOrientation.HORIZONTAL ?
            new Line2D.Double(y1, x1, y2, x2) :
            new Line2D.Double(x1, y1, x2, y2);
}