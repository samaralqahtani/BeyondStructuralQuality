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
    double transX = domainAxis.valueToJava2D(
            x, dataArea, plot.getDomainAxisEdge());
    double transY = rangeAxis.valueToJava2D(
            y + previousHeight, dataArea, plot.getRangeAxisEdge());

    Paint seriesPaint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);

    if (pass == 0) {
        drawAreaPass(g2, (StackedXYAreaRendererState) state, dataArea,
                plot, domainAxis, rangeAxis, dataset, tableDataset, series,
                item, orientation, transX, transY, previousHeight,
                seriesPaint, seriesStroke);

        int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
        int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
        updateCrosshairValues(crosshairState, x, previousHeight + y,
                domainAxisIndex, rangeAxisIndex, transX, transY, orientation);
    }
    else if (pass == 1) {
        drawShapePass(g2, state, dataset, series, item, orientation,
                transX, transY, nullPoint, seriesPaint, seriesStroke);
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
                          double transX,
                          double transY,
                          double previousHeight,
                          Paint seriesPaint,
                          Stroke seriesStroke) {

    if (item == 0) {
        startSeriesArea(state, rangeAxis, dataArea, plot, orientation,
                transX, previousHeight);
    }

    addSeriesPoint(state, orientation, transX, transY);

    if (getPlotLines() && item > 0) {
        drawSeriesLine(g2, state, dataArea, plot, domainAxis, rangeAxis,
                dataset, tableDataset, series, item, orientation,
                transX, transY);
    }

    int itemCount = tableDataset.getItemCount();
    if (getPlotArea() && item > 0 && item == itemCount - 1) {
        finishSeriesArea(g2, state, rangeAxis, dataArea, plot, series,
                orientation, transX, previousHeight, seriesPaint,
                seriesStroke);
    }
}

private void startSeriesArea(StackedXYAreaRendererState state,
                             ValueAxis rangeAxis,
                             Rectangle2D dataArea,
                             XYPlot plot,
                             PlotOrientation orientation,
                             double transX,
                             double previousHeight) {

    state.setSeriesArea(new Polygon());
    state.setLastSeriesPoints(state.getCurrentSeriesPoints());
    state.setCurrentSeriesPoints(new Stack());

    double baseY = rangeAxis.valueToJava2D(
            previousHeight, dataArea, plot.getRangeAxisEdge());
    addOrientedPoint(state.getSeriesArea(), orientation, transX, baseY);
}

private void addSeriesPoint(StackedXYAreaRendererState state,
                            PlotOrientation orientation,
                            double transX,
                            double transY) {

    if (orientation == PlotOrientation.VERTICAL) {
        Point point = new Point((int) transX, (int) transY);
        state.getSeriesArea().addPoint(
                (int) point.getX(), (int) point.getY());
        state.getCurrentSeriesPoints().push(point);
    }
    else if (orientation == PlotOrientation.HORIZONTAL) {
        state.getSeriesArea().addPoint((int) transY, (int) transX);
    }
}

private void drawSeriesLine(Graphics2D g2,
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
                            double transX,
                            double transY) {

    double previousX = dataset.getXValue(series, item - 1);
    double previousY = dataset.getYValue(series, item - 1);
    double previousHeight = getPreviousHeight(
            tableDataset, series, item - 1);

    double previousTransX = domainAxis.valueToJava2D(
            previousX, dataArea, plot.getDomainAxisEdge());
    double previousTransY = rangeAxis.valueToJava2D(
            previousY + previousHeight, dataArea, plot.getRangeAxisEdge());

    Line2D line = state.getLine();
    if (orientation == PlotOrientation.VERTICAL) {
        line.setLine(previousTransX, previousTransY, transX, transY);
    }
    else if (orientation == PlotOrientation.HORIZONTAL) {
        line.setLine(previousTransY, previousTransX, transY, transX);
    }
    g2.draw(line);
}

private void finishSeriesArea(Graphics2D g2,
                              StackedXYAreaRendererState state,
                              ValueAxis rangeAxis,
                              Rectangle2D dataArea,
                              XYPlot plot,
                              int series,
                              PlotOrientation orientation,
                              double transX,
                              double previousHeight,
                              Paint seriesPaint,
                              Stroke seriesStroke) {

    double baseY = rangeAxis.valueToJava2D(
            previousHeight, dataArea, plot.getRangeAxisEdge());
    addOrientedPoint(state.getSeriesArea(), orientation, transX, baseY);

    if (series != 0) {
        Stack points = state.getLastSeriesPoints();
        while (!points.empty()) {
            Point point = (Point) points.pop();
            state.getSeriesArea().addPoint(
                    (int) point.getX(), (int) point.getY());
        }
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

private void addOrientedPoint(Polygon polygon,
                              PlotOrientation orientation,
                              double transX,
                              double transY) {

    if (orientation == PlotOrientation.VERTICAL) {
        polygon.addPoint((int) transX, (int) transY);
    }
    else if (orientation == PlotOrientation.HORIZONTAL) {
        polygon.addPoint((int) transY, (int) transX);
    }
}

private void drawShapePass(Graphics2D g2,
                           XYItemRendererState state,
                           XYDataset dataset,
                           int series,
                           int item,
                           PlotOrientation orientation,
                           double transX,
                           double transY,
                           boolean nullPoint,
                           Paint seriesPaint,
                           Stroke seriesStroke) {

    Shape shape = createItemShape(
            series, item, orientation, transX, transY);

    if (getPlotShapes() && !nullPoint) {
        Paint paint = getShapePaint();
        Stroke stroke = getShapeStroke();

        g2.setPaint(paint != null ? paint : seriesPaint);
        g2.setStroke(stroke != null ? stroke : seriesStroke);
        g2.draw(shape);
    }

    addItemEntity(state, shape, dataset, series, item, nullPoint);
}

private Shape createItemShape(int series,
                              int item,
                              PlotOrientation orientation,
                              double transX,
                              double transY) {

    if (getPlotShapes()) {
        Shape shape = getItemShape(series, item);
        if (orientation == PlotOrientation.VERTICAL) {
            return ShapeUtilities.createTranslatedShape(
                    shape, transX, transY);
        }
        if (orientation == PlotOrientation.HORIZONTAL) {
            return ShapeUtilities.createTranslatedShape(
                    shape, transY, transX);
        }
        return shape;
    }

    if (orientation == PlotOrientation.VERTICAL) {
        return new Rectangle2D.Double(
                transX - 3.0, transY - 3.0, 6.0, 6.0);
    }
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                transY - 3.0, transX - 3.0, 6.0, 6.0);
    }
    return null;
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

    String tip = null;
    XYToolTipGenerator toolTipGenerator =
            getToolTipGenerator(series, item);
    if (toolTipGenerator != null) {
        tip = toolTipGenerator.generateToolTip(dataset, series, item);
    }

    String url = null;
    XYURLGenerator urlGenerator = getURLGenerator();
    if (urlGenerator != null) {
        url = urlGenerator.generateURL(dataset, series, item);
    }

    entities.add(new XYItemEntity(
            shape, dataset, series, item, tip, url));
}