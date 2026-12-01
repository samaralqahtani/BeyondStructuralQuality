public void drawItem(Graphics2D g2, XYItemRendererState state,
        Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
        ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset,
        int series, int item, CrosshairState crosshairState, int pass) {

    if (!getItemVisible(series, item)) {
        return;
    }

    XYAreaRendererState areaState = (XYAreaRendererState) state;
    PlotOrientation orientation = plot.getOrientation();
    boolean horizontal = orientation == PlotOrientation.HORIZONTAL;
    int itemCount = dataset.getItemCount(series);
    int previousItem = Math.max(item - 1, 0);
    int nextItem = Math.min(item + 1, itemCount - 1);

    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    if (Double.isNaN(y1)) {
        y1 = 0.0;
    }

    double x0 = dataset.getXValue(series, previousItem);
    double y0 = dataset.getYValue(series, previousItem);
    if (Double.isNaN(y0)) {
        y0 = 0.0;
    }

    double x2 = dataset.getXValue(series, nextItem);
    double y2 = dataset.getYValue(series, nextItem);
    if (Double.isNaN(y2)) {
        y2 = 0.0;
    }

    double transX0 = domainAxis.valueToJava2D(
            x0, dataArea, plot.getDomainAxisEdge());
    double transY0 = rangeAxis.valueToJava2D(
            y0, dataArea, plot.getRangeAxisEdge());
    double transX1 = domainAxis.valueToJava2D(
            x1, dataArea, plot.getDomainAxisEdge());
    double transY1 = rangeAxis.valueToJava2D(
            y1, dataArea, plot.getRangeAxisEdge());
    double transX2 = domainAxis.valueToJava2D(
            x2, dataArea, plot.getDomainAxisEdge());
    double transY2 = rangeAxis.valueToJava2D(
            y2, dataArea, plot.getRangeAxisEdge());
    double transZero = rangeAxis.valueToJava2D(
            0.0, dataArea, plot.getRangeAxisEdge());

    double previousMidX = (transX0 + transX1) / 2.0;
    double previousMidY = (transY0 + transY1) / 2.0;
    double nextMidX = (transX1 + transX2) / 2.0;
    double nextMidY = (transY1 + transY2) / 2.0;

    Polygon hotspot = new Polygon();
    if (horizontal) {
        hotspot.addPoint((int) transZero, (int) previousMidX);
        hotspot.addPoint((int) previousMidY, (int) previousMidX);
        hotspot.addPoint((int) transY1, (int) transX1);
        hotspot.addPoint((int) nextMidY, (int) nextMidX);
        hotspot.addPoint((int) transZero, (int) nextMidX);
    }
    else {
        hotspot.addPoint((int) previousMidX, (int) transZero);
        hotspot.addPoint((int) previousMidX, (int) previousMidY);
        hotspot.addPoint((int) transX1, (int) transY1);
        hotspot.addPoint((int) nextMidX, (int) nextMidY);
        hotspot.addPoint((int) nextMidX, (int) transZero);
    }

    int drawX = (int) (horizontal ? transY1 : transX1);
    int drawY = (int) (horizontal ? transX1 : transY1);
    int zeroX = (int) (horizontal ? transZero : transX1);
    int zeroY = (int) (horizontal ? transX1 : transZero);

    if (item == 0) {
        areaState.area = new Polygon();
        areaState.area.addPoint(zeroX, zeroY);
    }
    areaState.area.addPoint(drawX, drawY);

    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));

    if (getPlotShapes()) {
        Shape shape = getItemShape(series, item);
        shape = ShapeUtilities.createTranslatedShape(
                shape, drawX, drawY);
        g2.draw(shape);
    }

    if (getPlotLines() && item > 0) {
        if (horizontal) {
            areaState.line.setLine(
                    transY0, transX0, transY1, transX1);
        }
        else {
            areaState.line.setLine(
                    transX0, transY0, transX1, transY1);
        }
        g2.draw(areaState.line);
    }

    boolean lastAreaItem = getPlotArea()
            && item > 0 && item == itemCount - 1;
    if (lastAreaItem) {
        areaState.area.addPoint(zeroX, zeroY);
        g2.fill(areaState.area);

        if (isOutline()) {
            Stroke outlineStroke = lookupSeriesOutlineStroke(series);
            Shape outline = areaState.area;

            if (outlineStroke instanceof BasicStroke) {
                BasicStroke basicStroke = (BasicStroke) outlineStroke;
                if (basicStroke.getDashArray() != null) {
                    Area clippedArea = new Area(areaState.area);
                    Rectangle2D clipBounds = new Rectangle2D.Double(
                            dataArea.getX() - 5.0,
                            dataArea.getY() - 5.0,
                            dataArea.getWidth() + 10.0,
                            dataArea.getHeight() + 10.0);
                    clippedArea.intersect(new Area(clipBounds));
                    outline = clippedArea;
                }
            }

            g2.setStroke(outlineStroke);
            g2.setPaint(lookupSeriesOutlinePaint(series));
            g2.draw(outline);
        }
    }

    updateCrosshairValues(
            crosshairState, x1, y1,
            plot.getDomainAxisIndex(domainAxis),
            plot.getRangeAxisIndex(rangeAxis),
            transX1, transY1, orientation);

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}