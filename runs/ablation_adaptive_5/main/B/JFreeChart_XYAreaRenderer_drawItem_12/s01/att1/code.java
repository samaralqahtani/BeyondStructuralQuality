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
    double y0 = getYValue(dataset, series, previousItem);
    double x1 = dataset.getXValue(series, item);
    double y1 = getYValue(dataset, series, item);
    double x2 = dataset.getXValue(series, nextItem);
    double y2 = getYValue(dataset, series, nextItem);

    double transX0 = transformDomainValue(
            domainAxis, dataArea, plot, x0);
    double transY0 = transformRangeValue(
            rangeAxis, dataArea, plot, y0);
    double transX1 = transformDomainValue(
            domainAxis, dataArea, plot, x1);
    double transY1 = transformRangeValue(
            rangeAxis, dataArea, plot, y1);
    double transX2 = transformDomainValue(
            domainAxis, dataArea, plot, x2);
    double transY2 = transformRangeValue(
            rangeAxis, dataArea, plot, y2);
    double transZero = transformRangeValue(
            rangeAxis, dataArea, plot, 0.0);

    Polygon hotspot = createHotspot(orientation, transZero,
            transX0, transY0, transX1, transY1, transX2, transY2);

    updateArea(areaState, orientation, item, transZero,
            transX1, transY1);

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
    if (entities != null) {
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}

private double getYValue(XYDataset dataset, int series, int item) {
    double value = dataset.getYValue(series, item);
    if (Double.isNaN(value)) {
        return 0.0;
    }
    return value;
}

private double transformDomainValue(ValueAxis axis, Rectangle2D dataArea,
        XYPlot plot, double value) {
    return axis.valueToJava2D(value, dataArea, plot.getDomainAxisEdge());
}

private double transformRangeValue(ValueAxis axis, Rectangle2D dataArea,
        XYPlot plot, double value) {
    return axis.valueToJava2D(value, dataArea, plot.getRangeAxisEdge());
}

private Polygon createHotspot(PlotOrientation orientation, double zero,
        double x0, double y0, double x1, double y1,
        double x2, double y2) {

    double leftX = (x0 + x1) / 2.0;
    double leftY = (y0 + y1) / 2.0;
    double rightX = (x1 + x2) / 2.0;
    double rightY = (y1 + y2) / 2.0;

    Polygon hotspot = new Polygon();
    addPoint(hotspot, orientation, leftX, zero);
    addPoint(hotspot, orientation, leftX, leftY);
    addPoint(hotspot, orientation, x1, y1);
    addPoint(hotspot, orientation, rightX, rightY);
    addPoint(hotspot, orientation, rightX, zero);
    return hotspot;
}

private void updateArea(XYAreaRendererState state,
        PlotOrientation orientation, int item, double zero,
        double x, double y) {

    if (item == 0) {
        state.area = new Polygon();
        addPoint(state.area, orientation, x, zero);
    }
    addPoint(state.area, orientation, x, y);
}

private void addPoint(Polygon polygon, PlotOrientation orientation,
        double domain, double range) {

    if (orientation == PlotOrientation.HORIZONTAL) {
        polygon.addPoint((int) range, (int) domain);
    }
    else {
        polygon.addPoint((int) domain, (int) range);
    }
}

private void drawItemShape(Graphics2D g2, PlotOrientation orientation,
        int series, int item, double x, double y) {

    if (!getPlotShapes()) {
        return;
    }

    Shape shape = getItemShape(series, item);
    if (orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, y, x);
    }
    else {
        shape = ShapeUtilities.createTranslatedShape(shape, x, y);
    }
    g2.draw(shape);
}

private void drawItemLine(Graphics2D g2, XYAreaRendererState state,
        PlotOrientation orientation, int item, double x0, double y0,
        double x1, double y1) {

    if (!getPlotLines() || item == 0) {
        return;
    }

    if (orientation == PlotOrientation.HORIZONTAL) {
        state.line.setLine(y0, x0, y1, x1);
    }
    else {
        state.line.setLine(x0, y0, x1, y1);
    }
    g2.draw(state.line);
}

private void completeAndDrawArea(Graphics2D g2,
        XYAreaRendererState state, PlotOrientation orientation,
        int series, Rectangle2D dataArea, double zero, double x) {

    addPoint(state.area, orientation, x, zero);
    g2.fill(state.area);

    if (isOutline()) {
        drawAreaOutline(g2, state.area, series, dataArea);
    }
}

private void drawAreaOutline(Graphics2D g2, Shape area, int series,
        Rectangle2D dataArea) {

    Stroke outlineStroke = lookupSeriesOutlineStroke(series);
    Shape outlineArea = clipDashedOutline(area, outlineStroke, dataArea);

    g2.setStroke(outlineStroke);
    g2.setPaint(lookupSeriesOutlinePaint(series));
    g2.draw(outlineArea);
}

private Shape clipDashedOutline(Shape area, Stroke stroke,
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