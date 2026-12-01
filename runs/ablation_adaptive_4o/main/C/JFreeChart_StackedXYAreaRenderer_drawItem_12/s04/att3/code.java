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

    PlotOrientation orientation = plot.getOrientation();
    StackedXYAreaRendererState areaState = (StackedXYAreaRendererState) state;
    TableXYDataset tdataset = (TableXYDataset) dataset;
    int itemCount = tdataset.getItemCount();

    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    boolean nullPoint = Double.isNaN(y1);
    if (nullPoint) y1 = 0.0;

    double ph1 = getPreviousHeight(tdataset, series, item);
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, plot.getDomainAxisEdge());
    double transY1 = rangeAxis.valueToJava2D(y1 + ph1, dataArea, plot.getRangeAxisEdge());

    Paint seriesPaint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);

    if (pass == 0) {
        handleFirstPass(g2, areaState, dataArea, plot, rangeAxis, tdataset, series, item, itemCount, orientation, ph1, transX1, transY1, seriesPaint, seriesStroke, crosshairState);
    } else if (pass == 1) {
        handleSecondPass(g2, state, plot, dataset, series, item, orientation, transX1, transY1, nullPoint, seriesPaint, seriesStroke);
    }
}

private void handleFirstPass(Graphics2D g2,
                             StackedXYAreaRendererState areaState,
                             Rectangle2D dataArea,
                             XYPlot plot,
                             ValueAxis rangeAxis,
                             TableXYDataset tdataset,
                             int series,
                             int item,
                             int itemCount,
                             PlotOrientation orientation,
                             double ph1,
                             double transX1,
                             double transY1,
                             Paint seriesPaint,
                             Stroke seriesStroke,
                             CrosshairState crosshairState) {

    if (item == 0) {
        initializeSeriesArea(areaState, rangeAxis, dataArea, plot, orientation, ph1, transX1);
    }

    addPointToArea(areaState, orientation, transX1, transY1);

    if (getPlotLines() && item > 0) {
        drawLineBetweenPoints(g2, areaState, tdataset, rangeAxis, dataArea, plot, series, item, orientation, transX1, transY1);
    }

    if (getPlotArea() && item > 0 && item == (itemCount - 1)) {
        finalizeSeriesArea(g2, areaState, rangeAxis, dataArea, plot, series, orientation, ph1, transX1, seriesPaint, seriesStroke);
    }

    updateCrosshairValues(crosshairState, tdataset.getXValue(series, item), ph1 + tdataset.getYValue(series, item),
            plot.getDomainAxisIndex(plot.getDomainAxis()), plot.getRangeAxisIndex(plot.getRangeAxis()), transX1, transY1, orientation);
}

private void initializeSeriesArea(StackedXYAreaRendererState areaState,
                                  ValueAxis rangeAxis,
                                  Rectangle2D dataArea,
                                  XYPlot plot,
                                  PlotOrientation orientation,
                                  double ph1,
                                  double transX1) {

    areaState.setSeriesArea(new Polygon());
    areaState.setLastSeriesPoints(areaState.getCurrentSeriesPoints());
    areaState.setCurrentSeriesPoints(new Stack());

    double transY2 = rangeAxis.valueToJava2D(ph1, dataArea, plot.getRangeAxisEdge());
    if (orientation == PlotOrientation.VERTICAL) {
        areaState.getSeriesArea().addPoint((int) transX1, (int) transY2);
    } else {
        areaState.getSeriesArea().addPoint((int) transY2, (int) transX1);
    }
}

private void addPointToArea(StackedXYAreaRendererState areaState,
                            PlotOrientation orientation,
                            double transX1,
                            double transY1) {

    if (orientation == PlotOrientation.VERTICAL) {
        Point point = new Point((int) transX1, (int) transY1);
        areaState.getSeriesArea().addPoint((int) point.getX(), (int) point.getY());
        areaState.getCurrentSeriesPoints().push(point);
    } else {
        areaState.getSeriesArea().addPoint((int) transY1, (int) transX1);
    }
}

