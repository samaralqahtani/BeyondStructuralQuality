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

    TransformedPoint current = createPoint(dataset, series, item, domainAxis,
            rangeAxis, dataArea, plot);
    TransformedPoint previous = createPoint(dataset, series,
            Math.max(item - 1, 0), domainAxis, rangeAxis, dataArea, plot);
    TransformedPoint next = createPoint(dataset, series,
            Math.min(item + 1, itemCount - 1), domainAxis, rangeAxis,
            dataArea, plot);

    double transZero = rangeAxis.valueToJava2D(
            0.0, dataArea, plot.getRangeAxisEdge());
    Polygon hotspot = createHotspot(
            previous, current, next, transZero, orientation);

    updateSeriesArea(areaState, current, transZero, orientation, item);

    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));

    drawItemShape(g2, current, orientation, series, item);
    drawItemLine(g2, areaState, previous, current, orientation, item);
    completeSeriesArea(g2, areaState, dataArea, current, transZero,
            orientation, series, item, itemCount);

    updateCrosshairValues(
            crosshairState,
            current.x,
            current.y,
            plot.getDomainAxisIndex(domainAxis),
            plot.getRangeAxisIndex(rangeAxis),
            current.transX,
            current.transY,
            orientation);

    addItemEntity(state, hotspot, dataset, series, item);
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

    double leftX = midpoint(previous.transX, current.transX);
    double rightX = midpoint(current.transX, next.transX);
    double leftY = midpoint(previous.transY, current.transY);
    double rightY = midpoint(current.transY, next.transY);

    Polygon hotspot = new Polygon();
    if (orientation == PlotOrientation.HORIZONTAL) {
        hotspot.addPoint((int) transZero, (int) leftX);
        hotspot.addPoint((int) leftY, (int) leftX);
        hotspot.addPoint((int) current.transY, (int) current.transX);
        hotspot.addPoint((int) rightY, (int) rightX);
        hotspot.addPoint((int) transZero, (int) rightX);
    } else {
        hotspot.addPoint((int) leftX, (int) transZero);
        hotspot.addPoint((int) leftX, (int) leftY);
        hotspot.addPoint((int) current.transX, (int) current.transY);
        hotspot.addPoint((int) rightX, (int) rightY);
        hotspot.addPoint((int) rightX, (int) transZero);
    }
    return hotspot;
}

private double midpoint(double first, double second) {
    return (first + second) / 2.0;
}

private void updateSeriesArea(XYAreaRendererState state,
        TransformedPoint point, double transZero,
        PlotOrientation orientation, int item) {

    if (item == 0) {
        state.area = new Polygon();
        addOrientedPoint(
                state.area, point.transX, transZero, orientation);
    }

    addOrientedPoint(
            state.area, point.transX, point.transY, orientation);
}

private void drawItemShape(Graphics2D g2, TransformedPoint point,
        PlotOrientation orientation, int series, int item) {

    if (!getPlotShapes()) {
        return;
    }

    Shape shape = getItemShape(series, item);
    if (orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(
                shape, point.transY, point.transX);
    } else {
        shape = ShapeUtilities.createTranslatedShape(
                shape, point.transX, point.transY);
    }
    g2.draw(shape);
}

private void drawItemLine(Graphics2D g2, XYAreaRendererState state,
        TransformedPoint previous, TransformedPoint current,
        PlotOrientation orientation, int item) {

    if (!getPlotLines() || item == 0) {
        return;
    }

    if (orientation == PlotOrientation.HORIZONTAL) {
        state.line.setLine(
                previous.transY, previous.transX,
                current.transY, current.transX);
    } else {
        state.line.setLine(
                previous.transX, previous.transY,
                current.transX, current.transY);
    }
    g2.draw(state.line);
}

private void completeSeriesArea(Graphics2D g2, XYAreaRendererState state,
        Rectangle2D dataArea, TransformedPoint point, double transZero,
        PlotOrientation orientation, int series, int item, int itemCount) {

    if (!getPlotArea() || item == 0 || item != itemCount - 1) {
        return;
    }

    addOrientedPoint(state.area, point.transX, transZero, orientation);
    g2.fill(state.area);

    if (isOutline()) {
        drawAreaOutline(g2, state.area, dataArea, series);
    }
}

private void drawAreaOutline(Graphics2D g2, Polygon area,
        Rectangle2D dataArea, int series) {

    Stroke outlineStroke = lookupSeriesOutlineStroke(series);
    Shape outline = createClippedOutline(area, dataArea, outlineStroke);

    g2.setStroke(outlineStroke);
    g2.setPaint(lookupSeriesOutlinePaint(series));
    g2.draw(outline);
}

private Shape createClippedOutline(Polygon area, Rectangle2D dataArea,
        Stroke outlineStroke) {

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

private void addOrientedPoint(Polygon polygon, double transX, double transY,
        PlotOrientation orientation) {

    if (orientation == PlotOrientation.HORIZONTAL) {
        polygon.addPoint((int) transY, (int) transX);
    } else {
        polygon.addPoint((int) transX, (int) transY);
    }
}

private void addItemEntity(XYItemRendererState state, Shape hotspot,
        XYDataset dataset, int series, int item) {

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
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