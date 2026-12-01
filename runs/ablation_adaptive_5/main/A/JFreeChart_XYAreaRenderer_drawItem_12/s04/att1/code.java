public void drawItem(Graphics2D g2, XYItemRendererState state,
        Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
        ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset,
        int series, int item, CrosshairState crosshairState, int pass) {

    if (!getItemVisible(series, item)) {
        return;
    }

    XYAreaRendererState areaState = (XYAreaRendererState) state;
    PlotOrientation orientation = plot.getOrientation();
    int itemCount = dataset.getItemCount(series);

    int previousItem = Math.max(item - 1, 0);
    int nextItem = Math.min(item + 1, itemCount - 1);

    double x0 = dataset.getXValue(series, previousItem);
    double y0 = normalizeY(dataset.getYValue(series, previousItem));
    double x1 = dataset.getXValue(series, item);
    double y1 = normalizeY(dataset.getYValue(series, item));
    double x2 = dataset.getXValue(series, nextItem);
    double y2 = normalizeY(dataset.getYValue(series, nextItem));

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();

    double transX0 = domainAxis.valueToJava2D(x0, dataArea, domainEdge);
    double transY0 = rangeAxis.valueToJava2D(y0, dataArea, rangeEdge);
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, domainEdge);
    double transY1 = rangeAxis.valueToJava2D(y1, dataArea, rangeEdge);
    double transX2 = domainAxis.valueToJava2D(x2, dataArea, domainEdge);
    double transY2 = rangeAxis.valueToJava2D(y2, dataArea, rangeEdge);
    double transZero = rangeAxis.valueToJava2D(0.0, dataArea, rangeEdge);

    Polygon hotspot = createHotspot(
            orientation,
            transX0, transY0,
            transX1, transY1,
            transX2, transY2,
            transZero);

    updateArea(areaState, orientation, item, transX1, transY1, transZero);
    configureGraphics(g2, series, item);
    drawItemShape(g2, orientation, series, item, transX1, transY1);
    drawItemLine(g2, areaState, orientation, item,
            transX0, transY0, transX1, transY1);

    if (getPlotArea() && item > 0 && item == itemCount - 1) {
        completeAndDrawArea(g2, areaState, orientation, series,
                transX1, transZero, dataArea);
    }

    updateCrosshairValues(
            crosshairState,
            x1,
            y1,
            plot.getDomainAxisIndex(domainAxis),
            plot.getRangeAxisIndex(rangeAxis),
            transX1,
            transY1,
            orientation);

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}

private double normalizeY(double y) {
    return Double.isNaN(y) ? 0.0 : y;
}

private Polygon createHotspot(PlotOrientation orientation,
        double transX0, double transY0,
        double transX1, double transY1,
        double transX2, double transY2,
        double transZero) {

    double leftX = midpoint(transX0, transX1);
    double leftY = midpoint(transY0, transY1);
    double rightX = midpoint(transX1, transX2);
    double rightY = midpoint(transY1, transY2);

    Polygon hotspot = new Polygon();
    if (orientation == PlotOrientation.HORIZONTAL) {
        hotspot.addPoint((int) transZero, (int) leftX);
        hotspot.addPoint((int) leftY, (int) leftX);
        hotspot.addPoint((int) transY1, (int) transX1);
        hotspot.addPoint((int) rightY, (int) rightX);
        hotspot.addPoint((int) transZero, (int) rightX);
    } else {
        hotspot.addPoint((int) leftX, (int) transZero);
        hotspot.addPoint((int) leftX, (int) leftY);
        hotspot.addPoint((int) transX1, (int) transY1);
        hotspot.addPoint((int) rightX, (int) rightY);
        hotspot.addPoint((int) rightX, (int) transZero);
    }
    return hotspot;
}

private double midpoint(double first, double second) {
    return (first + second) / 2.0;
}

private void updateArea(XYAreaRendererState state,
        PlotOrientation orientation, int item,
        double transX, double transY, double transZero) {

    if (item == 0) {
        state.area = new Polygon();
        addOrientedPoint(state.area, orientation, transX, transZero);
    }
    addOrientedPoint(state.area, orientation, transX, transY);
}

private void addOrientedPoint(Polygon polygon, PlotOrientation orientation,
        double transX, double transY) {

    if (orientation == PlotOrientation.VERTICAL) {
        polygon.addPoint((int) transX, (int) transY);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        polygon.addPoint((int) transY, (int) transX);
    }
}

private void configureGraphics(Graphics2D g2, int series, int item) {
    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));
}

private void drawItemShape(Graphics2D g2, PlotOrientation orientation,
        int series, int item, double transX, double transY) {

    if (!getPlotShapes()) {
        return;
    }

    Shape shape = getItemShape(series, item);
    if (orientation == PlotOrientation.VERTICAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, transX, transY);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, transY, transX);
    }
    g2.draw(shape);
}

private void drawItemLine(Graphics2D g2, XYAreaRendererState state,
        PlotOrientation orientation, int item,
        double transX0, double transY0,
        double transX1, double transY1) {

    if (!getPlotLines() || item == 0) {
        return;
    }

    if (orientation == PlotOrientation.VERTICAL) {
        state.line.setLine(transX0, transY0, transX1, transY1);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        state.line.setLine(transY0, transX0, transY1, transX1);
    }
    g2.draw(state.line);
}

private void completeAndDrawArea(Graphics2D g2, XYAreaRendererState state,
        PlotOrientation orientation, int series,
        double transX, double transZero, Rectangle2D dataArea) {

    addOrientedPoint(state.area, orientation, transX, transZero);
    g2.fill(state.area);

    if (!isOutline()) {
        return;
    }

    Stroke outlineStroke = lookupSeriesOutlineStroke(series);
    Shape outline = createAreaOutline(state.area, outlineStroke, dataArea);

    g2.setStroke(outlineStroke);
    g2.setPaint(lookupSeriesOutlinePaint(series));
    g2.draw(outline);
}

private Shape createAreaOutline(Polygon area, Stroke outlineStroke,
        Rectangle2D dataArea) {

    if (!(outlineStroke instanceof BasicStroke)) {
        return area;
    }

    BasicStroke basicStroke = (BasicStroke) outlineStroke;
    if (basicStroke.getDashArray() == null) {
        return area;
    }

    Area clippedArea = new Area(area);
    Area clip = new Area(new Rectangle2D.Double(
            dataArea.getX() - 5.0,
            dataArea.getY() - 5.0,
            dataArea.getWidth() + 10.0,
            dataArea.getHeight() + 10.0));
    clippedArea.intersect(clip);
    return clippedArea;
}