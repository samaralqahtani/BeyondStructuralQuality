public void drawItem(Graphics2D g2, XYItemRendererState state,
                     Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
                     ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset,
                     int series, int item, CrosshairState crosshairState, int pass) {

    if (!getItemVisible(series, item)) {
        return;
    }

    XYAreaRendererState areaState = (XYAreaRendererState) state;

    // Get data points and transformed coordinates
    PointData currentPoint = getPointData(dataset, series, item, domainAxis, rangeAxis, dataArea, plot);
    PointData previousPoint = getPointData(dataset, series, Math.max(item - 1, 0), domainAxis, rangeAxis, dataArea, plot);
    PointData nextPoint = getPointData(dataset, series, Math.min(item + 1, dataset.getItemCount(series) - 1), domainAxis, rangeAxis, dataArea, plot);
    double transZero = rangeAxis.valueToJava2D(0.0, dataArea, plot.getRangeAxisEdge());

    // Create hotspot polygon
    Polygon hotspot = createHotspotPolygon(plot, currentPoint, previousPoint, nextPoint, transZero);

    // Initialize area polygon for the series if this is the first item
    if (item == 0) {
        initializeAreaPolygon(areaState, plot, currentPoint, transZero);
    }

    // Add current point to area polygon
    addPointToArea(areaState, plot, currentPoint);

    // Draw shapes and lines
    drawShapesAndLines(g2, plot, areaState, currentPoint, previousPoint, series, item);

    // Handle area rendering for the last item
    if (shouldRenderArea(item, dataset.getItemCount(series))) {
        renderArea(g2, areaState, plot, currentPoint, transZero, series, dataArea);
    }

    // Update crosshair values
    updateCrosshairValues(crosshairState, currentPoint.x, currentPoint.y,
            plot.getDomainAxisIndex(domainAxis), plot.getRangeAxisIndex(rangeAxis),
            currentPoint.transX, currentPoint.transY, plot.getOrientation());

    // Collect entity and tooltip information
    collectEntityInfo(state, hotspot, dataset, series, item);
}

private PointData getPointData(XYDataset dataset, int series, int item, ValueAxis domainAxis,
                               ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    double x = dataset.getXValue(series, item);
    double y = dataset.getYValue(series, item);
    if (Double.isNaN(y)) {
        y = 0.0;
    }
    double transX = domainAxis.valueToJava2D(x, dataArea, plot.getDomainAxisEdge());
    double transY = rangeAxis.valueToJava2D(y, dataArea, plot.getRangeAxisEdge());
    return new PointData(x, y, transX, transY);
}

private Polygon createHotspotPolygon(XYPlot plot, PointData current, PointData previous,
                                     PointData next, double transZero) {
    Polygon hotspot = new Polygon();
    if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        hotspot.addPoint((int) transZero, (int) ((previous.transX + current.transX) / 2.0));
        hotspot.addPoint((int) ((previous.transY + current.transY) / 2.0), (int) ((previous.transX + current.transX) / 2.0));
        hotspot.addPoint((int) current.transY, (int) current.transX);
        hotspot.addPoint((int) ((current.transY + next.transY) / 2.0), (int) ((current.transX + next.transX) / 2.0));
        hotspot.addPoint((int) transZero, (int) ((current.transX + next.transX) / 2.0));
    } else {
        hotspot.addPoint((int) ((previous.transX + current.transX) / 2.0), (int) transZero);
        hotspot.addPoint((int) ((previous.transX + current.transX) / 2.0), (int) ((previous.transY + current.transY) / 2.0));
        hotspot.addPoint((int) current.transX, (int) current.transY);
        hotspot.addPoint((int) ((current.transX + next.transX) / 2.0), (int) ((current.transY + next.transY) / 2.0));
        hotspot.addPoint((int) ((current.transX + next.transX) / 2.0), (int) transZero);
    }
    return hotspot;
}

private void initializeAreaPolygon(XYAreaRendererState areaState, XYPlot plot, PointData current, double transZero) {
    areaState.area = new Polygon();
    if (plot.getOrientation() == PlotOrientation.VERTICAL) {
        areaState.area.addPoint((int) current.transX, (int) transZero);
    } else {
        areaState.area.addPoint((int) transZero, (int) current.transX);
    }
}

private void addPointToArea(XYAreaRendererState areaState, XYPlot plot, PointData current) {
    if (plot.getOrientation() == PlotOrientation.VERTICAL) {
        areaState.area.addPoint((int) current.transX, (int) current.transY);
    } else {
        areaState.area.addPoint((int) current.transY, (int) current.transX);
    }
}

private void drawShapesAndLines(Graphics2D g2, XYPlot plot, XYAreaRendererState areaState,
                                PointData current, PointData previous, int series, int item) {
    PlotOrientation orientation = plot.getOrientation();
    Paint paint = getItemPaint(series, item);
    Stroke stroke = getItemStroke(series, item);
    g2.setPaint(paint);
    g2.setStroke(stroke);

    if (getPlotShapes()) {
        Shape shape = getItemShape(series, item);
        shape = ShapeUtilities.createTranslatedShape(shape,
                orientation == PlotOrientation.VERTICAL ? current.transX : current.transY,
                orientation == PlotOrientation.VERTICAL ? current.transY : current.transX);
        g2.draw(shape);
    }

    if (getPlotLines() && item > 0) {
        areaState.line.setLine(
                orientation == PlotOrientation.VERTICAL ? previous.transX : previous.transY,
                orientation == PlotOrientation.VERTICAL ? previous.transY : previous.transX,
                orientation == PlotOrientation.VERTICAL ? current.transX : current.transY,
                orientation == PlotOrientation.VERTICAL ? current.transY : current.transX);
        g2.draw(areaState.line);
    }
}

private boolean shouldRenderArea(int item, int itemCount) {
    return getPlotArea() && item > 0 && item == (itemCount - 1);
}

private void renderArea(Graphics2D g2, XYAreaRendererState areaState, XYPlot plot,
                        PointData current, double transZero, int series, Rectangle2D dataArea) {
    if (plot.getOrientation() == PlotOrientation.VERTICAL) {
        areaState.area.addPoint((int) current.transX, (int) transZero);
    } else {
        areaState.area.addPoint((int) transZero, (int) current.transX);
    }

    g2.fill(areaState.area);

    if (isOutline()) {
        Stroke outlineStroke = lookupSeriesOutlineStroke(series);
        Shape area = areaState.area;

        if (outlineStroke instanceof BasicStroke) {
            BasicStroke bs = (BasicStroke) outlineStroke;
            if (bs.getDashArray() != null) {
                Area poly = new Area(areaState.area);
                Area clip = new Area(new Rectangle2D.Double(
                        dataArea.getX() - 5.0, dataArea.getY() - 5.0,
                        dataArea.getWidth() + 10.0, dataArea.getHeight() + 10.0));
                poly.intersect(clip);
                area = poly;
            }
        }

        g2.setStroke(outlineStroke);
        g2.setPaint(lookupSeriesOutlinePaint(series));
        g2.draw(area);
    }
}

private void collectEntityInfo(XYItemRendererState state, Polygon hotspot, XYDataset dataset,
                               int series, int item) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null && hotspot != null) {
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}

private static class PointData {
    double x, y, transX, transY;

    PointData(double x, double y, double transX, double transY) {
        this.x = x;
        this.y = y;
        this.transX = transX;
        this.transY = transY;
    }
}