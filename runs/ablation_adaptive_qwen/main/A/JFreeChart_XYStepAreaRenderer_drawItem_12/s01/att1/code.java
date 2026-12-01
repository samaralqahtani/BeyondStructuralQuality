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
    int itemCount = dataset.getItemCount(series);

    prepareGraphicsContext(g2, series, item);
    
    DataPoint currentPoint = getCurrentDataPoint(dataset, domainAxis, rangeAxis, 
                                                 dataArea, plot, series, item);
    
    if (shouldInitializeArea(currentPoint.yOriginal)) {
        initializeArea(orientation, domainAxis, rangeAxis, dataArea, plot);
    }
    
    if (item > 0) {
        handlePreviousPoint(orientation, dataset, domainAxis, rangeAxis, 
                           dataArea, plot, series, item, currentPoint);
    }
    
    Shape shape = null;
    if (!Double.isNaN(currentPoint.yOriginal)) {
        shape = addCurrentPointToArea(orientation, currentPoint);
        shape = drawOrGetShape(g2, orientation, series, item, 
                              currentPoint.transX, currentPoint.transY, shape);
    }
    
    if (shouldCloseAndDrawArea(item, itemCount, currentPoint.yOriginal)) {
        closeAndDrawArea(g2, orientation, domainAxis, rangeAxis, dataArea, 
                        plot, currentPoint.transX, currentPoint.transY);
    }
    
    updateCrosshairs(crosshairState, plot, domainAxis, rangeAxis, 
                     currentPoint.xOriginal, currentPoint.yOriginal, 
                     currentPoint.transX, currentPoint.transY, orientation);
    
    collectEntityInfo(state, shape, dataset, series, item, 
                     currentPoint.transX, currentPoint.transY);
}

private void prepareGraphicsContext(Graphics2D g2, int series, int item) {
    Paint paint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);
    g2.setPaint(paint);
    g2.setStroke(seriesStroke);
}

private DataPoint getCurrentDataPoint(XYDataset dataset, ValueAxis domainAxis, 
                                    ValueAxis rangeAxis, Rectangle2D dataArea, 
                                    XYPlot plot, int series, int item) {
    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    double y = Double.isNaN(y1) ? getRangeBase() : y1;
    
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, plot.getDomainAxisEdge());
    double transY1 = rangeAxis.valueToJava2D(y, dataArea, plot.getRangeAxisEdge());
    
    transY1 = restrictValueToDataArea(transY1, plot, dataArea);
    
    return new DataPoint(x1, y1, x1, y, transX1, transY1);
}

private boolean shouldInitializeArea(double yOriginal) {
    return this.pArea == null && !Double.isNaN(yOriginal);
}

private void initializeArea(PlotOrientation orientation, ValueAxis domainAxis, 
                          ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    this.pArea = new Polygon();
    double transY = rangeAxis.valueToJava2D(getRangeBase(), dataArea, 
                                           plot.getRangeAxisEdge());
    transY = restrictValueToDataArea(transY, plot, dataArea);
    
    if (orientation == PlotOrientation.VERTICAL) {
        this.pArea.addPoint((int) 0, (int) transY);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        this.pArea.addPoint((int) transY, (int) 0);
    }
}

private void handlePreviousPoint(PlotOrientation orientation, XYDataset dataset, 
                                ValueAxis domainAxis, ValueAxis rangeAxis, 
                                Rectangle2D dataArea, XYPlot plot, 
                                int series, int item, DataPoint currentPoint) {
    double x0 = dataset.getXValue(series, item - 1);
    double y0 = dataset.getYValue(series, item - 1);
    double y = Double.isNaN(y0) ? getRangeBase() : y0;
    
    double transX0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
    double transY0 = rangeAxis.valueToJava2D(y, dataArea, plot.getRangeAxisEdge());
    transY0 = restrictValueToDataArea(transY0, plot, dataArea);
    
    if (Double.isNaN(currentPoint.yOriginal)) {
        currentPoint.transX = transX0;
        transY0 = currentPoint.transY;
    }
    
    if (transY0 != currentPoint.transY) {
        addPointToArea(orientation, transX0, transY0);
    }
}

