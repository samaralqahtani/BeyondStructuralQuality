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
    boolean nullPoint = false;
    if (Double.isNaN(y1)) {
        y1 = 0.0;
        nullPoint = true;
    }

    // Get height adjustment based on stack and translate to Java2D values
    double ph1 = getPreviousHeight(tdataset, series, item);
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, plot.getDomainAxisEdge());
    double transY1 = rangeAxis.valueToJava2D(y1 + ph1, dataArea, plot.getRangeAxisEdge());

    // Get series Paint and Stroke
    Paint seriesPaint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);

    if (pass == 0) {
        handleFirstPass(g2, state, dataArea, plot, dataset, series, item, 
                       orientation, areaState, tdataset, itemCount, 
                       transX1, transY1, ph1, seriesPaint, seriesStroke, 
                       domainAxis, rangeAxis, crosshairState);
    } else if (pass == 1) {
        handleSecondPass(g2, state, plot, series, item, transX1, transY1, 
                        seriesPaint, seriesStroke, nullPoint, dataset);
    }
}

private void handleFirstPass(Graphics2D g2, XYItemRendererState state,
                           Rectangle2D dataArea, XYPlot plot, XYDataset dataset,
                           int series, int item, PlotOrientation orientation,
                           StackedXYAreaRendererState areaState,
                           TableXYDataset tdataset, int itemCount,
                           double transX1, double transY1, double ph1,
                           Paint seriesPaint, Stroke seriesStroke,
                           ValueAxis domainAxis, ValueAxis rangeAxis,
                           CrosshairState crosshairState) {
    
    if (item == 0) {
        initializeSeriesArea(areaState, dataArea, plot, ph1, transX1, orientation, rangeAxis);
    }

    addPointToArea(areaState, transX1, transY1, orientation);

    if (getPlotLines()) {
        drawConnectingLine(g2, areaState, dataset, series, item, tdataset,
                          dataArea, domainAxis, rangeAxis, orientation);
    }

    if (shouldCloseArea(getPlotArea(), item, itemCount)) {
        closeAndFillArea(g2, areaState, series, seriesPaint, seriesStroke,
                        transX1, ph1, dataArea, plot, orientation, rangeAxis);
    }

    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, dataset.getXValue(series, item),
                         ph1 + dataset.getYValue(series, item),
                         domainAxisIndex, rangeAxisIndex, transX1, transY1, orientation);
}

private void initializeSeriesArea(StackedXYAreaRendererState areaState,
                                Rectangle2D dataArea, XYPlot plot,
                                double ph1, double transX1,
                                PlotOrientation orientation,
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

private void addPointToArea(StackedXYAreaRendererState areaState,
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

private void drawConnectingLine(Graphics2D g2, StackedXYAreaRendererState areaState,
                              XYDataset dataset, int series, int item,
                              TableXYDataset tdataset, Rectangle2D dataArea,
                              ValueAxis domainAxis, ValueAxis rangeAxis,
                              PlotOrientation orientation) {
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

private void closeAndFillArea(Graphics2D g2, StackedXYAreaRendererState areaState,
                             int series, Paint seriesPaint, Stroke seriesStroke,
                             double transX1, double ph1, Rectangle2D dataArea,
                             XYPlot plot, PlotOrientation orientation,
                             ValueAxis rangeAxis) {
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
                            XYPlot plot, int series, int item,
                            double transX1, double transY1,
                            Paint seriesPaint, Stroke seriesStroke,
                            boolean nullPoint, XYDataset dataset) {
    
    Shape shape = createShape(plot, series, item, transX1, transY1, nullPoint,
                             seriesPaint, seriesStroke, g2);

    if (state.getInfo() != null) {
        collectEntityInformation(state, shape, dataset, series, item, nullPoint);
    }
}

private Shape createShape(Graphics2D g2, XYPlot plot, int series, int item,
                         double transX1, double transY1, boolean nullPoint,
                         Paint seriesPaint, Stroke seriesStroke) {
    Shape shape = null;
    
    if (getPlotShapes()) {
        shape = getItemShape(series, item);
        if (plot.getOrientation() == PlotOrientation.VERTICAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transX1, transY1);
        } else if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transY1, transX1);
        }
        
        if (!nullPoint) {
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
    } else {
        if (plot.getOrientation() == PlotOrientation.VERTICAL) {
            shape = new Rectangle2D.Double(transX1 - 3, transY1 - 3, 6.0, 6.0);
        } else if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
            shape = new Rectangle2D.Double(transY1 - 3, transX1 - 3, 6.0, 6.0);
        }
    }
    
    return shape;
}

private void collectEntityInformation(XYItemRendererState state, Shape shape,
                                    XYDataset dataset, int series, int item,
                                    boolean nullPoint) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null && shape != null && !nullPoint) {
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