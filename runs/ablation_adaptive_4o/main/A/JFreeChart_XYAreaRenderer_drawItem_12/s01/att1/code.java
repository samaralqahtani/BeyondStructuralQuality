public void drawItem(Graphics2D g2, XYItemRendererState state,
                     Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
                     ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset,
                     int series, int item, CrosshairState crosshairState, int pass) {

    if (!getItemVisible(series, item)) {
        return;
    }

    XYAreaRendererState areaState = (XYAreaRendererState) state;
    Point2D currentPoint = getTransformedPoint(dataset, series, item, domainAxis, rangeAxis, dataArea, plot);
    Point2D previousPoint = getTransformedPoint(dataset, series, Math.max(item - 1, 0), domainAxis, rangeAxis, dataArea, plot);
    Point2D nextPoint = getTransformedPoint(dataset, series, Math.min(item + 1, dataset.getItemCount(series) - 1), domainAxis, rangeAxis, dataArea, plot);
    double transZero = rangeAxis.valueToJava2D(0.0, dataArea, plot.getRangeAxisEdge());

    Polygon hotspot = createHotspot(plot, transZero, currentPoint, previousPoint, nextPoint);

    if (item == 0) {
        initializeAreaPolygon(areaState, plot, currentPoint, transZero);
    }

    addPointToArea(areaState, plot, currentPoint);

    configureGraphics(g2, series, item);

    if (getPlotShapes()) {
        drawShape(g2, plot, series, item, currentPoint);
    }

    if (getPlotLines() && item > 0) {
        drawLine(g2, areaState, plot, previousPoint, currentPoint);
    }

    if (shouldFillArea(item, dataset.getItemCount(series))) {
        fillArea(g2, areaState, plot, currentPoint, transZero, series, dataArea);
    }

    updateCrosshair(crosshairState, plot, domainAxis, rangeAxis, currentPoint, series, item);

    collectEntityInfo(state, hotspot, dataset, series, item);
}

private Point2D getTransformedPoint(XYDataset dataset, int series, int item, 
                                    ValueAxis domainAxis, ValueAxis rangeAxis, 
                                    Rectangle2D dataArea, XYPlot plot) {
    double x = dataset.getXValue(series, item);
    double y = dataset.getYValue(series, item);
    if (Double.isNaN(y)) {
        y = 0.0;
    }
    double transX = domainAxis.valueToJava2D(x, dataArea, plot.getDomainAxisEdge());
    double transY = rangeAxis.valueToJava2D(y, dataArea, plot.getRangeAxisEdge());
    return new Point2D.Double(transX, transY);
}

private Polygon createHotspot(XYPlot plot, double transZero, Point2D currentPoint, 
                              Point2D previousPoint, Point2D nextPoint) {
    Polygon hotspot = new Polygon();
    if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        hotspot.addPoint((int) transZero, (int) ((previousPoint.getX() + currentPoint.getX()) / 2.0));
        hotspot.addPoint((int) ((previousPoint.getY() + currentPoint.getY()) / 2.0), 
                         (int) ((previousPoint.getX() + currentPoint.getX()) / 2.0));
        hotspot.addPoint((int) currentPoint.getY(), (int) currentPoint.getX());
        hotspot.addPoint((int) ((currentPoint.getY() + nextPoint.getY()) / 2.0), 
                         (int) ((currentPoint.getX() + nextPoint.getX()) / 2.0));
        hotspot.addPoint((int) transZero, (int) ((currentPoint.getX() + nextPoint.getX()) / 2.0));
    } else {
        hotspot.addPoint((int) ((previousPoint.getX() + currentPoint.getX()) / 2.0), (int) transZero);
        hotspot.addPoint((int) ((previousPoint.getX() + currentPoint.getX()) / 2.0), 
                         (int) ((previousPoint.getY() + currentPoint.getY()) / 2.0));
        hotspot.addPoint((int) currentPoint.getX(), (int) currentPoint.getY());
        hotspot.addPoint((int) ((currentPoint.getX() + nextPoint.getX()) / 2.0), 
                         (int) ((currentPoint.getY() + nextPoint.getY()) / 2.0));
        hotspot.addPoint((int) ((currentPoint.getX() + nextPoint.getX()) / 2.0), (int) transZero);
    }
    return hotspot;
}

private void initializeAreaPolygon(XYAreaRendererState areaState, XYPlot plot, 
                                   Point2D currentPoint, double transZero) {
    areaState.area = new Polygon();
    if (plot.getOrientation() == PlotOrientation.VERTICAL) {
        areaState.area.addPoint((int) currentPoint.getX(), (int) transZero);
    } else {
        areaState.area.addPoint((int) transZero, (int) currentPoint.getX());
    }
}

private void addPointToArea(XYAreaRendererState areaState, XYPlot plot, Point2D currentPoint) {
    if (plot.getOrientation() == PlotOrientation.VERTICAL) {
        areaState.area.addPoint((int) currentPoint.getX(), (int) currentPoint.getY());
    } else {
        areaState.area.addPoint((int) currentPoint.getY(), (int) currentPoint.getX());
    }
}

private void configureGraphics(Graphics2D g2, int series, int item) {
    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));
}

private void drawShape(Graphics2D g2, XYPlot plot, int series, int item, Point2D currentPoint) {
    Shape shape = getItemShape(series, item);
    if (plot.getOrientation() == PlotOrientation.VERTICAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, currentPoint.getX(), currentPoint.getY());
    } else {
        shape = ShapeUtilities.createTranslatedShape(shape, currentPoint.getY(), currentPoint.getX());
    }
    g2.draw(shape);
}

private void drawLine(Graphics2D g2, XYAreaRendererState areaState, XYPlot plot, 
                      Point2D previousPoint, Point2D currentPoint) {
    if (plot.getOrientation() == PlotOrientation.VERTICAL) {
        areaState.line.setLine(previousPoint.getX(), previousPoint.getY(), 
                               currentPoint.getX(), currentPoint.getY());
    } else {
        areaState.line.setLine(previousPoint.getY(), previousPoint.getX(), 
                               currentPoint.getY(), currentPoint.getX());
    }
    g2.draw(areaState.line);
}

private boolean shouldFillArea(int item, int itemCount) {
    return getPlotArea() && item > 0 && item == (itemCount - 1);
}

private void fillArea(Graphics2D g2, XYAreaRendererState areaState, XYPlot plot, 
                      Point2D currentPoint, double transZero, int series, Rectangle2D dataArea) {
    if (plot.getOrientation() == PlotOrientation.VERTICAL) {
        areaState.area.addPoint((int) currentPoint.getX(), (int) transZero);
    } else {
        areaState.area.addPoint((int) transZero, (int) currentPoint.getX());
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

private void updateCrosshair(CrosshairState crosshairState, XYPlot plot, 
                             ValueAxis domainAxis, ValueAxis rangeAxis, 
                             Point2D currentPoint, int series, int item) {
    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, currentPoint.getX(), currentPoint.getY(), 
                          domainAxisIndex, rangeAxisIndex, 
                          currentPoint.getX(), currentPoint.getY(), plot.getOrientation());
}

private void collectEntityInfo(XYItemRendererState state, Polygon hotspot, 
                               XYDataset dataset, int series, int item) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null && hotspot != null) {
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}