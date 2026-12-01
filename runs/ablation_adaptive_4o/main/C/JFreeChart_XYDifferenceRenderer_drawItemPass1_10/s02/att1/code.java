protected void drawItemPass1(Graphics2D graphics, Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
                             ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, int series, int item,
                             CrosshairState crosshairState) {

    EntityCollection entities = (info != null) ? info.getOwner().getEntityCollection() : null;

    setupGraphics(graphics, series, item);

    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge domainAxisLocation = plot.getDomainAxisEdge();
    RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();

    double xValue = dataset.getXValue(series, item);
    double yValue = dataset.getYValue(series, item);
    double xJava2D = domainAxis.valueToJava2D(xValue, dataArea, domainAxisLocation);
    double yJava2D = rangeAxis.valueToJava2D(yValue, dataArea, rangeAxisLocation);

    Shape entityArea = drawShapeIfVisible(graphics, dataArea, orientation, series, item, xJava2D, yJava2D);

    addEntityIfRequired(entities, dataset, series, item, entityArea, xJava2D, yJava2D);

    drawItemLabelIfVisible(graphics, orientation, dataset, series, item, xJava2D, yJava2D);

    updateCrosshair(crosshairState, plot, domainAxis, rangeAxis, xValue, yValue, xJava2D, yJava2D);

    if (item > 0) {
        drawLineBetweenPoints(graphics, dataArea, orientation, domainAxis, rangeAxis, dataset, series, item, xJava2D, yJava2D, domainAxisLocation, rangeAxisLocation);
    }
}

private void setupGraphics(Graphics2D graphics, int series, int item) {
    Paint seriesPaint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);
    graphics.setPaint(seriesPaint);
    graphics.setStroke(seriesStroke);
}

private Shape drawShapeIfVisible(Graphics2D graphics, Rectangle2D dataArea, PlotOrientation orientation, int series, int item, double xJava2D, double yJava2D) {
    if (!getShapesVisible()) {
        return null;
    }

    Shape shape = getItemShape(series, item);
    shape = (orientation == PlotOrientation.HORIZONTAL) ?
            ShapeUtilities.createTranslatedShape(shape, yJava2D, xJava2D) :
            ShapeUtilities.createTranslatedShape(shape, xJava2D, yJava2D);

    if (shape.intersects(dataArea)) {
        graphics.setPaint(getItemPaint(series, item));
        graphics.fill(shape);
    }
    return shape;
}

private void addEntityIfRequired(EntityCollection entities, XYDataset dataset, int series, int item, Shape entityArea, double xJava2D, double yJava2D) {
    if (entities == null) {
        return;
    }

    if (entityArea == null) {
        entityArea = new Rectangle2D.Double(xJava2D - 2, yJava2D - 2, 4, 4);
    }

    String tooltip = null;
    XYToolTipGenerator tooltipGenerator = getToolTipGenerator(series, item);
    if (tooltipGenerator != null) {
        tooltip = tooltipGenerator.generateToolTip(dataset, series, item);
    }

    String url = null;
    XYURLGenerator urlGenerator = getURLGenerator();
    if (urlGenerator != null) {
        url = urlGenerator.generateURL(dataset, series, item);
    }

    XYItemEntity entity = new XYItemEntity(entityArea, dataset, series, item, tooltip, url);
    entities.add(entity);
}

private void drawItemLabelIfVisible(Graphics2D graphics, PlotOrientation orientation, XYDataset dataset, int series, int item, double xJava2D, double yJava2D) {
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

private void drawLineBetweenPoints(Graphics2D graphics, Rectangle2D dataArea, PlotOrientation orientation,
                                   ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, int series, int item,
                                   double xJava2D, double yJava2D, RectangleEdge domainAxisLocation, RectangleEdge rangeAxisLocation) {
    double prevXJava2D = domainAxis.valueToJava2D(dataset.getXValue(series, item - 1), dataArea, domainAxisLocation);
    double prevYJava2D = rangeAxis.valueToJava2D(dataset.getYValue(series, item - 1), dataArea, rangeAxisLocation);

    Line2D line = (orientation == PlotOrientation.HORIZONTAL) ?
            new Line2D.Double(yJava2D, xJava2D, prevYJava2D, prevXJava2D) :
            new Line2D.Double(xJava2D, yJava2D, prevXJava2D, prevYJava2D);

    if (line.intersects(dataArea)) {
        graphics.setPaint(getItemPaint(series, item));
        graphics.setStroke(getItemStroke(series, item));
        graphics.draw(line);
    }
}