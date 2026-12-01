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

    if (pass == 0) {
        drawFirstPass(g2, state, dataArea, plot, domainAxis, rangeAxis, dataset, series, item, crosshairState);
    } else if (pass == 1) {
        drawSecondPass(g2, state, dataArea, plot, domainAxis, rangeAxis, dataset, series, item);
    }
}

private void drawFirstPass(Graphics2D g2, XYItemRendererState state, Rectangle2D dataArea, 
                          XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, 
                          XYDataset dataset, int series, int item, CrosshairState crosshairState) {
    
    PlotOrientation orientation = plot.getOrientation();
    StackedXYAreaRendererState areaState = (StackedXYAreaRendererState) state;
    TableXYDataset tdataset = (TableXYDataset) dataset;
    int itemCount = tdataset.getItemCount();

    DataPoint dataPoint = createDataPoint(dataset, tdataset, series, item, domainAxis, rangeAxis, dataArea, plot);
    
    if (item == 0) {
        initializeSeriesArea(areaState, dataPoint.transY2, orientation);
    }

    addPointToArea(areaState, dataPoint, orientation);
    
    if (getPlotLines() && item > 0) {
        drawConnectingLine(g2, areaState, dataset, tdataset, series, item, domainAxis, rangeAxis, dataArea, plot, orientation);
    }

    if (shouldDrawArea(item, itemCount)) {
        completeAndDrawArea(g2, areaState, dataPoint, series, orientation);
    }

    updateCrosshair(crosshairState, dataPoint, plot, orientation);
}

private void drawSecondPass(Graphics2D g2, XYItemRendererState state, Rectangle2D dataArea,
                           XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis,
                           XYDataset dataset, int series, int item) {
    
    PlotOrientation orientation = plot.getOrientation();
    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    boolean nullPoint = Double.isNaN(y1);
    if (nullPoint) {
        y1 = 0.0;
    }

    double transX1 = domainAxis.valueToJava2D(x1, dataArea, plot.getDomainAxisEdge());
    double transY1 = rangeAxis.valueToJava2D(y1, dataArea, plot.getRangeAxisEdge());

    Shape shape = createShape(g2, state, plot, transX1, transY1, series, item, nullPoint);
    collectEntities(state, shape, dataset, series, item, nullPoint);
}

private DataPoint createDataPoint(XYDataset dataset, TableXYDataset tdataset, int series, int item,
                                 ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    
    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    boolean nullPoint = Double.isNaN(y1);
    if (nullPoint) {
        y1 = 0.0;
    }

    double ph1 = getPreviousHeight(tdataset, series, item);
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, plot.getDomainAxisEdge());
    double transY1 = rangeAxis.valueToJava2D(y1 + ph1, dataArea, plot.getRangeAxisEdge());
    double transY2 = rangeAxis.valueToJava2D(ph1, dataArea, plot.getRangeAxisEdge());

    return new DataPoint(x1, y1, ph1, transX1, transY1, transY2, nullPoint);
}

private void initializeSeriesArea(StackedXYAreaRendererState areaState, double transY2, PlotOrientation orientation) {
    areaState.setSeriesArea(new Polygon());
    areaState.setLastSeriesPoints(areaState.getCurrentSeriesPoints());
    areaState.setCurrentSeriesPoints(new Stack());

    if (orientation == PlotOrientation.VERTICAL) {
        areaState.getSeriesArea().addPoint((int) areaState.getCurrentDataPoint().transX1, (int) transY2);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        areaState.getSeriesArea().addPoint((int) transY2, (int) areaState.getCurrentDataPoint().transX1);
    }
}

private void addPointToArea(StackedXYAreaRendererState areaState, DataPoint dataPoint, PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        Point point = new Point((int) dataPoint.transX1, (int) dataPoint.transY1);
        areaState.getSeriesArea().addPoint((int) point.getX(), (int) point.getY());
        areaState.getCurrentSeriesPoints().push(point);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        areaState.getSeriesArea().addPoint((int) dataPoint.transY1, (int) dataPoint.transX1);
    }
}

