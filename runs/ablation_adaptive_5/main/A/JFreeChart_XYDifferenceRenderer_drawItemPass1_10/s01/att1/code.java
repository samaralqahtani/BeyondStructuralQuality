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

    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();

    double xValue = dataset.getXValue(series, item);
    double yValue = dataset.getYValue(series, item);
    double translatedX = domainAxis.valueToJava2D(
            xValue, dataArea, domainEdge);
    double translatedY = rangeAxis.valueToJava2D(
            yValue, dataArea, rangeEdge);

    configureGraphics(graphics, series, item);

    Shape entityArea = drawItemShape(
            graphics, dataArea, orientation, series, item,
            translatedX, translatedY);

    addItemEntity(
            info, entityArea, dataset, series, item,
            translatedX, translatedY);

    drawItemLabelIfVisible(
            graphics, orientation, dataset, series, item,
            translatedX, translatedY);

    updateItemCrosshair(
            crosshairState, plot, domainAxis, rangeAxis,
            orientation, xValue, yValue, translatedX, translatedY);

    if (item > 0) {
        drawLineToPreviousItem(
                graphics, dataArea, orientation, domainAxis, rangeAxis,
                domainEdge, rangeEdge, dataset, series, item,
                translatedX, translatedY);
    }
}

private void configureGraphics(Graphics2D graphics, int series, int item) {
    graphics.setPaint(getItemPaint(series, item));
    graphics.setStroke(getItemStroke(series, item));
}

private Shape drawItemShape(Graphics2D graphics,
                            Rectangle2D dataArea,
                            PlotOrientation orientation,
                            int series,
                            int item,
                            double translatedX,
                            double translatedY) {

    if (!getShapesVisible()) {
        return null;
    }

    Shape shape = getItemShape(series, item);
    shape = translateShape(
            shape, orientation, translatedX, translatedY);

    if (shape.intersects(dataArea)) {
        graphics.setPaint(getItemPaint(series, item));
        graphics.fill(shape);
    }

    return shape;
}

private Shape translateShape(Shape shape,
                             PlotOrientation orientation,
                             double translatedX,
                             double translatedY) {

    if (orientation == PlotOrientation.HORIZONTAL) {
        return ShapeUtilities.createTranslatedShape(
                shape, translatedY, translatedX);
    }

    return ShapeUtilities.createTranslatedShape(
            shape, translatedX, translatedY);
}

private void addItemEntity(PlotRenderingInfo info,
                           Shape entityArea,
                           XYDataset dataset,
                           int series,
                           int item,
                           double translatedX,
                           double translatedY) {

    EntityCollection entities = getEntityCollection(info);
    if (entities == null) {
        return;
    }

    Shape area = entityArea;
    if (area == null) {
        area = new Rectangle2D.Double(
                translatedX - 2.0, translatedY - 2.0, 4.0, 4.0);
    }

    entities.add(new XYItemEntity(
            area,
            dataset,
            series,
            item,
            generateToolTip(dataset, series, item),
            generateUrl(dataset, series, item)));
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return info == null ? null : info.getOwner().getEntityCollection();
}

private String generateToolTip(XYDataset dataset, int series, int item) {
    XYToolTipGenerator generator = getToolTipGenerator(series, item);
    return generator == null
            ? null
            : generator.generateToolTip(dataset, series, item);
}

private String generateUrl(XYDataset dataset, int series, int item) {
    XYURLGenerator generator = getURLGenerator();
    return generator == null
            ? null
            : generator.generateURL(dataset, series, item);
}

private void drawItemLabelIfVisible(Graphics2D graphics,
                                    PlotOrientation orientation,
                                    XYDataset dataset,
                                    int series,
                                    int item,
                                    double translatedX,
                                    double translatedY) {

    if (isItemLabelVisible(series, item)) {
        drawItemLabel(
                graphics,
                orientation,
                dataset,
                series,
                item,
                translatedX,
                translatedY,
                translatedY < 0.0);
    }
}

private void updateItemCrosshair(CrosshairState crosshairState,
                                 XYPlot plot,
                                 ValueAxis domainAxis,
                                 ValueAxis rangeAxis,
                                 PlotOrientation orientation,
                                 double xValue,
                                 double yValue,
                                 double translatedX,
                                 double translatedY) {

    updateCrosshairValues(
            crosshairState,
            xValue,
            yValue,
            plot.getDomainAxisIndex(domainAxis),
            plot.getRangeAxisIndex(rangeAxis),
            translatedX,
            translatedY,
            orientation);
}

private void drawLineToPreviousItem(Graphics2D graphics,
                                    Rectangle2D dataArea,
                                    PlotOrientation orientation,
                                    ValueAxis domainAxis,
                                    ValueAxis rangeAxis,
                                    RectangleEdge domainEdge,
                                    RectangleEdge rangeEdge,
                                    XYDataset dataset,
                                    int series,
                                    int item,
                                    double translatedX,
                                    double translatedY) {

    int previousItem = item - 1;
    double previousX = domainAxis.valueToJava2D(
            dataset.getXValue(series, previousItem),
            dataArea,
            domainEdge);
    double previousY = rangeAxis.valueToJava2D(
            dataset.getYValue(series, previousItem),
            dataArea,
            rangeEdge);

    Line2D line = createItemLine(
            orientation, translatedX, translatedY, previousX, previousY);

    if (line != null && line.intersects(dataArea)) {
        configureGraphics(graphics, series, item);
        graphics.draw(line);
    }
}

private Line2D createItemLine(PlotOrientation orientation,
                              double translatedX,
                              double translatedY,
                              double previousX,
                              double previousY) {

    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Line2D.Double(
                translatedY, translatedX, previousY, previousX);
    }

    if (orientation == PlotOrientation.VERTICAL) {
        return new Line2D.Double(
                translatedX, translatedY, previousX, previousY);
    }

    return null;
}