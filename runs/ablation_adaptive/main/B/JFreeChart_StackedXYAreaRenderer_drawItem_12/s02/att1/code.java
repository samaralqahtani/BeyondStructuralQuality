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

    StackedXYAreaRendererState areaState = (StackedXYAreaRendererState) state;
    TableXYDataset tdataset = (TableXYDataset) dataset;
    int itemCount = tdataset.getItemCount();

    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    boolean nullPoint = Double.isNaN(y1);
    if (nullPoint) {
        y1 = 0.0;
    }

    double ph1 = getPreviousHeight(tdataset, series, item);
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, plot.getDomainAxisEdge());
    double transY1 = rangeAxis.valueToJava2D(y1 + ph1, dataArea, plot.getRangeAxisEdge());

    Paint seriesPaint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);

    if (pass == 0) {
        drawArea(g2, plot, domainAxis, rangeAxis, dataArea, series, item, itemCount, x1, y1, ph1, transX1, transY1, nullPoint, seriesPaint, seriesStroke, areaState);
    } else if (pass == 1) {
        drawShape(g2, plot, dataset, series, item, nullPoint, transX1, transY1, state);
    }
}

private void drawArea(Graphics2D g2, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, int series, int item, int itemCount, double x1, double y1, double ph1, double transX1, double transY1, boolean nullPoint, Paint seriesPaint, Stroke seriesStroke, StackedXYAreaRendererState areaState) {
    PlotOrientation orientation = plot.getOrientation();

    if (item == 0) {
        initializeArea(orientation, transX1, rangeAxis, dataArea, plot, ph1, areaState);
    }

    addPointToArea(orientation, transX1, transY1, areaState);

    if (getPlotLines()) {
        drawLine(g2, plot, domainAxis, rangeAxis, dataArea, series, item, x1, y1, ph1, transX1, transY1, areaState);
    }

    if (getPlotArea() && item > 0 && item == (itemCount - 1)) {
        completeArea(g2, plot, domainAxis, rangeAxis, dataArea, series, item, x1, y1, ph1, transX1, transY1, nullPoint, seriesPaint, seriesStroke, areaState);
    }

    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, x1, ph1 + y1, domainAxisIndex, rangeAxisIndex, transX1, transY1, orientation);
}

private void drawShape(Graphics2D g2, XYPlot plot, XYDataset dataset, int series, int item, boolean nullPoint, double transX1, double transY1, XYItemRendererState state) {
    Shape shape = getShape(plot, series, item, transX1, transY1);

    if (!nullPoint) {
        drawNonNullPoint(g2, shape);
    }

    if (state.getInfo() != null) {
        collectEntityAndToolTipInfo(state, shape, dataset, series, item);
    }
}

private void initializeArea(PlotOrientation orientation, double transX1, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot, double ph1, StackedXYAreaRendererState areaState) {
    areaState.setSeriesArea(new Polygon());
    areaState.setLastSeriesPoints(areaState.getCurrentSeriesPoints());
    areaState.setCurrentSeriesPoints(new Stack());

    double transY2 = rangeAxis.valueToJava2D(ph1, dataArea, plot.getRangeAxisEdge());

    if (orientation == PlotOrientation.VERTICAL) {
        areaState.getSeriesArea().addPoint((int) transX1, (int) transY2);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        areaState.getSeriesArea().addPoint((int) transY2, (int) transX1);
    }
}

private void addPointToArea(PlotOrientation orientation, double transX1, double transY1, StackedXYAreaRendererState areaState) {
    if (orientation == PlotOrientation.VERTICAL) {
        Point point = new Point((int) transX1, (int) transY1);
        areaState.getSeriesArea().addPoint((int) point.getX(), (int) point.getY());
        areaState.getCurrentSeriesPoints().push(point);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        areaState.getSeriesArea().addPoint((int) transY1, (int) transX1);
    }
}

private void drawLine(Graphics2D g2, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, int series, int item, double x1, double y1, double ph1, double transX1, double transY1, StackedXYAreaRendererState areaState) {
    if (item > 0) {
        double x0 = dataset.getXValue(series, item - 1);
        double y0 = dataset.getYValue(series, item - 1);
        double ph0 = getPreviousHeight(tdataset, series, item - 1);
        double transX0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
        double transY0 = rangeAxis.valueToJava2D(y0 + ph0, dataArea, plot.getRangeAxisEdge());

        if (orientation == PlotOrientation.VERTICAL) {
            areaState.getLine().setLine(transX0, transY0, transX1, transY1);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            areaState.getLine().setLine(transY0, transX0, transY1, transX1);
        }
        g2.draw(areaState.getLine());
    }
}

private void completeArea(Graphics2D g2, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, int series, int item, double x1, double y1, double ph1, double transX1, double transY1, boolean nullPoint, Paint seriesPaint, Stroke seriesStroke, StackedXYAreaRendererState areaState) {
    PlotOrientation orientation = plot.getOrientation();

    double transY2 = rangeAxis.valueToJava2D(ph1, dataArea, plot.getRangeAxisEdge());

    if (orientation == PlotOrientation.VERTICAL) {
        areaState.getSeriesArea().addPoint((int) transX1, (int) transY2);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        areaState.getSeriesArea().addPoint((int) transY2, (int) transX1);
    }

    if (series != 0) {
        Stack points = areaState.getLastSeriesPoints();
        while (!points.empty()) {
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

private Shape getShape(XYPlot plot, int series, int item, double transX1, double transY1) {
    Shape shape;
    if (getPlotShapes()) {
        shape = getItemShape(series, item);
        if (plot.getOrientation() == PlotOrientation.VERTICAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transX1, transY1);
        } else if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transY1, transX1);
        }
    } else {
        if (plot.getOrientation() == PlotOrientation.VERTICAL) {
            shape = new Rectangle2D.Double(transX1 - 3, transY1 - 3, 6.0, 6.0);
        } else if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
            shape = new Rectangle2D.Double(transY1 - 3, transX1 - 3, 6.0, 6.0);
        }
    }
    return shape;
}

private void drawNonNullPoint(Graphics2D g2, Shape shape) {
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
    g2.draw(shape);
}

private void collectEntityAndToolTipInfo(XYItemRendererState state, Shape shape, XYDataset dataset, int series, int item) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null && shape != null) {
        String tip = null;
        XYToolTipGenerator generator = getToolTipGenerator(series, item);
        if (generator != null) {
            tip = generator.generateToolTip(dataset, series, item);
        }
        String url = null;
        if (getURLGenerator() != null) {
            url = getURLGenerator().generateURL(dataset, series, item);
        }
        XYItemEntity entity = new XYItemEntity(shape, dataset, series, item, tip, url);
        entities.add(entity);
    }
}