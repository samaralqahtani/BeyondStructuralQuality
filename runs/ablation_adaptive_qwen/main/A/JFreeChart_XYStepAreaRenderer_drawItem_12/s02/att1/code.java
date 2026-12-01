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

    prepareGraphics(g2, series, item);
    
    DataPoint currentPoint = getCurrentDataPoint(dataset, series, item, domainAxis, rangeAxis, dataArea, plot);
    DataPoint previousPoint = getPreviousDataPoint(dataset, series, item, domainAxis, rangeAxis, dataArea, plot, currentPoint);

    handleAreaCreation(currentPoint, previousPoint, orientation, plot, dataArea, rangeAxis);
    handleStepPoints(currentPoint, previousPoint, orientation);
    Shape shape = drawDataPoint(g2, currentPoint, orientation, series, item);
    
    handleAreaCompletion(g2, currentPoint, orientation, plot, dataArea, rangeAxis, itemCount, item);
    updateCrosshairs(crosshairState, currentPoint, plot, domainAxis, rangeAxis, orientation);
    collectEntities(state, shape, dataset, series, item, currentPoint);
}

private void prepareGraphics(Graphics2D g2, int series, int item) {
    Paint paint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);
    g2.setPaint(paint);
    g2.setStroke(seriesStroke);
}

private DataPoint getCurrentDataPoint(XYDataset dataset, int series, int item, 
                                     ValueAxis domainAxis, ValueAxis rangeAxis, 
                                     Rectangle2D dataArea, XYPlot plot) {
    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    double y = Double.isNaN(y1) ? getRangeBase() : y1;
    
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, plot.getDomainAxisEdge());
    double transY1 = rangeAxis.valueToJava2D(y, dataArea, plot.getRangeAxisEdge());
    transY1 = restrictValueToDataArea(transY1, plot, dataArea);
    
    return new DataPoint(x1, y1, transX1, transY1);
}

private DataPoint getPreviousDataPoint(XYDataset dataset, int series, int item,
                                      ValueAxis domainAxis, ValueAxis rangeAxis,
                                      Rectangle2D dataArea, XYPlot plot, DataPoint currentPoint) {
    if (item <= 0) {
        return null;
    }
    
    double x0 = dataset.getXValue(series, item - 1);
    double y0 = dataset.getYValue(series, item - 1);
    double y = Double.isNaN(y0) ? getRangeBase() : y0;
    
    double transX0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
    double transY0 = rangeAxis.valueToJava2D(y, dataArea, plot.getRangeAxisEdge());
    transY0 = restrictValueToDataArea(transY0, plot, dataArea);
    
    // Handle NaN case
    if (Double.isNaN(currentPoint.y)) {
        transX0 = transY0; // This seems to be the original logic
        transY0 = currentPoint.transY;
    }
    
    return new DataPoint(x0, y0, transX0, transY0);
}

private void handleAreaCreation(DataPoint currentPoint, DataPoint previousPoint,
                               PlotOrientation orientation, XYPlot plot, 
                               Rectangle2D dataArea, ValueAxis rangeAxis) {
    if (this.pArea == null && !Double.isNaN(currentPoint.y)) {
        this.pArea = new Polygon();
        
        double transY2 = rangeAxis.valueToJava2D(getRangeBase(), dataArea, plot.getRangeAxisEdge());
        transY2 = restrictValueToDataArea(transY2, plot, dataArea);
        
        if (orientation == PlotOrientation.VERTICAL) {
            this.pArea.addPoint((int) currentPoint.transX, (int) transY2);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            this.pArea.addPoint((int) transY2, (int) currentPoint.transX);
        }
    }
}

private void handleStepPoints(DataPoint currentPoint, DataPoint previousPoint, 
                             PlotOrientation orientation) {
    if (previousPoint != null && previousPoint.transY != currentPoint.transY) {
        if (orientation == PlotOrientation.VERTICAL) {
            this.pArea.addPoint((int) currentPoint.transX, (int) previousPoint.transY);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            this.pArea.addPoint((int) previousPoint.transY, (int) currentPoint.transX);
        }
    }
}

private Shape drawDataPoint(Graphics2D g2, DataPoint currentPoint, 
                           PlotOrientation orientation, int series, int item) {
    if (Double.isNaN(currentPoint.y)) {
        return null;
    }
    
    // Add point to area
    if (orientation == PlotOrientation.VERTICAL) {
        this.pArea.addPoint((int) currentPoint.transX, (int) currentPoint.transY);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        this.pArea.addPoint((int) currentPoint.transY, (int) currentPoint.transX);
    }
    
    Shape shape = null;
    if (getShapesVisible()) {
        shape = getItemShape(series, item);
        if (orientation == PlotOrientation.VERTICAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, currentPoint.transX, currentPoint.transY);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, currentPoint.transY, currentPoint.transX);
        }
        if (isShapesFilled()) {
            g2.fill(shape);
        } else {
            g2.draw(shape);
        }
    } else {
        if (orientation == PlotOrientation.VERTICAL) {
            shape = new Rectangle2D.Double(currentPoint.transX - 2, currentPoint.transY - 2, 4.0, 4.0);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            shape = new Rectangle2D.Double(currentPoint.transY - 2, currentPoint.transX - 2, 4.0, 4.0);
        }
    }
    
    return shape;
}

private void handleAreaCompletion(Graphics2D g2, DataPoint currentPoint,
                                 PlotOrientation orientation, XYPlot plot,
                                 Rectangle2D dataArea, ValueAxis rangeAxis,
                                 int itemCount, int item) {
    if (getPlotArea() && item > 0 && this.pArea != null 
        && (item == (itemCount - 1) || Double.isNaN(currentPoint.y))) {
        
        double transY2 = rangeAxis.valueToJava2D(getRangeBase(), dataArea, plot.getRangeAxisEdge());
        transY2 = restrictValueToDataArea(transY2, plot, dataArea);
        
        if (orientation == PlotOrientation.VERTICAL) {
            this.pArea.addPoint((int) currentPoint.transX, (int) transY2);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            this.pArea.addPoint((int) transY2, (int) currentPoint.transX);
        }
        
        g2.fill(this.pArea);
        
        if (isOutline()) {
            g2.setStroke(plot.getOutlineStroke());
            g2.setPaint(plot.getOutlinePaint());
            g2.draw(this.pArea);
        }
        
        this.pArea = null;
    }
}

private void updateCrosshairs(CrosshairState crosshairState, DataPoint currentPoint,
                             XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis,
                             PlotOrientation orientation) {
    if (!Double.isNaN(currentPoint.y)) {
        int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
        int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
        updateCrosshairValues(crosshairState, currentPoint.x, currentPoint.y, 
                              domainAxisIndex, rangeAxisIndex, 
                              currentPoint.transX, currentPoint.transY, orientation);
    }
}

private void collectEntities(XYItemRendererState state, Shape shape, XYDataset dataset,
                             int series, int item, DataPoint currentPoint) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, shape, dataset, series, item, currentPoint.transX, currentPoint.transY);
    }
}

private static class DataPoint {
    final double x;
    final double y;
    final double transX;
    final double transY;
    
    DataPoint(double x, double y, double transX, double transY) {
        this.x = x;
        this.y = y;
        this.transX = transX;
        this.transY = transY;
    }
}