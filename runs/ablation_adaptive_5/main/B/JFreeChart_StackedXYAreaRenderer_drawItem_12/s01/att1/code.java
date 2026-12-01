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
    PlotOrientation orientation = plot.getOrientation();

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

    Paint seriesPaint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);

    if (pass == 0) {
        drawAreaPass(g2, (StackedXYAreaRendererState) state, dataArea,
                plot, domainAxis, rangeAxis, dataset, tableDataset, series,
                item, orientation, x, y, previousHeight, translatedX,
                translatedY, seriesPaint, seriesStroke, crosshairState);
    }
    else if (pass == 1) {
        drawShapePass(g2, state, dataset, series, item, orientation,
                translatedX, translatedY, seriesPaint, seriesStroke,
                nullPoint);
    }
}

private void drawAreaPass(Graphics2D g2,
                          StackedXYAreaRendererState state,
                          Rectangle2D dataArea,
                          XYPlot plot,
                          ValueAxis domainAxis,
                          ValueAxis rangeAxis,
                          XYDataset dataset,
                          TableXYDataset tableDataset,
                          int series,
                          int item,
                          PlotOrientation orientation,
                          double x,
                          double y,
                          double previousHeight,
                          double translatedX,
                          double translatedY,
                          Paint seriesPaint,
                          Stroke seriesStroke,
                          CrosshairState crosshairState) {

    if (item == 0) {
        initialiseSeriesArea(state, rangeAxis, dataArea, plot, orientation,
                previousHeight, translatedX);
    }

    addCurrentPoint(state, orientation, translatedX, translatedY);

    if (getPlotLines() && item > 0) {
        drawPreviousLine(g2, state, dataArea, plot, domainAxis, rangeAxis,
                dataset, tableDataset, series, item, orientation,
                translatedX, translatedY);
    }

    if (getPlotArea()
            && item > 0
            && item == tableDataset.getItemCount() - 1) {
        completeAndDrawArea(g2, state, dataArea, plot, rangeAxis, series,
                orientation, previousHeight, translatedX, seriesPaint,
                seriesStroke);
    }

    updateCrosshairValues(crosshairState, x, previousHeight + y,
            plot.getDomainAxisIndex(domainAxis),
            plot.getRangeAxisIndex(rangeAxis),
            translatedX, translatedY, orientation);
}

private void initialiseSeriesArea(StackedXYAreaRendererState state,
                                  ValueAxis rangeAxis,
                                  Rectangle2D dataArea,
                                  XYPlot plot,
                                  PlotOrientation orientation,
                                  double previousHeight,
                                  double translatedX) {

    state.setSeriesArea(new Polygon());
    state.setLastSeriesPoints(state.getCurrentSeriesPoints());
    state.setCurrentSeriesPoints(new Stack());

    double translatedBase = rangeAxis.valueToJava2D(
            previousHeight, dataArea, plot.getRangeAxisEdge());
    addAreaPoint(state.getSeriesArea(), orientation,
            translatedX, translatedBase);
}

private void addCurrentPoint(StackedXYAreaRendererState state,
                             PlotOrientation orientation,
                             double translatedX,
                             double translatedY) {

    if (orientation == PlotOrientation.VERTICAL) {
        Point point = new Point((int) translatedX, (int) translatedY);
        state.getSeriesArea().addPoint(point.x, point.y);
        state.getCurrentSeriesPoints().push(point);
    }
    else if (orientation == PlotOrientation.HORIZONTAL) {
        state.getSeriesArea().addPoint(
                (int) translatedY, (int) translatedX);
    }
}

private void drawPreviousLine(Graphics2D g2,
                              StackedXYAreaRendererState state,
                              Rectangle2D dataArea,
                              XYPlot plot,
                              ValueAxis domainAxis,
                              ValueAxis rangeAxis,
                              XYDataset dataset,
                              TableXYDataset tableDataset,
                              int series,
                              int item,
                              PlotOrientation orientation,
                              double translatedX,
                              double translatedY) {

    int previousItem = item - 1;
    double previousX = dataset.getXValue(series, previousItem);
    double previousY = dataset.getYValue(series, previousItem);
    double previousHeight = getPreviousHeight(
            tableDataset, series, previousItem);

    double translatedPreviousX = domainAxis.valueToJava2D(
            previousX, dataArea, plot.getDomainAxisEdge());
    double translatedPreviousY = rangeAxis.valueToJava2D(
            previousY + previousHeight, dataArea, plot.getRangeAxisEdge());

    Line2D line = state.getLine();
    if (orientation == PlotOrientation.VERTICAL) {
        line.setLine(translatedPreviousX, translatedPreviousY,
                translatedX, translatedY);
    }
    else if (orientation == PlotOrientation.HORIZONTAL) {
        line.setLine(translatedPreviousY, translatedPreviousX,
                translatedY, translatedX);
    }
    g2.draw(line);
}

