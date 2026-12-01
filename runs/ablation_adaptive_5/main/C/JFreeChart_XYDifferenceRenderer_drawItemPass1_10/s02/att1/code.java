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

    double x = dataset.getXValue(series, item);
    double y = dataset.getYValue(series, item);
    double transX = domainAxis.valueToJava2D(
            x, dataArea, domainAxisEdge);
    double transY = rangeAxis.valueToJava2D(
            y, dataArea, rangeAxisEdge);

    Paint itemPaint = getItemPaint(series, item);
    Stroke itemStroke = getItemStroke(series, item);
    graphics.setPaint(itemPaint);
    graphics.setStroke(itemStroke);

    Shape entityArea = drawItemShape(
            graphics, dataArea, orientation, series, item, transX, transY);

    addItemEntity(
            info, entityArea, dataset, series, item, transX, transY);

    if (isItemLabelVisible(series, item)) {
        drawItemLabel(graphics, orientation, dataset, series, item,
                transX, transY, transY < 0.0);
    }

    updateItemCrosshair(
            crosshairState, plot, domainAxis, rangeAxis, orientation,
            x, y, transX, transY);

    if (item > 0) {
        drawItemLine(
                graphics, dataArea, plot, domainAxis, rangeAxis, dataset,
                series, item, orientation, domainAxisEdge, rangeAxisEdge,
                transX, transY, itemPaint, itemStroke);
    }
}

private Shape drawItemShape(Graphics2D graphics,
                            Rectangle2D dataArea,
                            PlotOrientation orientation,
                            int series,
                            int item,
                            double transX,
                            double transY) {

    if (!getShapesVisible()) {
        return null;
    }

    Shape shape = getItemShape(series, item);
    if (orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, transY, transX);
    }
    else {
        shape = ShapeUtilities.createTranslatedShape(shape, transX, transY);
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
                           double transX,
                           double transY) {

    if (info == null) {
        return;
    }

    EntityCollection entities = info.getOwner().getEntityCollection();
    if (entities == null) {
        return;
    }

    if (entityArea == null) {
        entityArea = new Rectangle2D.Double(
                transX - 2.0, transY - 2.0, 4.0, 4.0);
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
            entityArea, dataset, series, item, toolTip, url));
}

private void updateItemCrosshair(CrosshairState crosshairState,
                                 XYPlot plot,
                                 ValueAxis domainAxis,
                                 ValueAxis rangeAxis,
                                 PlotOrientation orientation,
                                 double x,
                                 double y,
                                 double transX,
                                 double transY) {

    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, x, y, domainAxisIndex,
            rangeAxisIndex, transX, transY, orientation);
}

private void drawItemLine(Graphics2D graphics,
                          Rectangle2D dataArea,
                          XYPlot plot,
                          ValueAxis domainAxis,
                          ValueAxis rangeAxis,
                          XYDataset dataset,
                          int series,
                          int item,
                          PlotOrientation orientation,
                          RectangleEdge domainAxisEdge,
                          RectangleEdge rangeAxisEdge,
                          double transX,
                          double transY,
                          Paint itemPaint,
                          Stroke itemStroke) {

    double previousX = domainAxis.valueToJava2D(
            dataset.getXValue(series, item - 1),
            dataArea, domainAxisEdge);
    double previousY = rangeAxis.valueToJava2D(
            dataset.getYValue(series, item - 1),
            dataArea, rangeAxisEdge);

    Line2D line = createItemLine(
            orientation, transX, transY, previousX, previousY);
    if (line != null && line.intersects(dataArea)) {
        graphics.setPaint(itemPaint);
        graphics.setStroke(itemStroke);
        graphics.draw(line);
    }
}

private Line2D createItemLine(PlotOrientation orientation,
                              double transX,
                              double transY,
                              double previousX,
                              double previousY) {

    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Line2D.Double(
                transY, transX, previousY, previousX);
    }
    if (orientation == PlotOrientation.VERTICAL) {
        return new Line2D.Double(
                transX, transY, previousX, previousY);
    }
    return null;
}