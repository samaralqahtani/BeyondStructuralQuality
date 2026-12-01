public void drawItem(Graphics2D g2, XYItemRendererState state,
                     Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
                     ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset,
                     int series, int item, CrosshairState crosshairState, int pass) {

    if (!getItemVisible(series, item)) {
        return;
    }

    XYAreaRendererState areaState = (XYAreaRendererState) state;

    // Get data points
    double[] currentPoint = getDataPoint(dataset, domainAxis, rangeAxis, dataArea, plot, series, item);
    double[] previousPoint = getDataPoint(dataset, domainAxis, rangeAxis, dataArea, plot, series, Math.max(item - 1, 0));
    double[] nextPoint = getDataPoint(dataset, domainAxis, rangeAxis, dataArea, plot, series, Math.min(item + 1, dataset.getItemCount(series) - 1));
    double transZero = rangeAxis.valueToJava2D(0.0, dataArea, plot.getRangeAxisEdge());

    // Create hotspot
    Polygon hotspot = createHotspot(plot.getOrientation(), transZero, currentPoint, previousPoint, nextPoint);

    // Initialize area polygon for the series
    if (item == 0) {
        initializeAreaPolygon(areaState, plot, currentPoint, transZero);
    }

    // Add current point to area
    addPointToArea(areaState, plot, currentPoint);

    // Draw shapes and lines
    drawShapesAndLines(g2, plot, series, item, currentPoint, previousPoint);

    // Fill area and draw outline if this is the last item
    if (getPlotArea() && item > 0 && item == (dataset.getItemCount(series) - 1)) {
        finalizeArea(g2, areaState, plot, series, currentPoint, transZero, dataArea);
    }

    // Update crosshair values
    updateCrosshairValues(crosshairState, currentPoint[0], currentPoint[1],
            plot.getDomainAxisIndex(domainAxis), plot.getRangeAxisIndex(rangeAxis),
            currentPoint[2], currentPoint[3], plot.getOrientation());

    // Add entity for tooltips
    addEntityToCollection(state, hotspot, dataset, series, item);
}

private double[] getDataPoint(XYDataset dataset, ValueAxis domainAxis, ValueAxis rangeAxis,
                              Rectangle2D dataArea, XYPlot plot, int series, int item) {
    double x = dataset.getXValue(series, item);
    double y = dataset.getYValue(series, item);
    if (Double.isNaN(y)) {
        y = 0.0;
    }
    double transX = domainAxis.valueToJava2D(x, dataArea, plot.getDomainAxisEdge());
    double transY = rangeAxis.valueToJava2D(y, dataArea, plot.getRangeAxisEdge());
    return new double[]{x, y, transX, transY};
}

private Polygon createHotspot(PlotOrientation orientation, double transZero,
                              double[] currentPoint, double[] previousPoint, double[] nextPoint) {
    Polygon hotspot = new Polygon();
    if (orientation == PlotOrientation.HORIZONTAL) {
        hotspot.addPoint((int) transZero, (int) ((previousPoint[2] + currentPoint[2]) / 2.0));
        hotspot.addPoint((int) ((previousPoint[3] + currentPoint[3]) / 2.0), (int) ((previousPoint[2] + currentPoint[2]) / 2.0));
        hotspot.addPoint((int) currentPoint[3], (int) currentPoint[2]);
        hotspot.addPoint((int) ((currentPoint[3] + nextPoint[3]) / 2.0), (int) ((currentPoint[2] + nextPoint[2]) / 2.0));
        hotspot.addPoint((int) transZero, (int) ((currentPoint[2] + nextPoint[2]) / 2.0));
    } else {
        hotspot.addPoint((int) ((previousPoint[2] + currentPoint[2]) / 2.0), (int) transZero);
        hotspot.addPoint((int) ((previousPoint[2] + currentPoint[2]) / 2.0), (int) ((previousPoint[3] + currentPoint[3]) / 2.0));
        hotspot.addPoint((int) currentPoint[2], (int) currentPoint[3]);
        hotspot.addPoint((int) ((currentPoint[2] + nextPoint[2]) / 2.0), (int) ((currentPoint[3] + nextPoint[3]) / 2.0));
        hotspot.addPoint((int) ((currentPoint[2] + nextPoint[2]) / 2.0), (int) transZero);
    }
    return hotspot;
}

private void initializeAreaPolygon(XYAreaRendererState areaState, XYPlot plot, double[] currentPoint, double transZero) {
    areaState.area = new Polygon();
    if (plot.getOrientation() == PlotOrientation.VERTICAL) {
        areaState.area.addPoint((int) currentPoint[2], (int) transZero);
    } else {
        areaState.area.addPoint((int) transZero, (int) currentPoint[2]);
    }
}

private void addPointToArea(XYAreaRendererState areaState, XYPlot plot, double[] currentPoint) {
    if (plot.getOrientation() == PlotOrientation.VERTICAL) {
        areaState.area.addPoint((int) currentPoint[2], (int) currentPoint[3]);
    } else {
        areaState.area.addPoint((int) currentPoint[3], (int) currentPoint[2]);
    }
}

private void drawShapesAndLines(Graphics2D g2, XYPlot plot, int series, int item, double[] currentPoint, double[] previousPoint) {
    PlotOrientation orientation = plot.getOrientation();
    Paint paint = getItemPaint(series, item);
    Stroke stroke = getItemStroke(series, item);
    g2.setPaint(paint);
    g2.setStroke(stroke);

    if (getPlotShapes()) {
        Shape shape = getItemShape(series, item);
        shape = ShapeUtilities.createTranslatedShape(shape, orientation == PlotOrientation.VERTICAL ? currentPoint[2] : currentPoint[3],
                orientation == PlotOrientation.VERTICAL ? currentPoint[3] : currentPoint[2]);
        g2.draw(shape);
    }

    if (getPlotLines() && item > 0) {
        Line2D line = new Line2D.Double();
        if (orientation == PlotOrientation.VERTICAL) {
            line.setLine(previousPoint[2], previousPoint[3], currentPoint[2], currentPoint[3]);
        } else {
            line.setLine(previousPoint[3], previousPoint[2], currentPoint[3], currentPoint[2]);
        }
        g2.draw(line);
    }
}

private void finalizeArea(Graphics2D g2, XYAreaRendererState areaState, XYPlot plot, int series, double[] currentPoint, double transZero, Rectangle2D dataArea) {
    if (plot.getOrientation() == PlotOrientation.VERTICAL) {
        areaState.area.addPoint((int) currentPoint[2], (int) transZero);
    } else {
        areaState.area.addPoint((int) transZero, (int) currentPoint[2]);
    }

    g2.fill(areaState.area);

    if (isOutline()) {
        drawOutline(g2, areaState, series, dataArea);
    }
}

private void drawOutline(Graphics2D g2, XYAreaRendererState areaState, int series, Rectangle2D dataArea) {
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