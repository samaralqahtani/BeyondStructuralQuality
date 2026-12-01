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

    ItemPoint current = createItemPoint(dataset, series, item, dataArea,
            plot, domainAxis, rangeAxis);
    ItemPoint previous = createItemPoint(dataset, series,
            Math.max(item - 1, 0), dataArea, plot, domainAxis, rangeAxis);
    ItemPoint next = createItemPoint(dataset, series,
            Math.min(item + 1, itemCount - 1), dataArea, plot, domainAxis,
            rangeAxis);

    double transZero = rangeAxis.valueToJava2D(0.0, dataArea,
            plot.getRangeAxisEdge());
    Polygon hotspot = createHotspot(previous, current, next, transZero,
            orientation);

    updateArea(areaState, current, transZero, orientation, item);

    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));

    drawItemShape(g2, current, orientation, series, item);
    drawItemLine(g2, areaState, previous, current, orientation, item);

    if (getPlotArea() && item > 0 && item == itemCount - 1) {
        closeArea(areaState.area, current, transZero, orientation);
        g2.fill(areaState.area);

        if (isOutline()) {
            drawAreaOutline(g2, areaState.area, dataArea, series);
        }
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

private ItemPoint createItemPoint(XYDataset dataset, int series, int item,
        Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis,
        ValueAxis rangeAxis) {

    double x = dataset.getXValue(series, item);
    double y = dataset.getYValue(series, item);
    if (Double.isNaN(y)) {
        y = 0.0;
    }

    double transX = domainAxis.valueToJava2D(x, dataArea,
            plot.getDomainAxisEdge());
    double transY = rangeAxis.valueToJava2D(y, dataArea,
            plot.getRangeAxisEdge());

    return new ItemPoint(x, y, transX, transY);
}

private Polygon createHotspot(ItemPoint previous, ItemPoint current,
        ItemPoint next, double transZero, PlotOrientation orientation) {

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
    }
    else if (orientation == PlotOrientation.VERTICAL) {
        hotspot.addPoint((int) previousMidX, (int) transZero);
        hotspot.addPoint((int) previousMidX, (int) previousMidY);
        hotspot.addPoint((int) current.transX, (int) current.transY);
        hotspot.addPoint((int) nextMidX, (int) nextMidY);
        hotspot.addPoint((int) nextMidX, (int) transZero);
    }
    else {
        return null;
    }
    return hotspot;
}

private double midpoint(double first, double second) {
    return (first + second) / 2.0;
}

private void updateArea(XYAreaRendererState state, ItemPoint point,
        double transZero, PlotOrientation orientation, int item) {

    if (item == 0) {
        state.area = new Polygon();
        addAreaPoint(state.area, point.transX, transZero, orientation);
    }
    addAreaPoint(state.area, point.transX, point.transY, orientation);
}

private void closeArea(Polygon area, ItemPoint point, double transZero,
        PlotOrientation orientation) {

    addAreaPoint(area, point.transX, transZero, orientation);
}

private void addAreaPoint(Polygon area, double transX, double transY,
        PlotOrientation orientation) {

    if (orientation == PlotOrientation.VERTICAL) {
        area.addPoint((int) transX, (int) transY);
    }
    else if (orientation == PlotOrientation.HORIZONTAL) {
        area.addPoint((int) transY, (int) transX);
    }
}

private void drawItemShape(Graphics2D g2, ItemPoint point,
        PlotOrientation orientation, int series, int item) {

    if (!getPlotShapes()) {
        return;
    }

    Shape shape = getItemShape(series, item);
    if (orientation == PlotOrientation.VERTICAL) {
        shape = ShapeUtilities.createTranslatedShape(shape,
                point.transX, point.transY);
    }
    else if (orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(shape,
                point.transY, point.transX);
    }
    g2.draw(shape);
}

private void drawItemLine(Graphics2D g2, XYAreaRendererState state,
        ItemPoint previous, ItemPoint current, PlotOrientation orientation,
        int item) {

    if (!getPlotLines() || item == 0) {
        return;
    }

    if (orientation == PlotOrientation.VERTICAL) {
        state.line.setLine(previous.transX, previous.transY,
                current.transX, current.transY);
    }
    else if (orientation == PlotOrientation.HORIZONTAL) {
        state.line.setLine(previous.transY, previous.transX,
                current.transY, current.transX);
    }
    g2.draw(state.line);
}

private void drawAreaOutline(Graphics2D g2, Polygon polygon,
        Rectangle2D dataArea, int series) {

    Stroke outlineStroke = lookupSeriesOutlineStroke(series);
    Shape outline = createClippedOutline(polygon, dataArea, outlineStroke);

    g2.setStroke(outlineStroke);
    g2.setPaint(lookupSeriesOutlinePaint(series));
    g2.draw(outline);
}

private Shape createClippedOutline(Polygon polygon, Rectangle2D dataArea,
        Stroke outlineStroke) {

    if (!(outlineStroke instanceof BasicStroke)) {
        return polygon;
    }

    BasicStroke basicStroke = (BasicStroke) outlineStroke;
    if (basicStroke.getDashArray() == null) {
        return polygon;
    }

    Area outline = new Area(polygon);
    Area clip = new Area(new Rectangle2D.Double(
            dataArea.getX() - 5.0,
            dataArea.getY() - 5.0,
            dataArea.getWidth() + 10.0,
            dataArea.getHeight() + 10.0));
    outline.intersect(clip);
    return outline;
}

private static class ItemPoint {

    private final double x;
    private final double y;
    private final double transX;
    private final double transY;

    ItemPoint(double x, double y, double transX, double transY) {
        this.x = x;
        this.y = y;
        this.transX = transX;
        this.transY = transY;
    }
}