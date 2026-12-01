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

    // Get series Paint and Stroke
    Paint seriesPaint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);

    if (pass == 0) {
        handleFirstPass(g2, plot, dataArea, dataset, series, item, 
                       orientation, areaState, tdataset, itemCount,
                       transX1, transY1, ph1, seriesPaint, seriesStroke,
                       domainAxis, rangeAxis, x1, y1, crosshairState);
    } else if (pass == 1) {
        handleSecondPass(g2, plot, dataArea, dataset, series, item,
                        orientation, transX1, transY1, nullPoint,
                        seriesPaint, seriesStroke, state);
    }
}

private void handleFirstPass(Graphics2D g2, XYPlot plot, Rectangle2D dataArea,
                           XYDataset dataset, int series, int item,
                           PlotOrientation orientation, 
                           StackedXYAreaRendererState areaState,
                           TableXYDataset tdataset, int itemCount,
                           double transX1, double transY1, double ph1,
                           Paint seriesPaint, Stroke seriesStroke,
                           ValueAxis domainAxis, ValueAxis rangeAxis,
                           double x1, double y1, CrosshairState crosshairState) {
    
    if (item == 0) {
        initializeSeriesArea(plot, dataArea, areaState, transX1, ph1, 
                           orientation, domainAxis, rangeAxis);
    }

    addPointToArea(plot, areaState, transX1, transY1, orientation);

    if (getPlotLines() && item > 0) {
        drawConnectingLine(g2, plot, dataArea, dataset, series, item,
                          orientation, areaState, domainAxis, rangeAxis,
                          transX1, transY1);
    }

    if (shouldDrawArea(item, itemCount)) {
        completeAndDrawArea(g2, plot, dataArea, areaState, transX1, ph1,
                          orientation, series, seriesPaint, seriesStroke);
    }

    updateCrosshairs(crosshairState, x1, ph1 + y1, transX1, transY1, 
                    plot, orientation, domainAxis, rangeAxis);
}

private void initializeSeriesArea(XYPlot plot, Rectangle2D dataArea,
                               StackedXYAreaRendererState areaState,
                               double transX1, double ph1,
                               PlotOrientation orientation,
                               ValueAxis domainAxis, ValueAxis rangeAxis) {
    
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

private void addPointToArea(XYPlot plot, StackedXYAreaRendererState areaState,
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

private void drawConnectingLine(Graphics2D g2, XYPlot plot, Rectangle2D dataArea,
                              XYDataset dataset, int series, int item,
                              PlotOrientation orientation,
                              StackedXYAreaRendererState areaState,
                              ValueAxis domainAxis, ValueAxis rangeAxis,
                              double transX1, double transY1) {
    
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

private boolean shouldDrawArea(int item, int itemCount) {
    return getPlotArea() && item > 0 && item == (itemCount - 1);
}

private void completeAndDrawArea(Graphics2D g2, XYPlot plot, Rectangle2D dataArea,
                               StackedXYAreaRendererState areaState,
                               double transX1, double ph1,
                               PlotOrientation orientation,
                               int series, Paint seriesPaint, Stroke seriesStroke) {
    
    double transY2 = plot.getRangeAxis().valueToJava2D(ph1, dataArea, 
                                                      plot.getRangeAxisEdge());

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

private void updateCrosshairs(CrosshairState crosshairState, 
                            double x1, double y1, 
                            double transX1, double transY1,
                            XYPlot plot, PlotOrientation orientation,
                            ValueAxis domainAxis, ValueAxis rangeAxis) {
    
    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, x1, y1, domainAxisIndex,
                          rangeAxisIndex, transX1, transY1, orientation);
}

private void handleSecondPass(Graphics2D g2, XYPlot plot, Rectangle2D dataArea,
                            XYDataset dataset, int series, int item,
                            PlotOrientation orientation,
                            double transX1, double transY1, boolean nullPoint,
                            Paint seriesPaint, Stroke seriesStroke,
                            XYItemRendererState state) {
    
    Shape shape = createShape(plot, series, item, transX1, transY1, 
                             orientation, nullPoint, seriesPaint, seriesStroke, g2);

    collectEntityInfo(state, shape, dataset, series, item, nullPoint);
}

private Shape createShape(XYPlot plot, int series, int item,
                         double transX1, double transY1,
                         PlotOrientation orientation, boolean nullPoint,
                         Paint seriesPaint, Stroke seriesStroke, Graphics2D g2) {
    
    Shape shape = null;
    
    if (getPlotShapes()) {
        shape = getItemShape(series, item);
        if (plot.getOrientation() == PlotOrientation.VERTICAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transX1, transY1);
        } else if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transY1, transX1);
        }
        
        if (!nullPoint) {
            applyShapePaintAndStroke(g2, seriesPaint, seriesStroke);
            g2.draw(shape);
        }
    } else {
        shape = createDefaultShape(plot.getOrientation(), transX1, transY1);
    }
    
    return shape;
}

private void applyShapePaintAndStroke(Graphics2D g2, Paint seriesPaint, Stroke seriesStroke) {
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

private Shape createDefaultShape(PlotOrientation orientation, 
                                double transX1, double transY1) {
    if (orientation == PlotOrientation.VERTICAL) {
        return new Rectangle2D.Double(transX1 - 3, transY1 - 3, 6.0, 6.0);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(transY1 - 3, transX1 - 3, 6.0, 6.0);
    }
    return null;
}

private void collectEntityInfo(XYItemRendererState state, Shape shape,
                             XYDataset dataset, int series, int item,
                             boolean nullPoint) {
    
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