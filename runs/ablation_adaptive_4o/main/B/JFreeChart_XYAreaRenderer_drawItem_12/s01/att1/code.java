public void drawItem(Graphics2D g2, XYItemRendererState state,
                     Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
                     ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset,
                     int series, int item, CrosshairState crosshairState, int pass) {

    if (!getItemVisible(series, item)) {
        return;
    }

    XYAreaRendererState areaState = (XYAreaRendererState) state;

    // Retrieve data points
    double x1 = dataset.getXValue(series, item);
    double y1 = sanitizeYValue(dataset.getYValue(series, item));
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, plot.getDomainAxisEdge());
    double transY1 = rangeAxis.valueToJava2D(y1, dataArea, plot.getRangeAxisEdge());

    // Retrieve surrounding points for hotspot calculation
    int itemCount = dataset.getItemCount(series);
    Point2D prevPoint = getTransformedPoint(dataset, Math.max(item - 1, 0), domainAxis, rangeAxis, dataArea, plot);
    Point2D nextPoint = getTransformedPoint(dataset, Math.min(item + 1, itemCount - 1), domainAxis, rangeAxis, dataArea, plot);

    double transZero = rangeAxis.valueToJava2D(0.0, dataArea, plot.getRangeAxisEdge());
    Polygon hotspot = createHotspot(plot.getOrientation(), prevPoint, new Point2D.Double(transX1, transY1), nextPoint, transZero);

    // Initialize area for the series if this is the first item
    if (item == 0) {
        initializeArea(areaState, plot, transX1, transZero);
    }

    // Add current point to the area
    addPointToArea(areaState, plot, transX1, transY1);

    // Draw shapes, lines, and area
    drawShapes(g2, plot, series, item, transX1, transY1);
    drawLines(g2, areaState, plot, item, prevPoint, new Point2D.Double(transX1, transY1));
    drawArea(g2, areaState, plot, series, item, itemCount, transX1, transZero);

    // Update crosshair and entity collection
    updateCrosshair(crosshairState, plot, domainAxis, rangeAxis, x1, y1, transX1, transY1);
    collectEntity(state, hotspot, dataset, series, item);
}

private double sanitizeYValue(double y) {
    return Double.isNaN(y) ? 0.0 : y;
}

private Point2D getTransformedPoint(XYDataset dataset, int index, ValueAxis domainAxis, ValueAxis rangeAxis, 
                                    Rectangle2D dataArea, XYPlot plot) {
    double x = dataset.getXValue(index);
    double y = sanitizeYValue(dataset.getYValue(index));
    double transX = domainAxis.valueToJava2D(x, dataArea, plot.getDomainAxisEdge());
    double transY = rangeAxis.valueToJava2D(y, dataArea, plot.getRangeAxisEdge());
    return new Point2D.Double(transX, transY);
}

private Polygon createHotspot(PlotOrientation orientation, Point2D prevPoint, Point2D currPoint, 
                              Point2D nextPoint, double transZero) {
    Polygon hotspot = new Polygon();
    if (orientation == PlotOrientation.HORIZONTAL) {
        hotspot.addPoint((int) transZero, (int) ((prevPoint.getX() + currPoint.getX()) / 2.0));
        hotspot.addPoint((int) ((prevPoint.getY() + currPoint.getY()) / 2.0), (int) ((prevPoint.getX() + currPoint.getX()) / 2.0));
        hotspot.addPoint((int) currPoint.getY(), (int) currPoint.getX());
        hotspot.addPoint((int) ((currPoint.getY() + nextPoint.getY()) / 2.0), (int) ((currPoint.getX() + nextPoint.getX()) / 2.0));
        hotspot.addPoint((int) transZero, (int) ((currPoint.getX() + nextPoint.getX()) / 2.0));
    } else {
        hotspot.addPoint((int) ((prevPoint.getX() + currPoint.getX()) / 2.0), (int) transZero);
        hotspot.addPoint((int) ((prevPoint.getX() + currPoint.getX()) / 2.0), (int) ((prevPoint.getY() + currPoint.getY()) / 2.0));
        hotspot.addPoint((int) currPoint.getX(), (int) currPoint.getY());
        hotspot.addPoint((int) ((currPoint.getX() + nextPoint.getX()) / 2.0), (int) ((currPoint.getY() + nextPoint.getY()) / 2.0));
        hotspot.addPoint((int) ((currPoint.getX() + nextPoint.getX()) / 2.0), (int) transZero);
    }
    return hotspot;
}

