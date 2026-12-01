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
    double y0 = getAreaYValue(dataset, series, previousItem);
    double x1 = dataset.getXValue(series, item);
    double y1 = getAreaYValue(dataset, series, item);
    double x2 = dataset.getXValue(series, nextItem);
    double y2 = getAreaYValue(dataset, series, nextItem);

    double transX0 = domainAxis.valueToJava2D(
            x0, dataArea, plot.getDomainAxisEdge());
    double transY0 = rangeAxis.valueToJava2D(
            y0, dataArea, plot.getRangeAxisEdge());
    double transX1 = domainAxis.valueToJava2D(
            x1, dataArea, plot.getDomainAxisEdge());
    double transY1 = rangeAxis.valueToJava2D(
            y1, dataArea, plot.getRangeAxisEdge());
    double transX2 = domainAxis.valueToJava2D(
            x2, dataArea, plot.getDomainAxisEdge());
    double transY2 = rangeAxis.valueToJava2D(
            y2, dataArea, plot.getRangeAxisEdge());
    double transZero = rangeAxis.valueToJava2D(
            0.0, dataArea, plot.getRangeAxisEdge());

    Polygon hotspot = createHotspot(
            orientation, transZero,
            transX0, transY0, transX1, transY1, transX2, transY2);

    updateArea(areaState, orientation, item, transZero, transX1, transY1);

    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));

    drawItemShape(g2, orientation, series, item, transX1, transY1);
    drawItemLine(g2, areaState, orientation, item,
            transX0, transY0, transX1, transY1);

    if (getPlotArea() && item > 0 && item == itemCount - 1) {
        completeAndDrawArea(g2, areaState, orientation, series, dataArea,
                transZero, transX1);
    }

    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, x1, y1, domainAxisIndex,
            rangeAxisIndex, transX1, transY1, orientation);

    EntityCollection entities = state.getEntityCollection();
    if (entities != null && hotspot != null) {
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}

private double getAreaYValue(XYDataset dataset, int series, int item) {
    double value = dataset.getYValue(series, item);
    return Double.isNaN(value) ? 0.0 : value;
}

private Polygon createHotspot(PlotOrientation orientation, double transZero,
        double transX0, double transY0, double transX1, double transY1,
        double transX2, double transY2) {

    double leftX = (transX0 + transX1) / 2.0;
    double leftY = (transY0 + transY1) / 2.0;
    double rightX = (transX1 + transX2) / 2.0;
    double rightY = (transY1 + transY2) / 2.0;

    Polygon hotspot = new Polygon();
    if (orientation == PlotOrientation.HORIZONTAL) {
        hotspot.addPoint((int) transZero, (int) leftX);
        hotspot.addPoint((int) leftY, (int) leftX);
        hotspot.addPoint((int) transY1, (int) transX1);
        hotspot.addPoint((int) rightY, (int) rightX);
        hotspot.addPoint((int) transZero, (int) rightX);
    }
    else {
        hotspot.addPoint((int) leftX, (int) transZero);
        hotspot.addPoint((int) leftX, (int) leftY);
        hotspot.addPoint((int) transX1, (int) transY1);
        hotspot.addPoint((int) rightX, (int) rightY);
        hotspot.addPoint((int) rightX, (int) transZero);
    }
    return hotspot;
}

private void updateArea(XYAreaRendererState state,
        PlotOrientation orientation, int item, double transZero,
        double transX, double transY) {

    if (item == 0) {
        state.area = new Polygon();
        addAreaPoint(state.area, orientation, transX, transZero);
    }
    addAreaPoint(state.area, orientation, transX, transY);
}

private void addAreaPoint(Polygon area, PlotOrientation orientation,
        double transX, double transY) {

    if (orientation == PlotOrientation.VERTICAL) {
        area.addPoint((int) transX, (int) transY);
    }
    else if (orientation == PlotOrientation.HORIZONTAL) {
        area.addPoint((int) transY, (int) transX);
    }
}

private void drawItemShape(Graphics2D g2, PlotOrientation orientation,
        int series, int item, double transX, double transY) {

    if (!getPlotShapes()) {
        return;
    }

    Shape shape = getItemShape(series, item);
    if (orientation == PlotOrientation.VERTICAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, transX, transY);
    }
    else if (orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, transY, transX);
    }
    g2.draw(shape);
}

private void drawItemLine(Graphics2D g2, XYAreaRendererState state,
        PlotOrientation orientation, int item, double transX0,
        double transY0, double transX1, double transY1) {

    if (!getPlotLines() || item == 0) {
        return;
    }

    if (orientation == PlotOrientation.VERTICAL) {
        state.line.setLine(transX0, transY0, transX1, transY1);
    }
    else if (orientation == PlotOrientation.HORIZONTAL) {
        state.line.setLine(transY0, transX0, transY1, transX1);
    }
    g2.draw(state.line);
}

private void completeAndDrawArea(Graphics2D g2,
        XYAreaRendererState state, PlotOrientation orientation, int series,
        Rectangle2D dataArea, double transZero, double transX) {

    addAreaPoint(state.area, orientation, transX, transZero);
    g2.fill(state.area);

    if (isOutline()) {
        drawAreaOutline(g2, state.area, series, dataArea);
    }
}

private void drawAreaOutline(Graphics2D g2, Polygon area, int series,
        Rectangle2D dataArea) {

    Stroke outlineStroke = lookupSeriesOutlineStroke(series);
    Shape outline = createClippedOutline(area, outlineStroke, dataArea);

    g2.setStroke(outlineStroke);
    g2.setPaint(lookupSeriesOutlinePaint(series));
    g2.draw(outline);
}

private Shape createClippedOutline(Polygon area, Stroke stroke,
        Rectangle2D dataArea) {

    if (!(stroke instanceof BasicStroke)) {
        return area;
    }

    BasicStroke basicStroke = (BasicStroke) stroke;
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