private void drawLineBetweenPoints(Graphics2D g2,
                                   StackedXYAreaRendererState areaState,
                                   TableXYDataset tdataset,
                                   ValueAxis rangeAxis,
                                   Rectangle2D dataArea,
                                   XYPlot plot,
                                   int series,
                                   int item,
                                   PlotOrientation orientation,
                                   double transX1,
                                   double transY1) {

    double x0 = tdataset.getXValue(series, item - 1);
    double y0 = tdataset.getYValue(series, item - 1);
    double ph0 = getPreviousHeight(tdataset, series, item - 1);
    double transX0 = plot.getDomainAxis().valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
    double transY0 = rangeAxis.valueToJava2D(y0 + ph0, dataArea, plot.getRangeAxisEdge());

    if (orientation == PlotOrientation.VERTICAL) {
        areaState.getLine().setLine(transX0, transY0, transX1, transY1);
    } else {
        areaState.getLine().setLine(transY0, transX0, transY1, transX1);
    }
    g2.draw(areaState.getLine());
}

private void finalizeSeriesArea(Graphics2D g2,
                                StackedXYAreaRendererState areaState,
                                ValueAxis rangeAxis,
                                Rectangle2D dataArea,
                                XYPlot plot,
                                int series,
                                PlotOrientation orientation,
                                double ph1,
                                double transX1,
                                Paint seriesPaint,
                                Stroke seriesStroke) {

    double transY2 = rangeAxis.valueToJava2D(ph1, dataArea, plot.getRangeAxisEdge());
    if (orientation == PlotOrientation.VERTICAL) {
        areaState.getSeriesArea().addPoint((int) transX1, (int) transY2);
    } else {
        areaState.getSeriesArea().addPoint((int) transY2, (int) transX1);
    }

    if (series != 0) {
        Stack points = areaState.getLastSeriesPoints();
        while (!points.isEmpty()) {
            Point point = (Point) points.pop();
            areaState.getSeriesArea().addPoint((int) point.getX(), (int) point.getY());
        }
    }

    g2.setPaint(seriesPaint);
    g2.setStroke(seriesStroke);
    g2.fill(areaState.getSeriesArea());

    if (isOutline()) {
        g2.setStroke(lookupSeriesOutlineStroke(series));
        g2.setPaint(lookupSeriesOutlinePaint(series));
        g2.draw(areaState.getSeriesArea());
    }
}

private void handleSecondPass(Graphics2D g2,
                              XYItemRendererState state,
                              XYPlot plot,
                              XYDataset dataset,
                              int series,
                              int item,
                              PlotOrientation orientation,
                              double transX1,
                              double transY1,
                              boolean nullPoint,
                              Paint seriesPaint,
                              Stroke seriesStroke) {

    Shape shape = getShapeForItem(plot, series, item, orientation, transX1, transY1);
    if (!nullPoint) {
        g2.setPaint(getShapePaint() != null ? getShapePaint() : seriesPaint);
        g2.setStroke(getShapeStroke() != null ? getShapeStroke() : seriesStroke);
        g2.draw(shape);
    }

    collectEntityInfo(state, dataset, series, item, shape, nullPoint);
}

private Shape getShapeForItem(XYPlot plot, int series, int item, PlotOrientation orientation, double transX1, double transY1) {
    Shape shape = getItemShape(series, item);
    if (orientation == PlotOrientation.VERTICAL) {
        return ShapeUtilities.createTranslatedShape(shape, transX1, transY1);
    } else {
        return ShapeUtilities.createTranslatedShape(shape, transY1, transX1);
    }
}

private void collectEntityInfo(XYItemRendererState state,
                               XYDataset dataset,
                               int series,
                               int item,
                               Shape shape,
                               boolean nullPoint) {

    if (state.getInfo() != null && !nullPoint) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null && shape != null) {
            String tip = getToolTipGenerator(series, item) != null
                    ? getToolTipGenerator(series, item).generateToolTip(dataset, series, item)
                    : null;
            String url = getURLGenerator() != null
                    ? getURLGenerator().generateURL(dataset, series, item)
                    : null;
            entities.add(new XYItemEntity(shape, dataset, series, item, tip, url));
        }
    }
}