private void initializeArea(XYAreaRendererState areaState, XYPlot plot, double transX1, double transZero) {
    areaState.area = new Polygon();
    if (plot.getOrientation() == PlotOrientation.VERTICAL) {
        areaState.area.addPoint((int) transX1, (int) transZero);
    } else {
        areaState.area.addPoint((int) transZero, (int) transX1);
    }
}

private void addPointToArea(XYAreaRendererState areaState, XYPlot plot, double transX1, double transY1) {
    if (plot.getOrientation() == PlotOrientation.VERTICAL) {
        areaState.area.addPoint((int) transX1, (int) transY1);
    } else {
        areaState.area.addPoint((int) transY1, (int) transX1);
    }
}

private void drawShapes(Graphics2D g2, XYPlot plot, int series, int item, double transX1, double transY1) {
    if (getPlotShapes()) {
        Shape shape = getItemShape(series, item);
        if (plot.getOrientation() == PlotOrientation.VERTICAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transX1, transY1);
        } else {
            shape = ShapeUtilities.createTranslatedShape(shape, transY1, transX1);
        }
        g2.setPaint(getItemPaint(series, item));
        g2.setStroke(getItemStroke(series, item));
        g2.draw(shape);
    }
}

private void drawLines(Graphics2D g2, XYAreaRendererState areaState, XYPlot plot, int item, 
                       Point2D prevPoint, Point2D currPoint) {
    if (getPlotLines() && item > 0) {
        if (plot.getOrientation() == PlotOrientation.VERTICAL) {
            areaState.line.setLine(prevPoint.getX(), prevPoint.getY(), currPoint.getX(), currPoint.getY());
        } else {
            areaState.line.setLine(prevPoint.getY(), prevPoint.getX(), currPoint.getY(), currPoint.getX());
        }
        g2.draw(areaState.line);
    }
}

private void drawArea(Graphics2D g2, XYAreaRendererState areaState, XYPlot plot, int series, int item, 
                      int itemCount, double transX1, double transZero) {
    if (getPlotArea() && item > 0 && item == (itemCount - 1)) {
        addPointToArea(areaState, plot, transX1, transZero);
        g2.fill(areaState.area);
        if (isOutline()) {
            drawAreaOutline(g2, areaState, plot, series);
        }
    }
}

private void drawAreaOutline(Graphics2D g2, XYAreaRendererState areaState, XYPlot plot, int series) {
    Shape area = areaState.area;
    Stroke outlineStroke = lookupSeriesOutlineStroke(series);
    if (outlineStroke instanceof BasicStroke && ((BasicStroke) outlineStroke).getDashArray() != null) {
        Area poly = new Area(areaState.area);
        Rectangle2D dataArea = plot.getDataArea();
        Area clip = new Area(new Rectangle2D.Double(dataArea.getX() - 5.0, dataArea.getY() - 5.0,
                dataArea.getWidth() + 10.0, dataArea.getHeight() + 10.0));
        poly.intersect(clip);
        area = poly;
    }
    g2.setStroke(outlineStroke);
    g2.setPaint(lookupSeriesOutlinePaint(series));
    g2.draw(area);
}

private void updateCrosshair(CrosshairState crosshairState, XYPlot plot, ValueAxis domainAxis, 
                             ValueAxis rangeAxis, double x1, double y1, double transX1, double transY1) {
    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, x1, y1, domainAxisIndex, rangeAxisIndex, transX1, transY1, plot.getOrientation());
}

private void collectEntity(XYItemRendererState state, Polygon hotspot, XYDataset dataset, int series, int item) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null && hotspot != null) {
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}