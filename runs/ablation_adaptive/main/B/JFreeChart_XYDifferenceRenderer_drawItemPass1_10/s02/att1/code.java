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
    setGraphicsAttributes(graphics, series, item);

    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge domainAxisLocation = plot.getDomainAxisEdge();
    RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();

    double x0 = dataset.getXValue(series, item);
    double y0 = dataset.getYValue(series, item);
    double x1 = domainAxis.valueToJava2D(x0, dataArea, domainAxisLocation);
    double y1 = rangeAxis.valueToJava2D(y0, dataArea, rangeAxisLocation);

    Shape entityArea = drawShapeIfVisible(graphics, dataArea, series, item, orientation, x1, y1);
    addEntity(entities, dataset, series, item, entityArea);
    drawItemLabelIfVisible(graphics, dataset, series, item, orientation, x1, y1);

    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, x0, y0, domainAxisIndex, rangeAxisIndex, x1, y1, orientation);

    if (item == 0) {
        return;
    }

    drawLineIfIntersects(graphics, dataArea, series, item, orientation, dataset, domainAxis, rangeAxis, x1, y1);
}

private EntityCollection getEntities(PlotRenderingInfo info) {
    return info != null ? info.getOwner().getEntityCollection() : null;
}

private void setGraphicsAttributes(Graphics2D graphics, int series, int item) {
    graphics.setPaint(getItemPaint(series, item));
    graphics.setStroke(getItemStroke(series, item));
}

private Shape drawShapeIfVisible(Graphics2D graphics, Rectangle2D dataArea, int series, int item, PlotOrientation orientation, double x1, double y1) {
    Shape entityArea = null;
    if (getShapesVisible()) {
        Shape shape = getItemShape(series, item);
        shape = orientation == PlotOrientation.HORIZONTAL ? ShapeUtilities.createTranslatedShape(shape, y1, x1) : ShapeUtilities.createTranslatedShape(shape, x1, y1);
        if (shape.intersects(dataArea)) {
            graphics.fill(shape);
        }
        entityArea = shape;
    }
    return entityArea;
}

private void addEntity(EntityCollection entities, XYDataset dataset, int series, int item, Shape entityArea) {
    if (entities != null) {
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
    }
}

private void drawItemLabelIfVisible(Graphics2D graphics, XYDataset dataset, int series, int item, PlotOrientation orientation, double x1, double y1) {
    if (isItemLabelVisible(series, item)) {
        drawItemLabel(graphics, orientation, dataset, series, item, x1, y1, (y1 < 0.0));
    }
}

private void drawLineIfIntersects(Graphics2D graphics, Rectangle2D dataArea, int series, int item, PlotOrientation orientation, XYDataset dataset, ValueAxis domainAxis, ValueAxis rangeAxis, double x1, double y1) {
    double x2 = domainAxis.valueToJava2D(dataset.getXValue(series, (item - 1)), dataArea, domainAxisLocation);
    double y2 = rangeAxis.valueToJava2D(dataset.getYValue(series, (item - 1)), dataArea, rangeAxisLocation);

    Line2D line = null;
    if (orientation == PlotOrientation.HORIZONTAL) {
        line = new Line2D.Double(y1, x1, y2, x2);
    } else if (orientation == PlotOrientation.VERTICAL) {
        line = new Line2D.Double(x1, y1, x2, y2);
    }

    if (line != null && line.intersects(dataArea)) {
        graphics.draw(line);
    }
}