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
    
    DataPoint dataPoint = createDataPoint(dataset, tdataset, series, item, domainAxis, rangeAxis, dataArea);
    
    Paint seriesPaint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);

    if (item == 0) {
        initializeSeriesArea(areaState, orientation, plot, rangeAxis, dataArea, dataPoint.transX1, dataPoint.ph1);
    }

    addPointToArea(areaState, orientation, dataPoint.transX1, dataPoint.transY1);

    if (getPlotLines()) {
        drawConnectingLine(g2, areaState, dataset, tdataset, series, item, orientation, 
                          domainAxis, rangeAxis, dataArea, dataPoint.transX1, dataPoint.transY1);
    }

    if (shouldDrawArea(item, itemCount)) {
        completeAndDrawArea(g2, areaState, series, orientation, plot, rangeAxis, dataArea, 
                           dataPoint.transX1, dataPoint.ph1, seriesPaint, seriesStroke);
    }

    updateCrosshairValues(crosshairState, dataPoint.x1, dataPoint.ph1 + dataPoint.y1, 
                          plot.getDomainAxisIndex(domainAxis), plot.getRangeAxisIndex(rangeAxis), 
                          dataPoint.transX1, dataPoint.transY1, orientation);
}

private void drawSecondPass(Graphics2D g2, XYItemRendererState state, Rectangle2D dataArea, 
                           XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, 
                           XYDataset dataset, int series, int item) {
    
    PlotOrientation orientation = plot.getOrientation();
    TableXYDataset tdataset = (TableXYDataset) dataset;
    
    DataPoint dataPoint = createDataPoint(dataset, tdataset, series, item, domainAxis, rangeAxis, dataArea);
    
    if (dataPoint.nullPoint) {
        return;
    }

    Shape shape = createItemShape(plot, orientation, dataPoint.transX1, dataPoint.transY1, series, item);
    
    if (shape != null) {
        drawShape(g2, shape, series, item);
        collectEntityInfo(state, shape, dataset, series, item);
    }
}

private DataPoint createDataPoint(XYDataset dataset, TableXYDataset tdataset, int series, int item,
                                 ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea) {
    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    boolean nullPoint = Double.isNaN(y1);
    if (nullPoint) {
        y1 = 0.0;
    }
    
    double ph1 = getPreviousHeight(tdataset, series, item);
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, plot.getDomainAxisEdge());
    double transY1 = rangeAxis.valueToJava2D(y1 + ph1, dataArea, plot.getRangeAxisEdge());
    
    return new DataPoint(x1, y1, ph1, transX1, transY1, nullPoint);
}

private void initializeSeriesArea(StackedXYAreaRendererState areaState, PlotOrientation orientation,
                                 XYPlot plot, ValueAxis rangeAxis, Rectangle2D dataArea, 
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

private void addPointToArea(StackedXYAreaRendererState areaState, PlotOrientation orientation, 
                           double transX1, double transY1) {
    if (orientation == PlotOrientation.VERTICAL) {
        Point point = new Point((int) transX1, (int) transY1);
        areaState.getSeriesArea().addPoint((int) point.getX(), (int) point.getY());
        areaState.getCurrentSeriesPoints().push(point);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        areaState.getSeriesArea().addPoint((int) transY1, (int) transX1);
    }
}

private void drawConnectingLine(Graphics2D g2, StackedXYAreaRendererState areaState,
                               XYDataset dataset, TableXYDataset tdataset, int series, int item,
                               PlotOrientation orientation, ValueAxis domainAxis, ValueAxis rangeAxis,
                               Rectangle2D dataArea, double transX1, double transY1) {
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

private boolean shouldDrawArea(int item, int itemCount) {
    return getPlotArea() && item > 0 && item == (itemCount - 1);
}

private void completeAndDrawArea(Graphics2D g2, StackedXYAreaRendererState areaState, int series,
                                PlotOrientation orientation, XYPlot plot, ValueAxis rangeAxis,
                                Rectangle2D dataArea, double transX1, double ph1, 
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

private Shape createItemShape(XYPlot plot, PlotOrientation orientation, double transX1, double transY1, 
                             int series, int item) {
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

private void drawShape(Graphics2D g2, Shape shape, int series, int item) {
    Paint paint = getShapePaint() != null ? getShapePaint() : getItemPaint(series, item);
    Stroke stroke = getShapeStroke() != null ? getShapeStroke() : getItemStroke(series, item);
    
    g2.setPaint(paint);
    g2.setStroke(stroke);
    g2.draw(shape);
}

private void collectEntityInfo(XYItemRendererState state, Shape shape, XYDataset dataset, 
                               int series, int item) {
    if (state.getInfo() != null) {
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
    return generator != null ? generator.generateToolTip(dataset, series, item) : null;
}

private String generateURL(XYDataset dataset, int series, int item) {
    return getURLGenerator() != null ? getURLGenerator().generateURL(dataset, series, item) : null;
}

private static class DataPoint {
    final double x1, y1, ph1, transX1, transY1;
    final boolean nullPoint;
    
    DataPoint(double x1, double y1, double ph1, double transX1, double transY1, boolean nullPoint) {
        this.x1 = x1;
        this.y1 = y1;
        this.ph1 = ph1;
        this.transX1 = transX1;
        this.transY1 = transY1;
        this.nullPoint = nullPoint;
    }
}