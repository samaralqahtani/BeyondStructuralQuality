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

    TableXYDataset tableDataset = (TableXYDataset) dataset;
    StackedXYAreaRendererState areaState
            = (StackedXYAreaRendererState) state;
    PlotOrientation orientation = plot.getOrientation();

    ItemCoordinates coordinates = createItemCoordinates(
            tableDataset, series, item, dataArea, plot,
            domainAxis, rangeAxis);

    Paint seriesPaint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);

    if (pass == 0) {
        drawAreaPass(g2, areaState, dataArea, plot, domainAxis, rangeAxis,
                tableDataset, series, item, coordinates, orientation,
                seriesPaint, seriesStroke, crosshairState);
    }
    else if (pass == 1) {
        drawItemPass(g2, state, dataset, series, item, coordinates,
                orientation, seriesPaint, seriesStroke);
    }
}

private ItemCoordinates createItemCoordinates(TableXYDataset dataset,
                                               int series,
                                               int item,
                                               Rectangle2D dataArea,
                                               XYPlot plot,
                                               ValueAxis domainAxis,
                                               ValueAxis rangeAxis) {
    double x = dataset.getXValue(series, item);
    double y = dataset.getYValue(series, item);
    boolean nullPoint = Double.isNaN(y);

    if (nullPoint) {
        y = 0.0;
    }

    double previousHeight = getPreviousHeight(dataset, series, item);
    double translatedX = domainAxis.valueToJava2D(
            x, dataArea, plot.getDomainAxisEdge());
    double translatedY = rangeAxis.valueToJava2D(
            y + previousHeight, dataArea, plot.getRangeAxisEdge());

    return new ItemCoordinates(
            x, y, previousHeight, translatedX, translatedY, nullPoint);
}

private void drawAreaPass(Graphics2D g2,
                          StackedXYAreaRendererState state,
                          Rectangle2D dataArea,
                          XYPlot plot,
                          ValueAxis domainAxis,
                          ValueAxis rangeAxis,
                          TableXYDataset dataset,
                          int series,
                          int item,
                          ItemCoordinates coordinates,
                          PlotOrientation orientation,
                          Paint seriesPaint,
                          Stroke seriesStroke,
                          CrosshairState crosshairState) {

    if (item == 0) {
        initializeSeriesArea(state, dataArea, plot, rangeAxis,
                coordinates, orientation);
    }

    addCurrentPoint(state, coordinates, orientation);
    drawSeriesLine(g2, state, dataArea, plot, domainAxis, rangeAxis,
            dataset, series, item, coordinates, orientation);

    if (getPlotArea()
            && item > 0
            && item == dataset.getItemCount() - 1) {
        completeAndDrawSeriesArea(g2, state, dataArea, plot, rangeAxis,
                series, coordinates, orientation, seriesPaint, seriesStroke);
    }

    updateItemCrosshair(plot, domainAxis, rangeAxis, crosshairState,
            coordinates, orientation);
}

private void initializeSeriesArea(StackedXYAreaRendererState state,
                                  Rectangle2D dataArea,
                                  XYPlot plot,
                                  ValueAxis rangeAxis,
                                  ItemCoordinates coordinates,
                                  PlotOrientation orientation) {
    state.setSeriesArea(new Polygon());
    state.setLastSeriesPoints(state.getCurrentSeriesPoints());
    state.setCurrentSeriesPoints(new Stack());

    double baselineY = rangeAxis.valueToJava2D(
            coordinates.previousHeight,
            dataArea,
            plot.getRangeAxisEdge());

    addPoint(state.getSeriesArea(), coordinates.translatedX, baselineY,
            orientation);
}

private void addCurrentPoint(StackedXYAreaRendererState state,
                             ItemCoordinates coordinates,
                             PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        Point point = new Point(
                (int) coordinates.translatedX,
                (int) coordinates.translatedY);
        state.getSeriesArea().addPoint(point.x, point.y);
        state.getCurrentSeriesPoints().push(point);
    }
    else if (orientation == PlotOrientation.HORIZONTAL) {
        state.getSeriesArea().addPoint(
                (int) coordinates.translatedY,
                (int) coordinates.translatedX);
    }
}

private void drawSeriesLine(Graphics2D g2,
                            StackedXYAreaRendererState state,
                            Rectangle2D dataArea,
                            XYPlot plot,
                            ValueAxis domainAxis,
                            ValueAxis rangeAxis,
                            TableXYDataset dataset,
                            int series,
                            int item,
                            ItemCoordinates coordinates,
                            PlotOrientation orientation) {
    if (!getPlotLines() || item == 0) {
        return;
    }

    double previousX = dataset.getXValue(series, item - 1);
    double previousY = dataset.getYValue(series, item - 1);
    double previousHeight = getPreviousHeight(dataset, series, item - 1);

    double translatedPreviousX = domainAxis.valueToJava2D(
            previousX, dataArea, plot.getDomainAxisEdge());
    double translatedPreviousY = rangeAxis.valueToJava2D(
            previousY + previousHeight,
            dataArea,
            plot.getRangeAxisEdge());

    if (orientation == PlotOrientation.VERTICAL) {
        state.getLine().setLine(
                translatedPreviousX,
                translatedPreviousY,
                coordinates.translatedX,
                coordinates.translatedY);
    }
    else if (orientation == PlotOrientation.HORIZONTAL) {
        state.getLine().setLine(
                translatedPreviousY,
                translatedPreviousX,
                coordinates.translatedY,
                coordinates.translatedX);
    }

    g2.draw(state.getLine());
}

