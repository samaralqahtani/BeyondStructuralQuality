public void drawItem(Graphics2D g2, XYItemRendererState state,
        Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
        ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset,
        int series, int item, CrosshairState crosshairState, int pass) {

    if (!getItemVisible(series, item)) {
        return;
    }

    XYAreaRendererState areaState = (XYAreaRendererState) state;

    // Retrieve data points
    double[] currentPoint = getTransformedPoint(dataset, domainAxis, rangeAxis, dataArea, plot, series, item);
    double[] previousPoint = getTransformedPoint(dataset, domainAxis, rangeAxis, dataArea, plot, series, Math.max(item - 1, 0));
    double[] nextPoint = getTransformedPoint(dataset, domainAxis, rangeAxis, dataArea, plot, series, Math.min(item + 1, dataset.getItemCount(series) - 1));
    double transZero = rangeAxis.valueToJava2D(0.0, dataArea, plot.getRangeAxisEdge());

    // Create hotspot
    Polygon hotspot = createHotspot(plot.getOrientation(), transZero, previousPoint, currentPoint, nextPoint);

    // Initialize area polygon if first item
    if (item == 0) {
        initializeAreaPolygon(areaState, plot, currentPoint, transZero);
    }

    // Add current point to area polygon
    addPointToArea(areaState, plot, currentPoint);

    // Draw shapes and lines
    drawShapesAndLines(g2, plot, series, item, currentPoint, previousPoint);

    // Fill area if last item
    if (getPlotArea() && item > 0 && item == (dataset.getItemCount(series) - 1)) {
        finalizeAreaPolygon(g2, areaState, plot, series, currentPoint, transZero, dataArea);
    }

    // Update crosshair values
    updateCrosshairValues(crosshairState, dataset.getXValue(series, item), dataset.getYValue(series, item),
            plot.getDomainAxisIndex(domainAxis), plot.getRangeAxisIndex(rangeAxis), currentPoint[0], currentPoint[1], plot.getOrientation());

    // Add entity for tooltips
    addEntityToCollection(state, hotspot, dataset, series, item);
}

private double[] getTransformedPoint(XYDataset dataset, ValueAxis domainAxis, ValueAxis rangeAxis,
        Rectangle2D dataArea, XYPlot plot, int series, int item) {
    double x = dataset.getXValue(series, item);
    double y = dataset.getYValue(series, item);
    if (Double.isNaN(y)) {
        y = 0.0;
    }
    double transX = domainAxis.valueToJava2D(x, dataArea, plot.getDomainAxisEdge());
    double transY = rangeAxis.valueToJava2D(y, dataArea, plot.getRangeAxisEdge());
    return new double[]{transX, transY};
}

private Polygon createHotspot(PlotOrientation orientation, double transZero, double[] previousPoint,
        double[] currentPoint, double[] nextPoint) {
    Polygon hotspot = new Polygon();
    if (orientation == PlotOrientation.HORIZONTAL) {
        hotspot.addPoint((int) transZero, (int) ((previousPoint[0] + currentPoint[0]) / 2.0));
        hotspot.addPoint((int) ((previousPoint[1] + currentPoint[1]) / 2.0), (int) ((previousPoint[0] + currentPoint[0]) / 2.0));
        hotspot.addPoint((int) currentPoint[1], (int) currentPoint[0]);
        hotspot.addPoint((int) ((currentPoint[1] + nextPoint[1]) / 2.0), (int) ((currentPoint[0] + nextPoint[0]) / 2.0));
        hotspot.addPoint((int) transZero, (int) ((currentPoint[0] + nextPoint[0]) / 2.0));
    } else {
        hotspot.addPoint((int) ((previousPoint[0] + currentPoint[0]) / 2.0), (int) transZero);
        hotspot.addPoint((int) ((previousPoint[0] + currentPoint[0]) / 2.0), (int) ((previousPoint[1] + currentPoint[1]) / 2.0));
        hotspot.addPoint((int) currentPoint[0], (int) currentPoint[1]);
        hotspot.addPoint((int) ((currentPoint[0] + nextPoint[0]) / 2.0), (int) ((currentPoint[1] + nextPoint[1]) / 2.0));
        hotspot.addPoint((int) ((currentPoint[0] + nextPoint[0]) / 2.0), (int) transZero);
    }
    return hotspot;
}

private void initializeAreaPolygon(XYAreaRendererState areaState, XYPlot plot, double[] currentPoint, double transZero) {
    areaState.area = new Polygon();
    if (plot.getOrientation() == PlotOrientation.VERTICAL) {
        areaState.area.addPoint((int) currentPoint[0], (int) transZero);
    } else {
        areaState.area.addPoint((int) transZero, (int) currentPoint[0]);
    }
}

private void addPointToArea(XYAreaRendererState areaState, XYPlot plot, double[] currentPoint) {
    if (plot.getOrientation() == PlotOrientation.VERTICAL) {
        areaState.area.addPoint((int) currentPoint[0], (int) currentPoint[1]);
    } else {
        areaState.area.addPoint((int) currentPoint[1], (int) currentPoint[0]);
    }
}

private void drawShapesAndLines(Graphics2D g2, XYPlot plot, int series, int item, double[] currentPoint, double[] previousPoint) {
    Paint paint = getItemPaint(series, item);
    Stroke stroke = getItemStroke(series, item);
    g2.setPaint(paint);
    g2.setStroke(stroke);

    if (getPlotShapes()) {
        Shape shape = getItemShape(series, item);
        shape = ShapeUtilities.createTranslatedShape(shape, currentPoint[0], currentPoint[1]);
        g2.draw(shape);
    }

    if (getPlotLines() && item > 0) {
        Line2D line = new Line2D.Double(previousPoint[0], previousPoint[1], currentPoint[0], currentPoint[1]);
        g2.draw(line);
    }
}

private void finalizeAreaPolygon(Graphics2D g2, XYAreaRendererState areaState, XYPlot plot, int series,
        double[] currentPoint, double transZero, Rectangle2D dataArea) {
    if (plot.getOrientation() == PlotOrientation.VERTICAL) {
        areaState.area.addPoint((int) currentPoint[0], (int) transZero);
    } else {
        areaState.area.addPoint((int) transZero, (int) currentPoint[0]);
    }

    g2.fill(areaState.area);

    if (isOutline()) {
        drawAreaOutline(g2, areaState, series, dataArea);
    }
}

private void drawAreaOutline(Graphics2D g2, XYAreaRendererState areaState, int series, Rectangle2D dataArea) {
    Shape area = areaState.area;
    Stroke outlineStroke = lookupSeriesOutlineStroke(series);
    if (outlineStroke instanceof BasicStroke) {
        BasicStroke bs = (BasicStroke) outlineStroke;
        if (bs.getDashArray() != null) {
            Area poly = new Area(areaState.area);
            Area clip = new Area(new Rectangle2D.Double(dataArea.getX() - 5.0, dataArea.getY() - 5.0,
                    dataArea.getWidth() + 10.0, dataArea.getHeight() + 10.0));
            poly.intersect(clip);
            area = poly;
        }
    }
    g2.setStroke(outlineStroke);
    g2.setPaint(lookupSeriesOutlinePaint(series));
    g2.draw(area);
}

private void addEntityToCollection(XYItemRendererState state, Polygon hotspot, XYDataset dataset, int series, int item) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null && hotspot != null) {
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}