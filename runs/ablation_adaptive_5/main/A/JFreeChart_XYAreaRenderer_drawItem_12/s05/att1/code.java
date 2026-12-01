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

    ItemPoint current = createItemPoint(dataset, series, item, domainAxis,
            rangeAxis, dataArea, plot);
    ItemPoint previous = createItemPoint(dataset, series,
            Math.max(item - 1, 0), domainAxis, rangeAxis, dataArea, plot);
    ItemPoint next = createItemPoint(dataset, series,
            Math.min(item + 1, itemCount - 1), domainAxis, rangeAxis,
            dataArea, plot);

    double translatedZero = rangeAxis.valueToJava2D(
            0.0, dataArea, plot.getRangeAxisEdge());
    Polygon hotspot = createHotspot(
            previous, current, next, translatedZero, orientation);

    updateAreaPolygon(areaState, current, translatedZero, orientation, item);
    configureGraphics(g2, series, item);
    drawItemShape(g2, current, orientation, series, item);
    drawItemLine(g2, areaState, previous, current, orientation, item);

    if (getPlotArea() && item > 0 && item == itemCount - 1) {
        completeAndDrawArea(g2, areaState, current, translatedZero,
                orientation, dataArea, series);
    }

    updateCrosshairValues(crosshairState, current.x, current.y,
            plot.getDomainAxisIndex(domainAxis),
            plot.getRangeAxisIndex(rangeAxis),
            current.translatedX, current.translatedY, orientation);

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}

private ItemPoint createItemPoint(XYDataset dataset, int series, int item,
        ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea,
        XYPlot plot) {

    double x = dataset.getXValue(series, item);
    double y = dataset.getYValue(series, item);
    if (Double.isNaN(y)) {
        y = 0.0;
    }

    double translatedX = domainAxis.valueToJava2D(
            x, dataArea, plot.getDomainAxisEdge());
    double translatedY = rangeAxis.valueToJava2D(
            y, dataArea, plot.getRangeAxisEdge());

    return new ItemPoint(x, y, translatedX, translatedY);
}

private Polygon createHotspot(ItemPoint previous, ItemPoint current,
        ItemPoint next, double translatedZero,
        PlotOrientation orientation) {

    double leftX = midpoint(previous.translatedX, current.translatedX);
    double leftY = midpoint(previous.translatedY, current.translatedY);
    double rightX = midpoint(current.translatedX, next.translatedX);
    double rightY = midpoint(current.translatedY, next.translatedY);

    Polygon hotspot = new Polygon();
    if (orientation == PlotOrientation.HORIZONTAL) {
        hotspot.addPoint((int) translatedZero, (int) leftX);
        hotspot.addPoint((int) leftY, (int) leftX);
        hotspot.addPoint((int) current.translatedY,
                (int) current.translatedX);
        hotspot.addPoint((int) rightY, (int) rightX);
        hotspot.addPoint((int) translatedZero, (int) rightX);
    } else {
        hotspot.addPoint((int) leftX, (int) translatedZero);
        hotspot.addPoint((int) leftX, (int) leftY);
        hotspot.addPoint((int) current.translatedX,
                (int) current.translatedY);
        hotspot.addPoint((int) rightX, (int) rightY);
        hotspot.addPoint((int) rightX, (int) translatedZero);
    }
    return hotspot;
}

private double midpoint(double first, double second) {
    return (first + second) / 2.0;
}

private void updateAreaPolygon(XYAreaRendererState state, ItemPoint point,
        double translatedZero, PlotOrientation orientation, int item) {

    if (item == 0) {
        state.area = new Polygon();
        addOrientedPoint(state.area, point.translatedX, translatedZero,
                orientation);
    }

    addOrientedPoint(state.area, point.translatedX, point.translatedY,
            orientation);
}

private void addOrientedPoint(Polygon polygon, double translatedX,
        double translatedY, PlotOrientation orientation) {

    if (orientation == PlotOrientation.HORIZONTAL) {
        polygon.addPoint((int) translatedY, (int) translatedX);
    } else {
        polygon.addPoint((int) translatedX, (int) translatedY);
    }
}

private void configureGraphics(Graphics2D g2, int series, int item) {
    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));
}

private void drawItemShape(Graphics2D g2, ItemPoint point,
        PlotOrientation orientation, int series, int item) {

    if (!getPlotShapes()) {
        return;
    }

    Shape shape = getItemShape(series, item);
    if (orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(shape,
                point.translatedY, point.translatedX);
    } else {
        shape = ShapeUtilities.createTranslatedShape(shape,
                point.translatedX, point.translatedY);
    }
    g2.draw(shape);
}

private void drawItemLine(Graphics2D g2, XYAreaRendererState state,
        ItemPoint previous, ItemPoint current, PlotOrientation orientation,
        int item) {

    if (!getPlotLines() || item == 0) {
        return;
    }

    if (orientation == PlotOrientation.HORIZONTAL) {
        state.line.setLine(
                previous.translatedY, previous.translatedX,
                current.translatedY, current.translatedX);
    } else {
        state.line.setLine(
                previous.translatedX, previous.translatedY,
                current.translatedX, current.translatedY);
    }
    g2.draw(state.line);
}

private void completeAndDrawArea(Graphics2D g2, XYAreaRendererState state,
        ItemPoint current, double translatedZero,
        PlotOrientation orientation, Rectangle2D dataArea, int series) {

    addOrientedPoint(state.area, current.translatedX, translatedZero,
            orientation);
    g2.fill(state.area);

    if (!isOutline()) {
        return;
    }

    Stroke outlineStroke = lookupSeriesOutlineStroke(series);
    Shape outline = createOutlineShape(state.area, outlineStroke, dataArea);

    g2.setStroke(outlineStroke);
    g2.setPaint(lookupSeriesOutlinePaint(series));
    g2.draw(outline);
}

private Shape createOutlineShape(Polygon area, Stroke outlineStroke,
        Rectangle2D dataArea) {

    if (!(outlineStroke instanceof BasicStroke)
            || ((BasicStroke) outlineStroke).getDashArray() == null) {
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

private static final class ItemPoint {

    private final double x;
    private final double y;
    private final double translatedX;
    private final double translatedY;

    private ItemPoint(double x, double y, double translatedX,
            double translatedY) {
        this.x = x;
        this.y = y;
        this.translatedX = translatedX;
        this.translatedY = translatedY;
    }
}