private void completeAndDrawSeriesArea(Graphics2D g2,
                                       StackedXYAreaRendererState state,
                                       Rectangle2D dataArea,
                                       XYPlot plot,
                                       ValueAxis rangeAxis,
                                       int series,
                                       ItemCoordinates coordinates,
                                       PlotOrientation orientation,
                                       Paint seriesPaint,
                                       Stroke seriesStroke) {
    double baselineY = rangeAxis.valueToJava2D(
            coordinates.previousHeight,
            dataArea,
            plot.getRangeAxisEdge());

    addPoint(state.getSeriesArea(), coordinates.translatedX, baselineY,
            orientation);

    if (series != 0) {
        appendPreviousSeriesPoints(state);
    }

    g2.setPaint(seriesPaint);
    g2.setStroke(seriesStroke);
    g2.fill(state.getSeriesArea());

    if (isOutline()) {
        g2.setStroke(lookupSeriesOutlineStroke(series));
        g2.setPaint(lookupSeriesOutlinePaint(series));
        g2.draw(state.getSeriesArea());
    }
}

private void addPoint(Polygon polygon,
                      double translatedX,
                      double translatedY,
                      PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        polygon.addPoint((int) translatedX, (int) translatedY);
    }
    else if (orientation == PlotOrientation.HORIZONTAL) {
        polygon.addPoint((int) translatedY, (int) translatedX);
    }
}

private void appendPreviousSeriesPoints(StackedXYAreaRendererState state) {
    Stack points = state.getLastSeriesPoints();

    while (!points.empty()) {
        Point point = (Point) points.pop();
        state.getSeriesArea().addPoint(point.x, point.y);
    }
}

private void updateItemCrosshair(XYPlot plot,
                                 ValueAxis domainAxis,
                                 ValueAxis rangeAxis,
                                 CrosshairState crosshairState,
                                 ItemCoordinates coordinates,
                                 PlotOrientation orientation) {
    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);

    updateCrosshairValues(
            crosshairState,
            coordinates.x,
            coordinates.previousHeight + coordinates.y,
            domainAxisIndex,
            rangeAxisIndex,
            coordinates.translatedX,
            coordinates.translatedY,
            orientation);
}

private void drawItemPass(Graphics2D g2,
                          XYItemRendererState state,
                          XYDataset dataset,
                          int series,
                          int item,
                          ItemCoordinates coordinates,
                          PlotOrientation orientation,
                          Paint seriesPaint,
                          Stroke seriesStroke) {
    Shape shape = createItemShape(series, item, coordinates, orientation);

    if (getPlotShapes() && !coordinates.nullPoint) {
        drawItemShape(g2, shape, seriesPaint, seriesStroke);
    }

    addItemEntity(state, dataset, series, item, shape,
            coordinates.nullPoint);
}

private Shape createItemShape(int series,
                              int item,
                              ItemCoordinates coordinates,
                              PlotOrientation orientation) {
    if (getPlotShapes()) {
        Shape shape = getItemShape(series, item);

        if (orientation == PlotOrientation.VERTICAL) {
            return ShapeUtilities.createTranslatedShape(
                    shape,
                    coordinates.translatedX,
                    coordinates.translatedY);
        }
        if (orientation == PlotOrientation.HORIZONTAL) {
            return ShapeUtilities.createTranslatedShape(
                    shape,
                    coordinates.translatedY,
                    coordinates.translatedX);
        }
        return shape;
    }

    if (orientation == PlotOrientation.VERTICAL) {
        return createEntityArea(
                coordinates.translatedX, coordinates.translatedY);
    }
    if (orientation == PlotOrientation.HORIZONTAL) {
        return createEntityArea(
                coordinates.translatedY, coordinates.translatedX);
    }
    return null;
}

private Rectangle2D createEntityArea(double x, double y) {
    return new Rectangle2D.Double(x - 3.0, y - 3.0, 6.0, 6.0);
}

private void drawItemShape(Graphics2D g2,
                           Shape shape,
                           Paint seriesPaint,
                           Stroke seriesStroke) {
    Paint shapePaint = getShapePaint();
    Stroke shapeStroke = getShapeStroke();

    g2.setPaint(shapePaint != null ? shapePaint : seriesPaint);
    g2.setStroke(shapeStroke != null ? shapeStroke : seriesStroke);
    g2.draw(shape);
}

private void addItemEntity(XYItemRendererState state,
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

    String toolTip = generateToolTip(dataset, series, item);
    String url = generateItemUrl(dataset, series, item);

    entities.add(new XYItemEntity(
            shape, dataset, series, item, toolTip, url));
}

private String generateToolTip(XYDataset dataset, int series, int item) {
    XYToolTipGenerator generator = getToolTipGenerator(series, item);
    return generator != null
            ? generator.generateToolTip(dataset, series, item)
            : null;
}

private String generateItemUrl(XYDataset dataset, int series, int item) {
    return getURLGenerator() != null
            ? getURLGenerator().generateURL(dataset, series, item)
            : null;
}

private static final class ItemCoordinates {

    private final double x;
    private final double y;
    private final double previousHeight;
    private final double translatedX;
    private final double translatedY;
    private final boolean nullPoint;

    private ItemCoordinates(double x,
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