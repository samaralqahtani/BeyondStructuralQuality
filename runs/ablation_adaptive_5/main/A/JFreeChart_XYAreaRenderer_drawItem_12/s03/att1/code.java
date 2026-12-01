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

    TransformedPoint current = createPoint(dataset, series, item,
            domainAxis, rangeAxis, dataArea, plot);
    TransformedPoint previous = createPoint(dataset, series,
            Math.max(item - 1, 0), domainAxis, rangeAxis, dataArea, plot);
    TransformedPoint next = createPoint(dataset, series,
            Math.min(item + 1, itemCount - 1),
            domainAxis, rangeAxis, dataArea, plot);

    double transZero = rangeAxis.valueToJava2D(
            0.0, dataArea, plot.getRangeAxisEdge());
    Polygon hotspot = createHotspot(
            previous, current, next, transZero, orientation);

    initializeArea(areaState, item, current, transZero, orientation);
    addPointToArea(areaState.area, current, orientation);

    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));

    drawItemShape(g2, series, item, current, orientation);
    drawItemLine(g2, areaState, item, previous, current, orientation);

    if (getPlotArea() && item > 0 && item == itemCount - 1) {
        completeAndDrawArea(g2, areaState, current, transZero, orientation,
                series, dataArea);
    }

    updateCrosshairValues(crosshairState, current.x, current.y,
            plot.getDomainAxisIndex(domainAxis),
            plot.getRangeAxisIndex(rangeAxis),
            current.transX, current.transY, orientation);

    EntityCollection entities = state.getEntityCollection();
    if (entities != null && hotspot != null) {
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}

private TransformedPoint createPoint(XYDataset dataset, int series, int item,
        ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea,
        XYPlot plot) {

    double x = dataset.getXValue(series, item);
    double y = dataset.getYValue(series, item);
    if (Double.isNaN(y)) {
        y = 0.0;
    }

    double transX = domainAxis.valueToJava2D(
            x, dataArea, plot.getDomainAxisEdge());
    double transY = rangeAxis.valueToJava2D(
            y, dataArea, plot.getRangeAxisEdge());

    return new TransformedPoint(x, y, transX, transY);
}

private Polygon createHotspot(TransformedPoint previous,
        TransformedPoint current, TransformedPoint next, double transZero,
        PlotOrientation orientation) {

    double previousMidX = midpoint(previous.transX, current.transX);
    double previousMidY = midpoint(previous.transY, current.transY);
    double nextMidX = midpoint(current.transX, next.transX);
    double nextMidY = midpoint(current.transY, next.transY);

    Polygon hotspot = new Polygon();
    if (orientation == PlotOrientation.HORIZONTAL) {
        hotspot.addPoint((int) transZero, (int) previousMidX);
        hotspot.addPoint((int) previousMidY, (int) previousMidX);
        hotspot.addPoint((int) current.transY, (int) current.transX);
        hotspot.addPoint((int) nextMidY, (int) nextMidX);
        hotspot.addPoint((int) transZero, (int) nextMidX);
        return hotspot;
    }

    if (orientation == PlotOrientation.VERTICAL) {
        hotspot.addPoint((int) previousMidX, (int) transZero);
        hotspot.addPoint((int) previousMidX, (int) previousMidY);
        hotspot.addPoint((int) current.transX, (int) current.transY);
        hotspot.addPoint((int) nextMidX, (int) nextMidY);
        hotspot.addPoint((int) nextMidX, (int) transZero);
        return hotspot;
    }

    return null;
}

private double midpoint(double first, double second) {
    return (first + second) / 2.0;
}

private void initializeArea(XYAreaRendererState state, int item,
        TransformedPoint point, double transZero,
        PlotOrientation orientation) {

    if (item != 0) {
        return;
    }

    state.area = new Polygon();
    addOrientedPoint(state.area, point.transX, transZero, orientation);
}

private void addPointToArea(Polygon area, TransformedPoint point,
        PlotOrientation orientation) {

    addOrientedPoint(area, point.transX, point.transY, orientation);
}

private void addOrientedPoint(Polygon polygon, double transX, double transY,
        PlotOrientation orientation) {

    if (orientation == PlotOrientation.VERTICAL) {
        polygon.addPoint((int) transX, (int) transY);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        polygon.addPoint((int) transY, (int) transX);
    }
}

private void drawItemShape(Graphics2D g2, int series, int item,
        TransformedPoint point, PlotOrientation orientation) {

    if (!getPlotShapes()) {
        return;
    }

    Shape shape = getItemShape(series, item);
    if (orientation == PlotOrientation.VERTICAL) {
        shape = ShapeUtilities.createTranslatedShape(
                shape, point.transX, point.transY);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(
                shape, point.transY, point.transX);
    }

    g2.draw(shape);
}

private void drawItemLine(Graphics2D g2, XYAreaRendererState state, int item,
        TransformedPoint previous, TransformedPoint current,
        PlotOrientation orientation) {

    if (!getPlotLines() || item == 0) {
        return;
    }

    if (orientation == PlotOrientation.VERTICAL) {
        state.line.setLine(previous.transX, previous.transY,
                current.transX, current.transY);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        state.line.setLine(previous.transY, previous.transX,
                current.transY, current.transX);
    }

    g2.draw(state.line);
}

private void completeAndDrawArea(Graphics2D g2, XYAreaRendererState state,
        TransformedPoint point, double transZero,
        PlotOrientation orientation, int series, Rectangle2D dataArea) {

    addOrientedPoint(state.area, point.transX, transZero, orientation);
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

    if (!isDashed(outlineStroke)) {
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

private boolean isDashed(Stroke stroke) {
    return stroke instanceof BasicStroke
            && ((BasicStroke) stroke).getDashArray() != null;
}

private static final class TransformedPoint {

    private final double x;
    private final double y;
    private final double transX;
    private final double transY;

    private TransformedPoint(double x, double y,
            double transX, double transY) {
        this.x = x;
        this.y = y;
        this.transX = transX;
        this.transY = transY;
    }
}