private Shape addCurrentPointToArea(PlotOrientation orientation, DataPoint point) {
    if (orientation == PlotOrientation.VERTICAL) {
        this.pArea.addPoint((int) point.transX, (int) point.transY);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        this.pArea.addPoint((int) point.transY, (int) point.transX);
    }
    return null;
}

private Shape drawOrGetShape(Graphics2D g2, PlotOrientation orientation, 
                            int series, int item, double transX, double transY, 
                            Shape existingShape) {
    Shape shape = existingShape;
    if (getShapesVisible()) {
        shape = getItemShape(series, item);
        if (orientation == PlotOrientation.VERTICAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transX, transY);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transY, transX);
        }
        if (isShapesFilled()) {
            g2.fill(shape);
        } else {
            g2.draw(shape);
        }
    } else {
        if (orientation == PlotOrientation.VERTICAL) {
            shape = new Rectangle2D.Double(transX - 2, transY - 2, 4.0, 4.0);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            shape = new Rectangle2D.Double(transY - 2, transX - 2, 4.0, 4.0);
        }
    }
    return shape;
}

private boolean shouldCloseAndDrawArea(int item, int itemCount, double yOriginal) {
    return getPlotArea() && item > 0 && this.pArea != null 
           && (item == (itemCount - 1) || Double.isNaN(yOriginal));
}

private void closeAndDrawArea(Graphics2D g2, PlotOrientation orientation, 
                             ValueAxis domainAxis, ValueAxis rangeAxis, 
                             Rectangle2D dataArea, XYPlot plot, 
                             double transX, double transY) {
    double transYBase = rangeAxis.valueToJava2D(getRangeBase(), dataArea, 
                                               plot.getRangeAxisEdge());
    transYBase = restrictValueToDataArea(transYBase, plot, dataArea);
    
    if (orientation == PlotOrientation.VERTICAL) {
        this.pArea.addPoint((int) transX, (int) transYBase);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        this.pArea.addPoint((int) transYBase, (int) transX);
    }
    
    g2.fill(this.pArea);
    
    if (isOutline()) {
        g2.setStroke(plot.getOutlineStroke());
        g2.setPaint(plot.getOutlinePaint());
        g2.draw(this.pArea);
    }
    
    this.pArea = null;
}

private void updateCrosshairs(CrosshairState crosshairState, XYPlot plot, 
                             ValueAxis domainAxis, ValueAxis rangeAxis, 
                             double xOriginal, double yOriginal, 
                             double transX, double transY, 
                             PlotOrientation orientation) {
    if (!Double.isNaN(yOriginal)) {
        int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
        int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
        updateCrosshairValues(crosshairState, xOriginal, yOriginal, 
                             domainAxisIndex, rangeAxisIndex, 
                             transX, transY, orientation);
    }
}

private void collectEntityInfo(XYItemRendererState state, Shape shape, 
                              XYDataset dataset, int series, int item, 
                              double transX, double transY) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, shape, dataset, series, item, transX, transY);
    }
}

private void addPointToArea(PlotOrientation orientation, double transX, double transY) {
    if (orientation == PlotOrientation.VERTICAL) {
        this.pArea.addPoint((int) transX, (int) transY);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        this.pArea.addPoint((int) transY, (int) transX);
    }
}

private static class DataPoint {
    final double xOriginal;
    final double yOriginal;
    final double x;
    final double y;
    double transX;
    double transY;
    
    DataPoint(double xOriginal, double yOriginal, double x, double y, 
              double transX, double transY) {
        this.xOriginal = xOriginal;
        this.yOriginal = yOriginal;
        this.x = x;
        this.y = y;
        this.transX = transX;
        this.transY = transY;
    }
}