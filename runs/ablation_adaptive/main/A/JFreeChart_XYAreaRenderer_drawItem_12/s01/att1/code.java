public void drawItem(Graphics2D g2, XYItemRendererState state,
                     Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
                     ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset,
                     int series, int item, CrosshairState crosshairState, int pass) {

    if (!getItemVisible(series, item)) {
        return;
    }

    XYAreaRendererState areaState = (XYAreaRendererState) state;
    double[] dataPoint = getDataPoint(dataset, series, item, domainAxis, rangeAxis, dataArea, plot);
    double[] prevPoint = getPrevPoint(dataset, series, item, domainAxis, rangeAxis, dataArea, plot);
    double[] nextPoint = getNextPoint(dataset, series, item, domainAxis, rangeAxis, dataArea, plot);

    Polygon hotspot = createHotspot(plot, dataPoint, prevPoint, nextPoint);
    updateAreaState(areaState, plot, dataPoint, item);
    drawItem(g2, plot, series, item, dataPoint, areaState, hotspot);
    updateCrosshairValues(crosshairState, dataPoint[0], dataPoint[1], plot.getDomainAxisIndex(domainAxis),
            plot.getRangeAxisIndex(rangeAxis), dataPoint[2], dataPoint[3], plot.getOrientation());

    EntityCollection entities = state.getEntityCollection();
    if (entities != null && hotspot != null) {
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}

private double[] getDataPoint(XYDataset dataset, int series, int item, ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    if (Double.isNaN(y1)) {
        y1 = 0.0;
    }
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, plot.getDomainAxisEdge());
    double transY1 = rangeAxis.valueToJava2D(y1, dataArea, plot.getRangeAxisEdge());

    return new double[]{x1, y1, transX1, transY1};
}

private double[] getPrevPoint(XYDataset dataset, int series, int item, ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    double x0 = dataset.getXValue(series, Math.max(item - 1, 0));
    double y0 = dataset.getYValue(series, Math.max(item - 1, 0));
    if (Double.isNaN(y0)) {
        y0 = 0.0;
    }
    double transX0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
    double transY0 = rangeAxis.valueToJava2D(y0, dataArea, plot.getRangeAxisEdge());

    return new double[]{x0, y0, transX0, transY0};
}

private double[] getNextPoint(XYDataset dataset, int series, int item, ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    int itemCount = dataset.getItemCount(series);
    double x2 = dataset.getXValue(series, Math.min(item + 1, itemCount - 1));
    double y2 = dataset.getYValue(series, Math.min(item + 1, itemCount - 1));
    if (Double.isNaN(y2)) {
        y2 = 0.0;
    }
    double transX2 = domainAxis.valueToJava2D(x2, dataArea, plot.getDomainAxisEdge());
    double transY2 = rangeAxis.valueToJava2D(y2, dataArea, plot.getRangeAxisEdge());

    return new double[]{x2, y2, transX2, transY2};
}

private Polygon createHotspot(XYPlot plot, double[] dataPoint, double[] prevPoint, double[] nextPoint) {
    double transZero = plot.getRangeAxis().valueToJava2D(0.0, plot.getDrawingSupplier().getDrawingArea(), plot.getRangeAxisEdge());
    Polygon hotspot = new Polygon();

    if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        addPointsToHotspot(hotspot, transZero, prevPoint[2], dataPoint[2], prevPoint[3], dataPoint[3], nextPoint[3], nextPoint[2]);
    } else {
        addPointsToHotspot(hotspot, prevPoint[2], dataPoint[2], transZero, prevPoint[3], dataPoint[3], nextPoint[3], nextPoint[2]);
    }

    return hotspot;
}

private void addPointsToHotspot(Polygon hotspot, double transX0, double transX1, double transZero, double transY0, double transY1, double transY2, double transX2) {
    hotspot.addPoint((int) ((transX0 + transX1) / 2.0), (int) transZero);
    hotspot.addPoint((int) ((transX0 + transX1) / 2.0), (int) ((transY0 + transY1) / 2.0));
    hotspot.addPoint((int) transX1, (int) transY1);
    hotspot.addPoint((int) ((transX1 + transX2) / 2.0), (int) ((transY1 + transY2) / 2.0));
    hotspot.addPoint((int) ((transX1 + transX2) / 2.0), (int) transZero);
}

private void updateAreaState(XYAreaRendererState areaState, XYPlot plot, double[] dataPoint, int item) {
    if (item == 0) {
        areaState.area = new Polygon();
        double zero = plot.getRangeAxis().valueToJava2D(0.0, plot.getDrawingSupplier().getDrawingArea(), plot.getRangeAxisEdge());
        areaState.area.addPoint((int) dataPoint[2], plot.getOrientation() == PlotOrientation.VERTICAL ? (int) zero : (int) dataPoint[2]);
    }

    areaState.area.addPoint((int) dataPoint[2], plot.getOrientation() == PlotOrientation.VERTICAL ? (int) dataPoint[3] : (int) dataPoint[2]);
}

private void drawItem(Graphics2D g2, XYPlot plot, int series, int item, double[] dataPoint, XYAreaRendererState areaState, Polygon hotspot) {
    PlotOrientation orientation = plot.getOrientation();
    Paint paint = getItemPaint(series, item);
    Stroke stroke = getItemStroke(series, item);
    g2.setPaint(paint);
    g2.setStroke(stroke);

    if (getPlotShapes()) {
        Shape shape = getItemShape(series, item);
        if (orientation == PlotOrientation.VERTICAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, dataPoint[2], dataPoint[3]);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, dataPoint[3], dataPoint[2]);
        }
        g2.draw(shape);
    }

    if (getPlotLines() && item > 0) {
        if (plot.getOrientation() == PlotOrientation.VERTICAL) {
            areaState.line.setLine(dataPoint[2], dataPoint[3], dataPoint[0], dataPoint[1]);
        } else if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
            areaState.line.setLine(dataPoint[3], dataPoint[2], dataPoint[1], dataPoint[0]);
        }
        g2.draw(areaState.line);
    }

    if (getPlotArea() && item > 0 && item == (dataset.getItemCount(series) - 1)) {
        areaState.area.addPoint((int) dataPoint[2], plot.getOrientation() == PlotOrientation.VERTICAL ? (int) plot.getRangeAxis().valueToJava2D(0.0, plot.getDrawingSupplier().getDrawingArea(), plot.getRangeAxisEdge()) : (int) dataPoint[2]);
        g2.fill(areaState.area);

        if (isOutline()) {
            drawOutline(g2, series, areaState, plot);
        }
    }
}

private void drawOutline(Graphics2D g2, int series, XYAreaRendererState areaState, XYPlot plot) {
    Shape area = areaState.area;
    Stroke outlineStroke = lookupSeriesOutlineStroke(series);
    if (outlineStroke instanceof BasicStroke) {
        BasicStroke bs = (BasicStroke) outlineStroke;
        if (bs.getDashArray() != null) {
            Area poly = new Area(areaState.area);
            Area clip = new Area(new Rectangle2D.Double(plot.getDrawingSupplier().getDrawingArea().getX() - 5.0, plot.getDrawingSupplier().getDrawingArea().getY() - 5.0, plot.getDrawingSupplier().getDrawingArea().getWidth() + 10.0, plot.getDrawingSupplier().getDrawingArea().getHeight() + 10.0));
            poly.intersect(clip);
            area = poly;
        }
    }

    g2.setStroke(outlineStroke);
    g2.setPaint(lookupSeriesOutlinePaint(series));
    g2.draw(area);
}