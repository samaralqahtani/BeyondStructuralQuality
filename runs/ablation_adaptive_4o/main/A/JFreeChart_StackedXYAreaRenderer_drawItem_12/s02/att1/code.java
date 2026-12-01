public void drawItem(Graphics2D g2, XYItemRendererState state, Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
                     ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset, int series, int item,
                     CrosshairState crosshairState, int pass) {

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
        handleFirstPass(g2, areaState, tdataset, orientation, series, item, itemCount, x1, y1, ph1, transX1, transY1,
                        domainAxis, rangeAxis, dataArea, plot, seriesPaint, seriesStroke);
        updateCrosshairValues(crosshairState, x1, ph1 + y1, plot.getDomainAxisIndex(domainAxis),
                              plot.getRangeAxisIndex(rangeAxis), transX1, transY1, orientation);
    } else if (pass == 1) {
        handleSecondPass(g2, state, orientation, series, item, transX1, transY1, seriesPaint, seriesStroke, dataset,
                         nullPoint);
    }
}

private void handleFirstPass(Graphics2D g2, StackedXYAreaRendererState areaState, TableXYDataset tdataset,
                             PlotOrientation orientation, int series, int item, int itemCount, double x1, double y1,
                             double ph1, double transX1, double transY1, ValueAxis domainAxis, ValueAxis rangeAxis,
                             Rectangle2D dataArea, XYPlot plot, Paint seriesPaint, Stroke seriesStroke) {

    if (item == 0) initializeSeriesArea(areaState, orientation, ph1, transX1, rangeAxis, dataArea, plot);

    addPointToArea(areaState, orientation, transX1, transY1);

    if (getPlotLines() && item > 0) {
        drawConnectingLine(g2, areaState, tdataset, series, item, domainAxis, rangeAxis, dataArea, plot, orientation);
    }

    if (getPlotArea() && item > 0 && item == (itemCount - 1)) {
        finalizeSeriesArea(g2, areaState, orientation, series, ph1, transX1, rangeAxis, dataArea, plot, seriesPaint,
                           seriesStroke);
    }
}

private void initializeSeriesArea(StackedXYAreaRendererState areaState, PlotOrientation orientation, double ph1,
                                  double transX1, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    areaState.setSeriesArea(new Polygon());
    areaState.setLastSeriesPoints(areaState.getCurrentSeriesPoints());
    areaState.setCurrentSeriesPoints(new Stack<>());

    double transY2 = rangeAxis.valueToJava2D(ph1, dataArea, plot.getRangeAxisEdge());
    if (orientation == PlotOrientation.VERTICAL) {
        areaState.getSeriesArea().addPoint((int) transX1, (int) transY2);
    } else {
        areaState.getSeriesArea().addPoint((int) transY2, (int) transX1);
    }
}

private void addPointToArea(StackedXYAreaRendererState areaState, PlotOrientation orientation, double transX1,
                            double transY1) {
    if (orientation == PlotOrientation.VERTICAL) {
        Point point = new Point((int) transX1, (int) transY1);
        areaState.getSeriesArea().addPoint((int) point.getX(), (int) point.getY());
        areaState.getCurrentSeriesPoints().push(point);
    } else {
        areaState.getSeriesArea().addPoint((int) transY1, (int) transX1);
    }
}

private void drawConnectingLine(Graphics2D g2, StackedXYAreaRendererState areaState, TableXYDataset tdataset, int series,
                                int item, ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot,
                                PlotOrientation orientation) {
    double x0 = tdataset.getXValue(series, item - 1);
    double y0 = tdataset.getYValue(series, item - 1);
    double ph0 = getPreviousHeight(tdataset, series, item - 1);
    double transX0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
    double transY0 = rangeAxis.valueToJava2D(y0 + ph0, dataArea, plot.getRangeAxisEdge());

    if (orientation == PlotOrientation.VERTICAL) {
        areaState.getLine().setLine(transX0, transY0, transX1, transY1);
    } else {
        areaState.getLine().setLine(transY0, transX0, transY1, transX1);
    }
    g2.draw(areaState.getLine());
}

private void finalizeSeriesArea(Graphics2D g2, StackedXYAreaRendererState areaState, PlotOrientation orientation,
                                int series, double ph1, double transX1, ValueAxis rangeAxis, Rectangle2D dataArea,
                                XYPlot plot, Paint seriesPaint, Stroke seriesStroke) {
    double transY2 = rangeAxis.valueToJava2D(ph1, dataArea, plot.getRangeAxisEdge());
    if (orientation == PlotOrientation.VERTICAL) {
        areaState.getSeriesArea().addPoint((int) transX1, (int) transY2);
    } else {
        areaState.getSeriesArea().addPoint((int) transY2, (int) transX1);
    }

    if (series != 0) {
        Stack<Point> points = areaState.getLastSeriesPoints();
        while (!points.isEmpty()) {
            Point point = points.pop();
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

private void handleSecondPass(Graphics2D g2, XYItemRendererState state, PlotOrientation orientation, int series,
                              int item, double transX1, double transY1, Paint seriesPaint, Stroke seriesStroke,
                              XYDataset dataset, boolean nullPoint) {
    Shape shape = createShape(orientation, transX1, transY1, series, item, seriesPaint, seriesStroke, nullPoint);

    if (state.getInfo() != null) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null && shape != null && !nullPoint) {
            addEntity(entities, dataset, series, item, shape);
        }
    }
}

private Shape createShape(PlotOrientation orientation, double transX1, double transY1, int series, int item,
                          Paint seriesPaint, Stroke seriesStroke, boolean nullPoint) {
    Shape shape = getPlotShapes() ? getItemShape(series, item) : null;

    if (shape != null) {
        shape = ShapeUtilities.createTranslatedShape(shape, transX1, transY1);
        if (!nullPoint) {
            applyShapeStyle(seriesPaint, seriesStroke);
        }
    } else {
        shape = createFallbackShape(orientation, transX1, transY1);
    }
    return shape;
}

private void applyShapeStyle(Paint seriesPaint, Stroke seriesStroke) {
    if (getShapePaint() != null) {
        g2.setPaint(getShapePaint());
    } else {
        g2.setPaint(seriesPaint);
    }
    if (getShapeStroke() != null) {
        g2.setStroke(getShapeStroke());
    } else {
        g2.setStroke(seriesStroke);
    }
}

private Shape createFallbackShape(PlotOrientation orientation, double transX1, double transY1) {
    if (orientation == PlotOrientation.VERTICAL) {
        return new Rectangle2D.Double(transX1 - 3, transY1 - 3, 6.0, 6.0);
    } else {
        return new Rectangle2D.Double(transY1 - 3, transX1 - 3, 6.0, 6.0);
    }
}

private void addEntity(EntityCollection entities, XYDataset dataset, int series, int item, Shape shape) {
    String tip = null;
    XYToolTipGenerator generator = getToolTipGenerator(series, item);
    if (generator != null) {
        tip = generator.generateToolTip(dataset, series, item);
    }
    String url = getURLGenerator() != null ? getURLGenerator().generateURL(dataset, series, item) : null;
    XYItemEntity entity = new XYItemEntity(shape, dataset, series, item, tip, url);
    entities.add(entity);
}