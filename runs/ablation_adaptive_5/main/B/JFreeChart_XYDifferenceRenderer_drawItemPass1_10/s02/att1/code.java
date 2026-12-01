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
    RectangleEdge domainAxisEdge = plot.getDomainAxisEdge();
    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();

    double xValue = dataset.getXValue(series, item);
    double yValue = dataset.getYValue(series, item);
    double translatedX = domainAxis.valueToJava2D(
            xValue, dataArea, domainAxisEdge);
    double translatedY = rangeAxis.valueToJava2D(
            yValue, dataArea, rangeAxisEdge);

    graphics.setPaint(getItemPaint(series, item));
    graphics.setStroke(getItemStroke(series, item));

    Shape entityArea = drawItemShape(
            graphics, dataArea, orientation, series, item,
            translatedX, translatedY);

    addItemEntity(info, entityArea, dataset, series, item,
            translatedX, translatedY);

    if (isItemLabelVisible(series, item)) {
        drawItemLabel(graphics, orientation, dataset, series, item,
                translatedX, translatedY, translatedY < 0.0);
    }

    updateItemCrosshair(plot, domainAxis, rangeAxis, crosshairState,
            xValue, yValue, translatedX, translatedY, orientation);

    if (item == 0) {
        return;
    }

    drawConnectingLine(graphics, dataArea, orientation, domainAxis,
            rangeAxis, domainAxisEdge, rangeAxisEdge, dataset, series,
            item, translatedX, translatedY);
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
    if (orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(
                shape, translatedY, translatedX);
    }
    else {
        shape = ShapeUtilities.createTranslatedShape(
                shape, translatedX, translatedY);
    }

    if (shape.intersects(dataArea)) {
        graphics.fill(shape);
    }
    return shape;
}

private void addItemEntity(PlotRenderingInfo info,
                           Shape entityArea,
                           XYDataset dataset,
                           int series,
                           int item,
                           double translatedX,
                           double translatedY) {

    if (info == null) {
        return;
    }

    EntityCollection entities = info.getOwner().getEntityCollection();
    if (entities == null) {
        return;
    }

    Shape area = entityArea;
    if (area == null) {
        area = new Rectangle2D.Double(
                translatedX - 2.0, translatedY - 2.0, 4.0, 4.0);
    }

    String toolTip = null;
    XYToolTipGenerator toolTipGenerator =
            getToolTipGenerator(series, item);
    if (toolTipGenerator != null) {
        toolTip = toolTipGenerator.generateToolTip(dataset, series, item);
    }

    String url = null;
    XYURLGenerator urlGenerator = getURLGenerator();
    if (urlGenerator != null) {
        url = urlGenerator.generateURL(dataset, series, item);
    }

    entities.add(new XYItemEntity(
            area, dataset, series, item, toolTip, url));
}

private void updateItemCrosshair(XYPlot plot,
                                 ValueAxis domainAxis,
                                 ValueAxis rangeAxis,
                                 CrosshairState crosshairState,
                                 double xValue,
                                 double yValue,
                                 double translatedX,
                                 double translatedY,
                                 PlotOrientation orientation) {

    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, xValue, yValue,
            domainAxisIndex, rangeAxisIndex, translatedX, translatedY,
            orientation);
}

private void drawConnectingLine(Graphics2D graphics,
                                Rectangle2D dataArea,
                                PlotOrientation orientation,
                                ValueAxis domainAxis,
                                ValueAxis rangeAxis,
                                RectangleEdge domainAxisEdge,
                                RectangleEdge rangeAxisEdge,
                                XYDataset dataset,
                                int series,
                                int item,
                                double translatedX,
                                double translatedY) {

    int previousItem = item - 1;
    double previousX = domainAxis.valueToJava2D(
            dataset.getXValue(series, previousItem),
            dataArea, domainAxisEdge);
    double previousY = rangeAxis.valueToJava2D(
            dataset.getYValue(series, previousItem),
            dataArea, rangeAxisEdge);

    Line2D line = createConnectingLine(
            orientation, translatedX, translatedY, previousX, previousY);

    if (line != null && line.intersects(dataArea)) {
        graphics.draw(line);
    }
}

private Line2D createConnectingLine(PlotOrientation orientation,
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