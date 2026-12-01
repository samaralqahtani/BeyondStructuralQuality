public void drawItem(Graphics2D g2,
                     XYItemRendererState state,
                     Rectangle2D dataArea,
                     PlotRenderingInfo info,
                     XYPlot plot,
                     ValueAxis domainAxis,
                     ValueAxis rangeAxis,
                     XYDataset dataset,
                     int series,
                     int item,
                     CrosshairState crosshairState,
                     int pass) {

    StackedXYAreaRendererState areaState
            = (StackedXYAreaRendererState) state;
    TableXYDataset tableDataset = (TableXYDataset) dataset;

    ItemGeometry geometry = createItemGeometry(
            dataset, tableDataset, plot, domainAxis, rangeAxis,
            dataArea, series, item);

    if (pass == 0) {
        drawAreaPass(g2, areaState, tableDataset, plot, domainAxis,
                rangeAxis, dataArea, dataset, series, item, crosshairState,
                geometry);
    } else if (pass == 1) {
        drawItemPass(g2, state, plot, dataset, series, item, geometry);
    }
}

private ItemGeometry createItemGeometry(XYDataset dataset,
                                        TableXYDataset tableDataset,
                                        XYPlot plot,
                                        ValueAxis domainAxis,
                                        ValueAxis rangeAxis,
                                        Rectangle2D dataArea,
                                        int series,
                                        int item) {

    double x = dataset.getXValue(series, item);
    double y = dataset.getYValue(series, item);
    boolean nullPoint = Double.isNaN(y);

    if (nullPoint) {
        y = 0.0;
    }

    double previousHeight = getPreviousHeight(tableDataset, series, item);
    double translatedX = domainAxis.valueToJava2D(
            x, dataArea, plot.getDomainAxisEdge());
    double translatedY = rangeAxis.valueToJava2D(
            y + previousHeight, dataArea, plot.getRangeAxisEdge());

    return new ItemGeometry(
            x, y, previousHeight, translatedX, translatedY, nullPoint);
}

private void drawAreaPass(Graphics2D g2,
                          StackedXYAreaRendererState state,
                          TableXYDataset tableDataset,
                          XYPlot plot,
                          ValueAxis domainAxis,
                          ValueAxis rangeAxis,
                          Rectangle2D dataArea,
                          XYDataset dataset,
                          int series,
                          int item,
                          CrosshairState crosshairState,
                          ItemGeometry geometry) {

    PlotOrientation orientation = plot.getOrientation();

    if (item == 0) {
        initialiseSeriesArea(state);
        addBaselinePoint(state, rangeAxis, dataArea, plot, orientation,
                geometry);
    }

    addDataPoint(state, orientation, geometry);
    drawConnectingLine(g2, state, tableDataset, plot, domainAxis, rangeAxis,
            dataArea, dataset, series, item, geometry);

    if (shouldCompleteArea(tableDataset, item)) {
        completeAndDrawArea(g2, state, plot, rangeAxis, dataArea, series,
                item, orientation, geometry);
    }

    updateCrosshairValues(
            crosshairState,
            geometry.x,
            geometry.previousHeight + geometry.y,
            plot.getDomainAxisIndex(domainAxis),
            plot.getRangeAxisIndex(rangeAxis),
            geometry.translatedX,
            geometry.translatedY,
            orientation);
}

private void initialiseSeriesArea(StackedXYAreaRendererState state) {
    state.setSeriesArea(new Polygon());
    state.setLastSeriesPoints(state.getCurrentSeriesPoints());
    state.setCurrentSeriesPoints(new Stack());
}

private void addBaselinePoint(StackedXYAreaRendererState state,
                              ValueAxis rangeAxis,
                              Rectangle2D dataArea,
                              XYPlot plot,
                              PlotOrientation orientation,
                              ItemGeometry geometry) {

    double translatedBaseline = translateBaseline(
            rangeAxis, dataArea, plot, geometry.previousHeight);

    addPoint(state.getSeriesArea(), orientation,
            geometry.translatedX, translatedBaseline);
}

private void addDataPoint(StackedXYAreaRendererState state,
                          PlotOrientation orientation,
                          ItemGeometry geometry) {

    if (orientation == PlotOrientation.VERTICAL) {
        Point point = new Point(
                (int) geometry.translatedX,
                (int) geometry.translatedY);
        state.getSeriesArea().addPoint(point.x, point.y);
        state.getCurrentSeriesPoints().push(point);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        state.getSeriesArea().addPoint(
                (int) geometry.translatedY,
                (int) geometry.translatedX);
    }
}

private void drawConnectingLine(Graphics2D g2,
                                StackedXYAreaRendererState state,
                                TableXYDataset tableDataset,
                                XYPlot plot,
                                ValueAxis domainAxis,
                                ValueAxis rangeAxis,
                                Rectangle2D dataArea,
                                XYDataset dataset,
                                int series,
                                int item,
                                ItemGeometry geometry) {

    if (!getPlotLines() || item == 0) {
        return;
    }

    double previousX = dataset.getXValue(series, item - 1);
    double previousY = dataset.getYValue(series, item - 1);
    double previousHeight = getPreviousHeight(
            tableDataset, series, item - 1);

    double translatedPreviousX = domainAxis.valueToJava2D(
            previousX, dataArea, plot.getDomainAxisEdge());
    double translatedPreviousY = rangeAxis.valueToJava2D(
            previousY + previousHeight, dataArea, plot.getRangeAxisEdge());

    setLine(state, plot.getOrientation(),
            translatedPreviousX, translatedPreviousY,
            geometry.translatedX, geometry.translatedY);

    g2.draw(state.getLine());
}

