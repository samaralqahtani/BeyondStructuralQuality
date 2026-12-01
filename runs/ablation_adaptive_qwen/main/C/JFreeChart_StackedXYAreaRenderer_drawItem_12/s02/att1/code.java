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

    // Get the data point...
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

    if (pass == 0) {
        handleFirstPass(g2, plot, dataset, series, item, dataArea, domainAxis, 
                       rangeAxis, areaState, orientation, transX1, transY1, ph1, 
                       itemCount, crosshairState);
    } else if (pass == 1) {
        handleSecondPass(g2, plot, dataset, series, item, dataArea, transX1, 
                        transY1, nullPoint, state, areaState);
    }
}

private void handleFirstPass(Graphics2D g2, XYPlot plot, XYDataset dataset,
                           int series, int item, Rectangle2D dataArea,
                           ValueAxis domainAxis, ValueAxis rangeAxis,
                           StackedXYAreaRendererState areaState,
                           PlotOrientation orientation, double transX1,
                           double transY1, double ph1, int itemCount,
                           CrosshairState crosshairState) {
    
    // Get series Paint and Stroke
    Paint seriesPaint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);

    if (item == 0) {
        initializeSeriesArea(areaState, plot, dataArea, rangeAxis, 
                           orientation, transX1, ph1);
    }

    addPointToArea(areaState, orientation, transX1, transY1);

    if (getPlotLines()) {
        drawLineIfNotFirstItem(g2, plot, dataset, series, item, dataArea,
                              domainAxis, rangeAxis, areaState, orientation,
                              transX1, transY1, ph1);
    }

    if (shouldDrawArea(item, itemCount)) {
        completeAndDrawArea(g2, plot, dataArea, rangeAxis, areaState, 
                          orientation, transX1, ph1, series, seriesPaint, 
                          seriesStroke);
    }

    updateCrosshair(crosshairState, dataset, series, item, ph1, 
                   plot.getOrientation(), transX1, transY1, 
                   plot.getDomainAxisIndex(domainAxis), 
                   plot.getRangeAxisIndex(rangeAxis));
}

private void initializeSeriesArea(StackedXYAreaRendererState areaState,
                                XYPlot plot, Rectangle2D dataArea,
                                ValueAxis rangeAxis, PlotOrientation orientation,
                                double transX1, double ph1) {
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

private void addPointToArea(StackedXYAreaRendererState areaState,
                          PlotOrientation orientation, double transX1, 
                          double transY1) {
    if (orientation == PlotOrientation.VERTICAL) {
        Point point = new Point((int) transX1, (int) transY1);
        areaState.getSeriesArea().addPoint((int) point.getX(), (int) point.getY());
        areaState.getCurrentSeriesPoints().push(point);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        areaState.getSeriesArea().addPoint((int) transY1, (int) transX1);
    }
}

private void drawLineIfNotFirstItem(Graphics2D g2, XYPlot plot, 
                                   XYDataset dataset, int series, int item,
                                   Rectangle2D dataArea, ValueAxis domainAxis,
                                   ValueAxis rangeAxis, 
                                   StackedXYAreaRendererState areaState,
                                   PlotOrientation orientation, double transX1,
                                   double transY1, double ph1) {
    if (item > 0) {
        double x0 = dataset.getXValue(series, item - 1);
        double y0 = dataset.getYValue(series, item - 1);
        double ph0 = getPreviousHeight((TableXYDataset) dataset, series, item - 1);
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

private boolean shouldDrawArea(int item, int itemCount) {
    return getPlotArea() && item > 0 && item == (itemCount - 1);
}

private void completeAndDrawArea(Graphics2D g2, XYPlot plot, 
                               Rectangle2D dataArea, ValueAxis rangeAxis,
                               StackedXYAreaRendererState areaState,
                               PlotOrientation orientation, double transX1,
                               double ph1, int series, Paint seriesPaint,
                               Stroke seriesStroke) {
    
    double transY2 = rangeAxis.valueToJava2D(ph1, dataArea, plot.getRangeAxisEdge());

    if (orientation == PlotOrientation.VERTICAL) {
        areaState.getSeriesArea().addPoint((int) transX1, (int) transY2);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        areaState.getSeriesArea().addPoint((int) transY2, (int) transX1);
    }

    if (series != 0) {
        addLastSeriesPoints(areaState);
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

private void addLastSeriesPoints(StackedXYAreaRendererState areaState) {
    Stack points = areaState.getLastSeriesPoints();
    while (!points.empty()) {
        Point point = (Point) points.pop();
        areaState.getSeriesArea().addPoint((int) point.getX(), (int) point.getY());
    }
}

private void updateCrosshair(CrosshairState crosshairState, XYDataset dataset,
                           int series, int item, double ph1, 
                           PlotOrientation orientation, double transX1,
                           double transY1, int domainAxisIndex, 
                           int rangeAxisIndex) {
    double yValue = ph1 + dataset.getYValue(series, item);
    updateCrosshairValues(crosshairState, dataset.getXValue(series, item), 
                         yValue, domainAxisIndex, rangeAxisIndex, 
                         transX1, transY1, orientation);
}

private void handleSecondPass(Graphics2D g2, XYPlot plot, XYDataset dataset,
                            int series, int item, Rectangle2D dataArea,
                            double transX1, double transY1, boolean nullPoint,
                            XYItemRendererState state,
                            StackedXYAreaRendererState areaState) {
    
    Shape shape = createShapeForPoint(plot, series, item, transX1, transY1, 
                                     dataArea, nullPoint);
    
    if (shape != null && !nullPoint) {
        drawShape(g2, plot, series, item, shape);
    }

    collectEntityInformation(state, shape, dataset, series, item, nullPoint);
}

private Shape createShapeForPoint(XYPlot plot, int series, int item,
                                double transX1, double transY1,
                                Rectangle2D dataArea, boolean nullPoint) {
    
    Shape shape = null;
    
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

private void drawShape(Graphics2D g2, XYPlot plot, int series, int item, 
                      Shape shape) {
    
    Paint paint = (getShapePaint() != null) ? getShapePaint() : getItemPaint(series, item);
    Stroke stroke = (getShapeStroke() != null) ? getShapeStroke() : getItemStroke(series, item);
    
    g2.setPaint(paint);
    g2.setStroke(stroke);
    g2.draw(shape);
}

private void collectEntityInformation(XYItemRendererState state, Shape shape,
                                    XYDataset dataset, int series, int item,
                                    boolean nullPoint) {
    
    if (state.getInfo() != null && shape != null && !nullPoint) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            String tip = generateToolTip(dataset, series, item);
            String url = generateURL(dataset, series, item);
            XYItemEntity entity = new XYItemEntity(shape, dataset, series, item, tip, url);
            entities.add(entity);
        }
    }
}

private String generateToolTip(XYDataset dataset, int series, int item) {
    XYToolTipGenerator generator = getToolTipGenerator(series, item);
    return (generator != null) ? generator.generateToolTip(dataset, series, item) : null;
}

private String generateURL(XYDataset dataset, int series, int item) {
    return (getURLGenerator() != null) ? getURLGenerator().generateURL(dataset, series, item) : null;
}