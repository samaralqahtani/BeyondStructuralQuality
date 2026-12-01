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

    // Get the data point
    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    boolean nullPoint = Double.isNaN(y1);
    if (nullPoint) {
        y1 = 0.0;
    }

    // Get height adjustment based on stack and translate to Java2D values
    double ph1 = getPreviousHeight(tdataset, series, item);
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, plot.getDomainAxisEdge());
    double transY1 = rangeAxis.valueToJava2D(y1 + ph1, dataArea, plot.getRangeAxisEdge());

    // Get series Paint and Stroke
    Paint seriesPaint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);

    if (pass == 0) {
        handleFirstPass(g2, areaState, tdataset, dataset, series, item, 
                       itemCount, transX1, transY1, ph1, orientation, 
                       dataArea, plot, domainAxis, rangeAxis, 
                       seriesPaint, seriesStroke, crosshairState);
    } else if (pass == 1) {
        handleSecondPass(g2, state, dataset, series, item, transX1, transY1, 
                        orientation, nullPoint, seriesPaint, seriesStroke);
    }
}

private void handleFirstPass(Graphics2D g2, StackedXYAreaRendererState areaState,
                           TableXYDataset tdataset, XYDataset dataset,
                           int series, int item, int itemCount,
                           double transX1, double transY1, double ph1,
                           PlotOrientation orientation, Rectangle2D dataArea,
                           XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis,
                           Paint seriesPaint, Stroke seriesStroke,
                           CrosshairState crosshairState) {
    
    if (item == 0) {
        initializeSeriesArea(areaState, ph1, transX1, orientation, dataArea, 
                           plot, rangeAxis);
    }

    addCurrentPointToArea(areaState, transX1, transY1, orientation);

    if (getPlotLines() && item > 0) {
        drawLineSegment(g2, areaState, dataset, series, item, tdataset,
                       transX1, transY1, orientation, dataArea, 
                       plot, domainAxis, rangeAxis);
    }

    if (shouldFillArea(getPlotArea(), item, itemCount)) {
        completeAndFillArea(g2, areaState, series, transX1, ph1, orientation, 
                          dataArea, plot, rangeAxis, seriesPaint, seriesStroke);
    }

    updateCrosshairValues(crosshairState, dataset.getXValue(series, item), 
                         ph1 + dataset.getYValue(series, item),
                         plot.getDomainAxisIndex(domainAxis),
                         plot.getRangeAxisIndex(rangeAxis), transX1, transY1, 
                         orientation);
}

private void initializeSeriesArea(StackedXYAreaRendererState areaState,
                                double ph1, double transX1,
                                PlotOrientation orientation,
                                Rectangle2D dataArea, XYPlot plot,
                                ValueAxis rangeAxis) {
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

private void addCurrentPointToArea(StackedXYAreaRendererState areaState,
                                 double transX1, double transY1,
                                 PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        Point point = new Point((int) transX1, (int) transY1);
        areaState.getSeriesArea().addPoint((int) point.getX(), (int) point.getY());
        areaState.getCurrentSeriesPoints().push(point);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        areaState.getSeriesArea().addPoint((int) transY1, (int) transX1);
    }
}

private void drawLineSegment(Graphics2D g2, StackedXYAreaRendererState areaState,
                           XYDataset dataset, int series, int item,
                           TableXYDataset tdataset, double transX1, double transY1,
                           PlotOrientation orientation, Rectangle2D dataArea,
                           XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis) {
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

private boolean shouldFillArea(boolean plotArea, int item, int itemCount) {
    return plotArea && item > 0 && item == (itemCount - 1);
}

private void completeAndFillArea(Graphics2D g2, StackedXYAreaRendererState areaState,
                               int series, double transX1, double ph1,
                               PlotOrientation orientation, Rectangle2D dataArea,
                               XYPlot plot, ValueAxis rangeAxis,
                               Paint seriesPaint, Stroke seriesStroke) {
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

private void handleSecondPass(Graphics2D g2, XYItemRendererState state,
                             XYDataset dataset, int series, int item,
                             double transX1, double transY1,
                             PlotOrientation orientation, boolean nullPoint,
                             Paint seriesPaint, Stroke seriesStroke) {
    
    Shape shape = createShapeForPoint(dataset, series, item, transX1, transY1, 
                                     orientation, nullPoint);
    
    if (shape != null && !nullPoint) {
        drawShape(g2, shape, series, item, seriesPaint, seriesStroke);
    }

    collectEntityInformation(state, dataset, series, item, shape, nullPoint);
}

private Shape createShapeForPoint(XYDataset dataset, int series, int item,
                                double transX1, double transY1,
                                PlotOrientation orientation, boolean nullPoint) {
    Shape shape = null;
    
    if (getPlotShapes()) {
        shape = getItemShape(series, item);
        if (orientation == PlotOrientation.VERTICAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transX1, transY1);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transY1, transX1);
        }
    } else {
        if (orientation == PlotOrientation.VERTICAL) {
            shape = new Rectangle2D.Double(transX1 - 3, transY1 - 3, 6.0, 6.0);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            shape = new Rectangle2D.Double(transY1 - 3, transX1 - 3, 6.0, 6.0);
        }
    }
    
    return shape;
}

private void drawShape(Graphics2D g2, Shape shape, int series, int item,
                      Paint seriesPaint, Stroke seriesStroke) {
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

private void collectEntityInformation(XYItemRendererState state,
                                    XYDataset dataset, int series, int item,
                                    Shape shape, boolean nullPoint) {
    if (state.getInfo() != null) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null && shape != null && !nullPoint) {
            String tip = generateToolTip(dataset, series, item);
            String url = generateURL(dataset, series, item);
            XYItemEntity entity = new XYItemEntity(shape, dataset, series, item, tip, url);
            entities.add(entity);
        }
    }
}

private String generateToolTip(XYDataset dataset, int series, int item) {
    XYToolTipGenerator generator = getToolTipGenerator(series, item);
    return generator != null ? generator.generateToolTip(dataset, series, item) : null;
}

private String generateURL(XYDataset dataset, int series, int item) {
    return getURLGenerator() != null ? getURLGenerator().generateURL(dataset, series, item) : null;
}