public void drawItem(Graphics2D g2, XYItemRendererState state,
        Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
        ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset,
        int series, int item, CrosshairState crosshairState, int pass) {

    if (!getItemVisible(series, item)) {
        return;
    }

    XYAreaRendererState areaState = (XYAreaRendererState) state;

    // Get current data point
    double x1 = dataset.getXValue(series, item);
    double y1 = sanitizeValue(dataset.getYValue(series, item));
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, plot.getDomainAxisEdge());
    double transY1 = rangeAxis.valueToJava2D(y1, dataArea, plot.getRangeAxisEdge());

    // Get previous and next data points
    double[] previousPoint = getAdjacentPoint(dataset, domainAxis, rangeAxis, dataArea, plot, series, item - 1);
    double[] nextPoint = getAdjacentPoint(dataset, domainAxis, rangeAxis, dataArea, plot, series, item + 1);
    double transZero = rangeAxis.valueToJava2D(0.0, dataArea, plot.getRangeAxisEdge());

    // Create hotspot
    Polygon hotspot = createHotspot(plot.getOrientation(), transX1, transY1, previousPoint, nextPoint, transZero);

    // Initialize area polygon for the first item
    if (item == 0) {
        initializeAreaPolygon(areaState, plot, transX1, transZero);
    }

    // Add current point to the area
    addPointToArea(areaState, plot, transX1, transY1);

    // Draw shapes if required
    drawShapesIfRequired(g2, plot, series, item, transX1, transY1);

    // Draw lines if required
    drawLinesIfRequired(g2, areaState, plot, previousPoint, transX1, transY1, item);

    // Fill area if this is the last item
    if (shouldFillArea(item, dataset.getItemCount(series))) {
        fillArea(g2, areaState, plot, transX1, transZero, series, dataArea);
    }

    // Update crosshair values
    updateCrosshair(crosshairState, x1, y1, domainAxis, rangeAxis, transX1, transY1, plot);

    // Collect entity information
    collectEntityInfo(state, hotspot, dataset, series, item);
}

private double sanitizeValue(double value) {
    return Double.isNaN(value) ? 0.0 : value;
}

private double[] getAdjacentPoint(XYDataset dataset, ValueAxis domainAxis, ValueAxis rangeAxis,
        Rectangle2D dataArea, XYPlot plot, int series, int adjacentItem) {
    int itemCount = dataset.getItemCount(series);
    int validItem = Math.max(0, Math.min(adjacentItem, itemCount - 1));
    double x = dataset.getXValue(series, validItem);
    double y = sanitizeValue(dataset.getYValue(series, validItem));
    double transX = domainAxis.valueToJava2D(x, dataArea, plot.getDomainAxisEdge());
    double transY = rangeAxis.valueToJava2D(y, dataArea, plot.getRangeAxisEdge());
    return new double[]{transX, transY};
}

private Polygon createHotspot(PlotOrientation orientation, double transX1, double transY1,
        double[] previousPoint, double[] nextPoint, double transZero) {
    Polygon hotspot = new Polygon();
    if (orientation == PlotOrientation.HORIZONTAL) {
        hotspot.addPoint((int) transZero, (int) ((previousPoint[0] + transX1) / 2.0));
        hotspot.addPoint((int) ((previousPoint[1] + transY1) / 2.0), (int) ((previousPoint[0] + transX1) / 2.0));
        hotspot.addPoint((int) transY1, (int) transX1);
        hotspot.addPoint((int) ((transY1 + nextPoint[1]) / 2.0), (int) ((transX1 + nextPoint[0]) / 2.0));
        hotspot.addPoint((int) transZero, (int) ((transX1 + nextPoint[0]) / 2.0));
    } else {
        hotspot.addPoint((int) ((previousPoint[0] + transX1) / 2.0), (int) transZero);
        hotspot.addPoint((int) ((previousPoint[0] + transX1) / 2.0), (int) ((previousPoint[1] + transY1) / 2.0));
        hotspot.addPoint((int) transX1, (int) transY1);
        hotspot.addPoint((int) ((transX1 + nextPoint[0]) / 2.0), (int) ((transY1 + nextPoint[1]) / 2.0));
        hotspot.addPoint((int) ((transX1 + nextPoint[0]) / 2.0), (int) transZero);
    }
    return hotspot;
}

private void initializeAreaPolygon(XYAreaRendererState areaState, XYPlot plot, double transX1, double transZero) {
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

private void drawShapesIfRequired(Graphics2D g2, XYPlot plot, int series, int item, double transX1, double transY1) {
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

private void drawLinesIfRequired(Graphics2D g2, XYAreaRendererState areaState, XYPlot plot,
        double[] previousPoint, double transX1, double transY1, int item) {
    if (getPlotLines() && item > 0) {
        if (plot.getOrientation() == PlotOrientation.VERTICAL) {
            areaState.line.setLine(previousPoint[0], previousPoint[1], transX1, transY1);
        } else {
            areaState.line.setLine(previousPoint[1], previousPoint[0], transY1, transX1);
        }
        g2.draw(areaState.line);
    }
}

private boolean shouldFillArea(int item, int itemCount) {
    return getPlotArea() && item > 0 && item == (itemCount - 1);
}

private void fillArea(Graphics2D g2, XYAreaRendererState areaState, XYPlot plot,
        double transX1, double transZero, int series, Rectangle2D dataArea) {
    if (plot.getOrientation() == PlotOrientation.VERTICAL) {
        areaState.area.addPoint((int) transX1, (int) transZero);
    } else {
        areaState.area.addPoint((int) transZero, (int) transX1);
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

private void updateCrosshair(CrosshairState crosshairState, double x1, double y1,
        ValueAxis domainAxis, ValueAxis rangeAxis, double transX1, double transY1, XYPlot plot) {
    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, x1, y1, domainAxisIndex, rangeAxisIndex, transX1, transY1, plot.getOrientation());
}

private void collectEntityInfo(XYItemRendererState state, Polygon hotspot, XYDataset dataset, int series, int item) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null && hotspot != null) {
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}