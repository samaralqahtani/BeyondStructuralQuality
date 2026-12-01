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

    Paint paint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);
    g2.setPaint(paint);
    g2.setStroke(seriesStroke);

    // Get current data point
    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    double x = x1;
    double y = Double.isNaN(y1) ? getRangeBase() : y1;
    double transX1 = domainAxis.valueToJava2D(x, dataArea, plot.getDomainAxisEdge());
    double transY1 = rangeAxis.valueToJava2D(y, dataArea, plot.getRangeAxisEdge());
    transY1 = restrictValueToDataArea(transY1, plot, dataArea);

    // Initialize polygon area if needed
    if (this.pArea == null && !Double.isNaN(y1)) {
        initializePolygonArea(plot, dataArea, transX1, orientation);
    }

    // Process previous point for step calculation
    if (item > 0) {
        processPreviousPoint(g2, plot, dataArea, dataset, series, item, 
                           x1, y1, transX1, transY1, orientation);
    }

    Shape shape = null;
    if (!Double.isNaN(y1)) {
        addToPolygon(transX1, transY1, orientation);
        
        shape = createItemShape(g2, series, item, transX1, transY1, orientation);
    }

    // Complete and render polygon area if needed
    if (shouldRenderArea(item, itemCount, y1)) {
        completeAndRenderArea(g2, plot, dataArea, transX1, orientation);
    }

    // Update crosshairs
    if (!Double.isNaN(y1)) {
        int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
        int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
        updateCrosshairValues(crosshairState, x1, y1, domainAxisIndex,
                rangeAxisIndex, transX1, transY1, orientation);
    }

    // Collect entity information
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, shape, dataset, series, item, transX1, transY1);
    }
}

private void initializePolygonArea(XYPlot plot, Rectangle2D dataArea, 
                                  double transX1, PlotOrientation orientation) {
    this.pArea = new Polygon();
    double transY2 = rangeAxis.valueToJava2D(getRangeBase(), dataArea, 
                                           plot.getRangeAxisEdge());
    transY2 = restrictValueToDataArea(transY2, plot, dataArea);
    
    if (orientation == PlotOrientation.VERTICAL) {
        this.pArea.addPoint((int) transX1, (int) transY2);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        this.pArea.addPoint((int) transY2, (int) transX1);
    }
}

private void processPreviousPoint(Graphics2D g2, XYPlot plot, Rectangle2D dataArea,
                                 XYDataset dataset, int series, int item,
                                 double x1, double y1, double transX1, double transY1,
                                 PlotOrientation orientation) {
    double x0 = dataset.getXValue(series, item - 1);
    double y0 = Double.isNaN(y1) ? y1 : dataset.getYValue(series, item - 1);
    double x = x0;
    double y = Double.isNaN(y0) ? getRangeBase() : y0;
    double transX0 = domainAxis.valueToJava2D(x, dataArea, plot.getDomainAxisEdge());
    double transY0 = rangeAxis.valueToJava2D(y, dataArea, plot.getRangeAxisEdge());
    transY0 = restrictValueToDataArea(transY0, plot, dataArea);

    if (Double.isNaN(y1)) {
        transX1 = transX0;
        transY0 = transY1;
    }
    
    if (transY0 != transY1) {
        addToPolygon(transX1, transY0, orientation);
    }
}

private void addToPolygon(double transX, double transY, PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        this.pArea.addPoint((int) transX, (int) transY);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        this.pArea.addPoint((int) transY, (int) transX);
    }
}

private Shape createItemShape(Graphics2D g2, int series, int item, 
                             double transX1, double transY1, PlotOrientation orientation) {
    Shape shape = null;
    
    if (getShapesVisible()) {
        shape = getItemShape(series, item);
        if (orientation == PlotOrientation.VERTICAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transX1, transY1);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transY1, transX1);
        }
        if (isShapesFilled()) {
            g2.fill(shape);
        } else {
            g2.draw(shape);
        }
    } else {
        if (orientation == PlotOrientation.VERTICAL) {
            shape = new Rectangle2D.Double(transX1 - 2, transY1 - 2, 4.0, 4.0);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            shape = new Rectangle2D.Double(transY1 - 2, transX1 - 2, 4.0, 4.0);
        }
    }
    
    return shape;
}

private boolean shouldRenderArea(int item, int itemCount, double y1) {
    return getPlotArea() && item > 0 && this.pArea != null 
           && (item == (itemCount - 1) || Double.isNaN(y1));
}

private void completeAndRenderArea(Graphics2D g2, XYPlot plot, Rectangle2D dataArea,
                                  double transX1, PlotOrientation orientation) {
    double transY2 = rangeAxis.valueToJava2D(getRangeBase(), dataArea,
                                           plot.getRangeAxisEdge());
    transY2 = restrictValueToDataArea(transY2, plot, dataArea);

    if (orientation == PlotOrientation.VERTICAL) {
        this.pArea.addPoint((int) transX1, (int) transY2);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        this.pArea.addPoint((int) transY2, (int) transX1);
    }

    g2.fill(this.pArea);

    if (isOutline()) {
        g2.setStroke(plot.getOutlineStroke());
        g2.setPaint(plot.getOutlinePaint());
        g2.draw(this.pArea);
    }

    this.pArea = null;
}