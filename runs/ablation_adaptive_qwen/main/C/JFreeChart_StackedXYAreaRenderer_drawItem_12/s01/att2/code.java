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
        handleFirstPass(g2, plot, dataArea, areaState, dataset, series, item, 
                       tdataset, itemCount, orientation, transX1, transY1, ph1, 
                       domainAxis, rangeAxis, crosshairState, x1, y1);
    } else if (pass == 1) {
        handleSecondPass(g2, plot, state, dataset, series, item, orientation, 
                        transX1, transY1, nullPoint);
    }
}

private void handleFirstPass(Graphics2D g2, XYPlot plot, Rectangle2D dataArea,
                           StackedXYAreaRendererState areaState, XYDataset dataset,
                           int series, int item, TableXYDataset tdataset, int itemCount,
                           PlotOrientation orientation, double transX1, double transY1,
                           double ph1, ValueAxis domainAxis, ValueAxis rangeAxis,
                           CrosshairState crosshairState, double x1, double y1) {
    
    Paint seriesPaint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);

    if (item == 0) {
        initializeSeriesArea(areaState, plot, dataArea, transX1, ph1, domainAxis, rangeAxis, orientation);
    }

    addPointToArea(areaState, transX1, transY1, orientation);

    if (getPlotLines()) {
        drawLineSegment(g2, plot, dataset, series, item, tdataset, dataArea, 
                       domainAxis, rangeAxis, areaState, transX1, transY1, orientation);
    }

    if (shouldCloseArea(getPlotArea(), item, itemCount)) {
        closeAndFillArea(g2, plot, dataArea, areaState, series, seriesPaint, 
                        seriesStroke, transX1, ph1, domainAxis, rangeAxis, orientation);
    }

    updateCrosshairValues(crosshairState, plot, x1, y1, ph1, transX1, transY1, orientation);
}

private void initializeSeriesArea(StackedXYAreaRendererState areaState, XYPlot plot,
                                Rectangle2D dataArea, double transX1, double ph1,
                                ValueAxis domainAxis, ValueAxis rangeAxis,
                                PlotOrientation orientation) {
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

private void addPointToArea(StackedXYAreaRendererState areaState, double transX1, 
                          double transY1, PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        Point point = new Point((int) transX1, (int) transY1);
        areaState.getSeriesArea().addPoint((int) point.getX(), (int) point.getY());
        areaState.getCurrentSeriesPoints().push(point);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        areaState.getSeriesArea().addPoint((int) transY1, (int) transX1);
    }
}

private void drawLineSegment(Graphics2D g2, XYPlot plot, XYDataset dataset, int series, 
                            int item, TableXYDataset tdataset, Rectangle2D dataArea,
                            ValueAxis domainAxis, ValueAxis rangeAxis,
                            StackedXYAreaRendererState areaState, double transX1, 
                            double transY1, PlotOrientation orientation) {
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

private boolean shouldCloseArea(boolean plotArea, int item, int itemCount) {
    return plotArea && item > 0 && item == (itemCount - 1);
}

private void closeAndFillArea(Graphics2D g2, XYPlot plot, Rectangle2D dataArea,
                            StackedXYAreaRendererState areaState, int series,
                            Paint seriesPaint, Stroke seriesStroke,
                            double transX1, double ph1, ValueAxis domainAxis,
                            ValueAxis rangeAxis, PlotOrientation orientation) {
    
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

private void updateCrosshairValues(CrosshairState crosshairState, XYPlot plot, 
                                 double x1, double y1, double ph1, 
                                 double transX1, double transY1, PlotOrientation orientation) {
    int domainAxisIndex = plot.getDomainAxisIndex(plot.getDomainAxis());
    int rangeAxisIndex = plot.getRangeAxisIndex(plot.getRangeAxis());
    updateCrosshairValues(crosshairState, x1, ph1 + y1, domainAxisIndex,
                         rangeAxisIndex, transX1, transY1, orientation);
}

private void handleSecondPass(Graphics2D g2, XYPlot plot, XYItemRendererState state,
                            XYDataset dataset, int series, int item, 
                            PlotOrientation orientation, double transX1, 
                            double transY1, boolean nullPoint) {
    
    Shape shape = createShapeForPoint(g2, plot, series, item, orientation, 
                                     transX1, transY1, nullPoint);
    
    collectEntityInfo(state, dataset, series, item, shape, nullPoint);
}

private Shape createShapeForPoint(Graphics2D g2, XYPlot plot, int series, int item,
                                PlotOrientation orientation, double transX1, 
                                double transY1, boolean nullPoint) {
    
    Shape shape = null;
    
    if (getPlotShapes()) {
        shape = getItemShape(series, item);
        if (orientation == PlotOrientation.VERTICAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transX1, transY1);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transY1, transX1);
        }
        
        if (!nullPoint) {
            applyShapePaintAndStroke(g2, series, item);
            g2.draw(shape);
        }
    } else {
        shape = createDefaultShape(orientation, transX1, transY1);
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

private Shape createDefaultShape(PlotOrientation orientation, double transX1, double transY1) {
    if (orientation == PlotOrientation.VERTICAL) {
        return new Rectangle2D.Double(transX1 - 3, transY1 - 3, 6.0, 6.0);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(transY1 - 3, transX1 - 3, 6.0, 6.0);
    }
    return null;
}

private void collectEntityInfo(XYItemRendererState state, XYDataset dataset, 
                              int series, int item, Shape shape, boolean nullPoint) {
    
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
    XYURLGenerator urlGenerator = getURLGenerator();
    return urlGenerator != null ? urlGenerator.generateURL(dataset, series, item) : null;
}