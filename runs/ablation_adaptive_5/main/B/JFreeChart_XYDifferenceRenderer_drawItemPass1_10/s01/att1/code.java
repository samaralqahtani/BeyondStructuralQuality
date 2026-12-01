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

    double x = dataset.getXValue(series, item);
    double y = dataset.getYValue(series, item);
    double translatedX = domainAxis.valueToJava2D(x, dataArea, domainEdge);
    double translatedY = rangeAxis.valueToJava2D(y, dataArea, rangeEdge);

    Paint itemPaint = getItemPaint(series, item);
    Stroke itemStroke = getItemStroke(series, item);
    graphics.setPaint(itemPaint);
    graphics.setStroke(itemStroke);

    Shape entityArea = null;
    if (getShapesVisible()) {
        Shape itemShape = getItemShape(series, item);
        if (orientation == PlotOrientation.HORIZONTAL) {
            entityArea = ShapeUtilities.createTranslatedShape(
                    itemShape, translatedY, translatedX);
        }
        else {
            entityArea = ShapeUtilities.createTranslatedShape(
                    itemShape, translatedX, translatedY);
        }

        if (entityArea.intersects(dataArea)) {
            graphics.fill(entityArea);
        }
    }

    if (info != null) {
        EntityCollection entities = info.getOwner().getEntityCollection();
        if (entities != null) {
            addEntity(entities, entityArea, dataset, series, item,
                    translatedX, translatedY);
        }
    }

    if (isItemLabelVisible(series, item)) {
        drawItemLabel(graphics, orientation, dataset, series, item,
                translatedX, translatedY, translatedY < 0.0);
    }

    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, x, y, domainAxisIndex,
            rangeAxisIndex, translatedX, translatedY, orientation);

    if (item == 0) {
        return;
    }

    double previousX = domainAxis.valueToJava2D(
            dataset.getXValue(series, item - 1), dataArea, domainEdge);
    double previousY = rangeAxis.valueToJava2D(
            dataset.getYValue(series, item - 1), dataArea, rangeEdge);

    Line2D line;
    if (orientation == PlotOrientation.HORIZONTAL) {
        line = new Line2D.Double(
                translatedY, translatedX, previousY, previousX);
    }
    else {
        line = new Line2D.Double(
                translatedX, translatedY, previousX, previousY);
    }

    if (line.intersects(dataArea)) {
        graphics.draw(line);
    }
}