private void drawConnectingLine(Graphics2D g2, StackedXYAreaRendererState areaState, 
                               XYDataset dataset, TableXYDataset tdataset, int series, int item,
                               ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, 
                               XYPlot plot, PlotOrientation orientation) {
    
    double x0 = dataset.getXValue(series, item - 1);
    double y0 = dataset.getYValue(series, item - 1);
    double ph0 = getPreviousHeight(tdataset, series, item - 1);
    double transX0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
    double transY0 = rangeAxis.valueToJava2D(y0 + ph0, dataArea, plot.getRangeAxisEdge());

    if (orientation == PlotOrientation.VERTICAL) {
        areaState.getLine().setLine(transX0, transY0, areaState.getCurrentDataPoint().transX1, areaState.getCurrentDataPoint().transY1);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        areaState.getLine().setLine(transY0, transX0, areaState.getCurrentDataPoint().transY1, areaState.getCurrentDataPoint().transX1);
    }
    g2.draw(areaState.getLine());
}

private boolean shouldDrawArea(int item, int itemCount) {
    return getPlotArea() && item > 0 && item == (itemCount - 1);
}

private void completeAndDrawArea(Graphics2D g2, StackedXYAreaRendererState areaState, 
                                DataPoint dataPoint, int series, PlotOrientation orientation) {
    
    if (orientation == PlotOrientation.VERTICAL) {
        areaState.getSeriesArea().addPoint((int) dataPoint.transX1, (int) dataPoint.transY2);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        areaState.getSeriesArea().addPoint((int) dataPoint.transY2, (int) dataPoint.transX1);
    }

    if (series != 0) {
        Stack points = areaState.getLastSeriesPoints();
        while (!points.empty()) {
            Point point = (Point) points.pop();
            areaState.getSeriesArea().addPoint((int) point.getX(), (int) point.getY());
        }
    }

    Paint seriesPaint = getItemPaint(series, 0);
    Stroke seriesStroke = getItemStroke(series, 0);
    
    g2.setPaint(seriesPaint);
    g2.setStroke(seriesStroke);
    g2.fill(areaState.getSeriesArea());

    if (isOutline()) {
        g2.setStroke(lookupSeriesOutlineStroke(series));
        g2.setPaint(lookupSeriesOutlinePaint(series));
        g2.draw(areaState.getSeriesArea());
    }
}

private void updateCrosshair(CrosshairState crosshairState, DataPoint dataPoint, 
                            XYPlot plot, PlotOrientation orientation) {
    
    int domainAxisIndex = plot.getDomainAxisIndex(plot.getDomainAxis());
    int rangeAxisIndex = plot.getRangeAxisIndex(plot.getRangeAxis());
    
    updateCrosshairValues(crosshairState, dataPoint.x1, dataPoint.ph1 + dataPoint.y1, 
                         domainAxisIndex, rangeAxisIndex, dataPoint.transX1, dataPoint.transY1, orientation);
}

private Shape createShape(Graphics2D g2, XYItemRendererState state, XYPlot plot, 
                         double transX1, double transY1, int series, int item, boolean nullPoint) {
    
    Shape shape = null;
    if (getPlotShapes()) {
        shape = getItemShape(series, item);
        if (plot.getOrientation() == PlotOrientation.VERTICAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transX1, transY1);
        } else if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transY1, transX1);
        }
        
        if (!nullPoint) {
            applyShapePaintAndStroke(g2, series, item);
            g2.draw(shape);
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

private void applyShapePaintAndStroke(Graphics2D g2, int series, int item) {
    if (getShapePaint() != null) {
        g2.setPaint(getShapePaint());
    } else {
        g2.setPaint(getItemPaint(series, item));
    }
    
    if (getShapeStroke() != null) {
        g2.setStroke(getShapeStroke());
    } else {
        g2.setStroke(getItemStroke(series, item));
    }
}

private void collectEntities(XYItemRendererState state, Shape shape, XYDataset dataset, 
                             int series, int item, boolean nullPoint) {
    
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
    String tip = null;
    XYToolTipGenerator generator = getToolTipGenerator(series, item);
    if (generator != null) {
        tip = generator.generateToolTip(dataset, series, item);
    }
    return tip;
}

private String generateURL(XYDataset dataset, int series, int item) {
    String url = null;
    if (getURLGenerator() != null) {
        url = getURLGenerator().generateURL(dataset, series, item);
    }
    return url;
}

private static class DataPoint {
    final double x1, y1, ph1, transX1, transY1, transY2;
    final boolean nullPoint;
    
    DataPoint(double x1, double y1, double ph1, double transX1, double transY1, double transY2, boolean nullPoint) {
        this.x1 = x1;
        this.y1 = y1;
        this.ph1 = ph1;
        this.transX1 = transX1;
        this.transY1 = transY1;
        this.transY2 = transY2;
        this.nullPoint = nullPoint;
    }
}