private void completeAndDrawArea(Graphics2D g2,
                                 StackedXYAreaRendererState state,
                                 Rectangle2D dataArea,
                                 XYPlot plot,
                                 ValueAxis rangeAxis,
                                 int series,
                                 PlotOrientation orientation,
                                 double previousHeight,
                                 double translatedX,
                                 Paint seriesPaint,
                                 Stroke seriesStroke) {

    double translatedBase = rangeAxis.valueToJava2D(
            previousHeight, dataArea, plot.getRangeAxisEdge());
    addAreaPoint(state.getSeriesArea(), orientation,
            translatedX, translatedBase);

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

private void appendPreviousSeriesPoints(
        StackedXYAreaRendererState state) {

    Stack points = state.getLastSeriesPoints();
    while (!points.empty()) {
        Point point = (Point) points.pop();
        state.getSeriesArea().addPoint(point.x, point.y);
    }
}

private void addAreaPoint(Polygon area,
                          PlotOrientation orientation,
                          double translatedX,
                          double translatedY) {

    if (orientation == PlotOrientation.VERTICAL) {
        area.addPoint((int) translatedX, (int) translatedY);
    }
    else if (orientation == PlotOrientation.HORIZONTAL) {
        area.addPoint((int) translatedY, (int) translatedX);
    }
}

private void drawShapePass(Graphics2D g2,
                           XYItemRendererState state,
                           XYDataset dataset,
                           int series,
                           int item,
                           PlotOrientation orientation,
                           double translatedX,
                           double translatedY,
                           Paint seriesPaint,
                           Stroke seriesStroke,
                           boolean nullPoint) {

    Shape shape = createItemShape(series, item, orientation,
            translatedX, translatedY);

    if (getPlotShapes() && !nullPoint) {
        drawItemShape(g2, shape, seriesPaint, seriesStroke);
    }

    addItemEntity(state, shape, dataset, series, item, nullPoint);
}

private Shape createItemShape(int series,
                              int item,
                              PlotOrientation orientation,
                              double translatedX,
                              double translatedY) {

    if (getPlotShapes()) {
        Shape shape = getItemShape(series, item);
        if (orientation == PlotOrientation.VERTICAL) {
            return ShapeUtilities.createTranslatedShape(
                    shape, translatedX, translatedY);
        }
        if (orientation == PlotOrientation.HORIZONTAL) {
            return ShapeUtilities.createTranslatedShape(
                    shape, translatedY, translatedX);
        }
        return shape;
    }

    if (orientation == PlotOrientation.VERTICAL) {
        return new Rectangle2D.Double(
                translatedX - 3.0, translatedY - 3.0, 6.0, 6.0);
    }
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                translatedY - 3.0, translatedX - 3.0, 6.0, 6.0);
    }
    return null;
}

private void drawItemShape(Graphics2D g2,
                           Shape shape,
                           Paint seriesPaint,
                           Stroke seriesStroke) {

    Paint paint = getShapePaint();
    Stroke stroke = getShapeStroke();

    g2.setPaint(paint != null ? paint : seriesPaint);
    g2.setStroke(stroke != null ? stroke : seriesStroke);
    g2.draw(shape);
}

private void addItemEntity(XYItemRendererState state,
                           Shape shape,
                           XYDataset dataset,
                           int series,
                           int item,
                           boolean nullPoint) {

    if (state.getInfo() == null || shape == null || nullPoint) {
        return;
    }

    EntityCollection entities = state.getEntityCollection();
    if (entities == null) {
        return;
    }

    String toolTip = null;
    XYToolTipGenerator toolTipGenerator =
            getToolTipGenerator(series, item);
    if (toolTipGenerator != null) {
        toolTip = toolTipGenerator.generateToolTip(
                dataset, series, item);
    }

    String url = null;
    XYURLGenerator urlGenerator = getURLGenerator();
    if (urlGenerator != null) {
        url = urlGenerator.generateURL(dataset, series, item);
    }

    entities.add(new XYItemEntity(shape, dataset, series, item,
            toolTip, url));
}