private void setLine(StackedXYAreaRendererState state,
                     PlotOrientation orientation,
                     double x0,
                     double y0,
                     double x1,
                     double y1) {

    if (orientation == PlotOrientation.VERTICAL) {
        state.getLine().setLine(x0, y0, x1, y1);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        state.getLine().setLine(y0, x0, y1, x1);
    }
}

private boolean shouldCompleteArea(TableXYDataset dataset, int item) {
    return getPlotArea()
            && item > 0
            && item == dataset.getItemCount() - 1;
}

private void completeAndDrawArea(Graphics2D g2,
                                 StackedXYAreaRendererState state,
                                 XYPlot plot,
                                 ValueAxis rangeAxis,
                                 Rectangle2D dataArea,
                                 int series,
                                 int item,
                                 PlotOrientation orientation,
                                 ItemGeometry geometry) {

    double translatedBaseline = translateBaseline(
            rangeAxis, dataArea, plot, geometry.previousHeight);

    addPoint(state.getSeriesArea(), orientation,
            geometry.translatedX, translatedBaseline);

    appendPreviousSeriesPoints(state, series);

    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));
    g2.fill(state.getSeriesArea());

    if (isOutline()) {
        g2.setStroke(lookupSeriesOutlineStroke(series));
        g2.setPaint(lookupSeriesOutlinePaint(series));
        g2.draw(state.getSeriesArea());
    }
}

private double translateBaseline(ValueAxis rangeAxis,
                                 Rectangle2D dataArea,
                                 XYPlot plot,
                                 double previousHeight) {
    return rangeAxis.valueToJava2D(
            previousHeight, dataArea, plot.getRangeAxisEdge());
}

private void addPoint(Polygon polygon,
                      PlotOrientation orientation,
                      double x,
                      double y) {

    if (orientation == PlotOrientation.VERTICAL) {
        polygon.addPoint((int) x, (int) y);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        polygon.addPoint((int) y, (int) x);
    }
}

private void appendPreviousSeriesPoints(StackedXYAreaRendererState state,
                                        int series) {
    if (series == 0) {
        return;
    }

    Stack points = state.getLastSeriesPoints();
    while (!points.empty()) {
        Point point = (Point) points.pop();
        state.getSeriesArea().addPoint(point.x, point.y);
    }
}

private void drawItemPass(Graphics2D g2,
                          XYItemRendererState state,
                          XYPlot plot,
                          XYDataset dataset,
                          int series,
                          int item,
                          ItemGeometry geometry) {

    Paint seriesPaint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);
    Shape shape = createItemShape(plot.getOrientation(), series, item,
            geometry);

    if (getPlotShapes() && !geometry.nullPoint) {
        drawShape(g2, shape, seriesPaint, seriesStroke);
    }

    addEntity(state, dataset, series, item, shape, geometry.nullPoint);
}

private Shape createItemShape(PlotOrientation orientation,
                              int series,
                              int item,
                              ItemGeometry geometry) {

    double x = geometry.translatedX;
    double y = geometry.translatedY;

    if (orientation == PlotOrientation.HORIZONTAL) {
        double temporary = x;
        x = y;
        y = temporary;
    }

    if (getPlotShapes()) {
        return ShapeUtilities.createTranslatedShape(
                getItemShape(series, item), x, y);
    }

    return new Rectangle2D.Double(x - 3.0, y - 3.0, 6.0, 6.0);
}

private void drawShape(Graphics2D g2,
                       Shape shape,
                       Paint seriesPaint,
                       Stroke seriesStroke) {

    Paint shapePaint = getShapePaint();
    Stroke shapeStroke = getShapeStroke();

    g2.setPaint(shapePaint != null ? shapePaint : seriesPaint);
    g2.setStroke(shapeStroke != null ? shapeStroke : seriesStroke);
    g2.draw(shape);
}

private void addEntity(XYItemRendererState state,
                       XYDataset dataset,
                       int series,
                       int item,
                       Shape shape,
                       boolean nullPoint) {

    if (state.getInfo() == null || shape == null || nullPoint) {
        return;
    }

    EntityCollection entities = state.getEntityCollection();
    if (entities == null) {
        return;
    }

    String toolTip = null;
    XYToolTipGenerator toolTipGenerator
            = getToolTipGenerator(series, item);
    if (toolTipGenerator != null) {
        toolTip = toolTipGenerator.generateToolTip(dataset, series, item);
    }

    String url = null;
    if (getURLGenerator() != null) {
        url = getURLGenerator().generateURL(dataset, series, item);
    }

    entities.add(new XYItemEntity(
            shape, dataset, series, item, toolTip, url));
}

private static final class ItemGeometry {

    private final double x;
    private final double y;
    private final double previousHeight;
    private final double translatedX;
    private final double translatedY;
    private final boolean nullPoint;

    private ItemGeometry(double x,
                         double y,
                         double previousHeight,
                         double translatedX,
                         double translatedY,
                         boolean nullPoint) {
        this.x = x;
        this.y = y;
        this.previousHeight = previousHeight;
        this.translatedX = translatedX;
        this.translatedY = translatedY;
        this.nullPoint = nullPoint;
    }
}