private static final class AreaPoint {

    private final double x;
    private final double y;
    private final double translatedX;
    private final double translatedY;

    private AreaPoint(double x, double y, double translatedX,
                      double translatedY) {
        this.x = x;
        this.y = y;
        this.translatedX = translatedX;
        this.translatedY = translatedY;
    }
}

private AreaPoint createAreaPoint(XYDataset dataset, int series, int item,
                                  ValueAxis domainAxis, ValueAxis rangeAxis,
                                  Rectangle2D dataArea, XYPlot plot) {
    double x = dataset.getXValue(series, item);
    double y = dataset.getYValue(series, item);
    if (Double.isNaN(y)) {
        y = 0.0;
    }

    double translatedX = domainAxis.valueToJava2D(
            x, dataArea, plot.getDomainAxisEdge());
    double translatedY = rangeAxis.valueToJava2D(
            y, dataArea, plot.getRangeAxisEdge());

    return new AreaPoint(x, y, translatedX, translatedY);
}

private Polygon createHotspot(AreaPoint previous, AreaPoint current,
                              AreaPoint next, double translatedZero,
                              PlotOrientation orientation) {
    Polygon hotspot = new Polygon();

    double previousMidX
            = (previous.translatedX + current.translatedX) / 2.0;
    double previousMidY
            = (previous.translatedY + current.translatedY) / 2.0;
    double nextMidX = (current.translatedX + next.translatedX) / 2.0;
    double nextMidY = (current.translatedY + next.translatedY) / 2.0;

    if (orientation == PlotOrientation.HORIZONTAL) {
        hotspot.addPoint((int) translatedZero, (int) previousMidX);
        hotspot.addPoint((int) previousMidY, (int) previousMidX);
        hotspot.addPoint((int) current.translatedY,
                (int) current.translatedX);
        hotspot.addPoint((int) nextMidY, (int) nextMidX);
        hotspot.addPoint((int) translatedZero, (int) nextMidX);
    }
    else {
        hotspot.addPoint((int) previousMidX, (int) translatedZero);
        hotspot.addPoint((int) previousMidX, (int) previousMidY);
        hotspot.addPoint((int) current.translatedX,
                (int) current.translatedY);
        hotspot.addPoint((int) nextMidX, (int) nextMidY);
        hotspot.addPoint((int) nextMidX, (int) translatedZero);
    }

    return hotspot;
}

private void initialiseArea(XYAreaRendererState state, AreaPoint point,
                            double translatedZero,
                            PlotOrientation orientation) {
    state.area = new Polygon();
    if (orientation == PlotOrientation.VERTICAL) {
        state.area.addPoint((int) point.translatedX, (int) translatedZero);
    }
    else if (orientation == PlotOrientation.HORIZONTAL) {
        state.area.addPoint((int) translatedZero, (int) point.translatedX);
    }
}

private void addPointToArea(XYAreaRendererState state, AreaPoint point,
                            PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        state.area.addPoint(
                (int) point.translatedX, (int) point.translatedY);
    }
    else if (orientation == PlotOrientation.HORIZONTAL) {
        state.area.addPoint(
                (int) point.translatedY, (int) point.translatedX);
    }
}

private void drawItemShape(Graphics2D g2, int series, int item,
                           AreaPoint point, PlotOrientation orientation) {
    Shape shape = getItemShape(series, item);
    if (orientation == PlotOrientation.VERTICAL) {
        shape = ShapeUtilities.createTranslatedShape(
                shape, point.translatedX, point.translatedY);
    }
    else if (orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(
                shape, point.translatedY, point.translatedX);
    }
    g2.draw(shape);
}

private void drawItemLine(Graphics2D g2, XYAreaRendererState state,
                          AreaPoint previous, AreaPoint current,
                          PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        state.line.setLine(
                previous.translatedX, previous.translatedY,
                current.translatedX, current.translatedY);
    }
    else if (orientation == PlotOrientation.HORIZONTAL) {
        state.line.setLine(
                previous.translatedY, previous.translatedX,
                current.translatedY, current.translatedX);
    }
    g2.draw(state.line);
}

private void closeArea(XYAreaRendererState state, AreaPoint point,
                       double translatedZero,
                       PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        state.area.addPoint((int) point.translatedX, (int) translatedZero);
    }
    else if (orientation == PlotOrientation.HORIZONTAL) {
        state.area.addPoint((int) translatedZero, (int) point.translatedX);
    }
}

private void drawAreaOutline(Graphics2D g2, XYAreaRendererState state,
                             Rectangle2D dataArea, int series) {
    Stroke outlineStroke = lookupSeriesOutlineStroke(series);
    Shape outline = state.area;

    if (outlineStroke instanceof BasicStroke) {
        BasicStroke basicStroke = (BasicStroke) outlineStroke;
        if (basicStroke.getDashArray() != null) {
            Area clippedArea = new Area(state.area);
            Area clip = new Area(new Rectangle2D.Double(
                    dataArea.getX() - 5.0,
                    dataArea.getY() - 5.0,
                    dataArea.getWidth() + 10.0,
                    dataArea.getHeight() + 10.0));
            clippedArea.intersect(clip);
            outline = clippedArea;
        }
    }

    g2.setStroke(outlineStroke);
    g2.setPaint(lookupSeriesOutlinePaint(series));
    g2.draw(outline);
}

public void drawItem(Graphics2D g2, XYItemRendererState state,
                     Rectangle2D dataArea, PlotRenderingInfo info,
                     XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis,
                     XYDataset dataset, int series, int item,
                     CrosshairState crosshairState, int pass) {

    if (!getItemVisible(series, item)) {
        return;
    }

    XYAreaRendererState areaState = (XYAreaRendererState) state;
    PlotOrientation orientation = plot.getOrientation();
    int itemCount = dataset.getItemCount(series);

    AreaPoint current = createAreaPoint(
            dataset, series, item, domainAxis, rangeAxis, dataArea, plot);
    AreaPoint previous = createAreaPoint(
            dataset, series, Math.max(item - 1, 0),
            domainAxis, rangeAxis, dataArea, plot);
    AreaPoint next = createAreaPoint(
            dataset, series, Math.min(item + 1, itemCount - 1),
            domainAxis, rangeAxis, dataArea, plot);

    double translatedZero = rangeAxis.valueToJava2D(
            0.0, dataArea, plot.getRangeAxisEdge());
    Polygon hotspot = createHotspot(
            previous, current, next, translatedZero, orientation);

    if (item == 0) {
        initialiseArea(areaState, current, translatedZero, orientation);
    }
    addPointToArea(areaState, current, orientation);

    Paint paint = getItemPaint(series, item);
    Stroke stroke = getItemStroke(series, item);
    g2.setPaint(paint);
    g2.setStroke(stroke);

    if (getPlotShapes()) {
        drawItemShape(g2, series, item, current, orientation);
    }

    if (getPlotLines() && item > 0) {
        drawItemLine(g2, areaState, previous, current, orientation);
    }

    if (getPlotArea() && item > 0 && item == itemCount - 1) {
        closeArea(areaState, current, translatedZero, orientation);
        g2.fill(areaState.area);

        if (isOutline()) {
            drawAreaOutline(g2, areaState, dataArea, series);
        }
    }

    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(
            crosshairState, current.x, current.y,
            domainAxisIndex, rangeAxisIndex,
            current.translatedX, current.translatedY, orientation);

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}