protected void drawItemPass1(Graphics2D x_graphics,
                             Rectangle2D x_dataArea,
                             PlotRenderingInfo x_info,
                             XYPlot x_plot,
                             ValueAxis x_domainAxis,
                             ValueAxis x_rangeAxis,
                             XYDataset x_dataset,
                             int x_series,
                             int x_item,
                             CrosshairState x_crosshairState) {

    EntityCollection l_entities = getEntityCollection(x_info);
    
    configureGraphics(x_graphics, x_series, x_item);
    
    PlotDetails plotDetails = createPlotDetails(x_plot, x_domainAxis, x_rangeAxis, 
                                               x_dataArea, x_dataset, x_series, x_item);
    
    Shape l_entityArea = drawShapeIfNeeded(x_graphics, x_dataArea, plotDetails, 
                                          x_series, x_item, x_plot);
    
    addEntityIfNeeded(l_entities, l_entityArea, x_dataset, x_series, x_item, 
                      plotDetails.javaX, plotDetails.javaY);
    
    drawItemLabelIfNeeded(x_graphics, x_plot, x_dataset, x_series, x_item, 
                         plotDetails, plotDetails.javaX, plotDetails.javaY);
    
    updateCrosshairValues(x_crosshairState, plotDetails.dataX, plotDetails.dataY,
                          x_plot.getDomainAxisIndex(x_domainAxis),
                          x_plot.getRangeAxisIndex(x_rangeAxis),
                          plotDetails.javaX, plotDetails.javaY, 
                          x_plot.getOrientation());
    
    if (x_item > 0) {
        drawConnectingLine(x_graphics, x_dataArea, x_plot, x_domainAxis, x_rangeAxis,
                          x_dataset, x_series, x_item, plotDetails);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo x_info) {
    if (x_info != null) {
        return x_info.getOwner().getEntityCollection();
    }
    return null;
}

private void configureGraphics(Graphics2D graphics, int series, int item) {
    graphics.setPaint(getItemPaint(series, item));
    graphics.setStroke(getItemStroke(series, item));
}

private static class PlotDetails {
    final double dataX;
    final double dataY;
    final double javaX;
    final double javaY;
    final PlotOrientation orientation;
    final RectangleEdge domainAxisLocation;
    final RectangleEdge rangeAxisLocation;

    PlotDetails(double dataX, double dataY, double javaX, double javaY,
                 PlotOrientation orientation, RectangleEdge domainAxisLocation,
                 RectangleEdge rangeAxisLocation) {
        this.dataX = dataX;
        this.dataY = dataY;
        this.javaX = javaX;
        this.javaY = javaY;
        this.orientation = orientation;
        this.domainAxisLocation = domainAxisLocation;
        this.rangeAxisLocation = rangeAxisLocation;
    }
}

private PlotDetails createPlotDetails(XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis,
                                     Rectangle2D dataArea, XYDataset dataset,
                                     int series, int item) {
    double dataX = dataset.getXValue(series, item);
    double dataY = dataset.getYValue(series, item);
    
    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge domainAxisLocation = plot.getDomainAxisEdge();
    RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();
    
    double javaX = domainAxis.valueToJava2D(dataX, dataArea, domainAxisLocation);
    double javaY = rangeAxis.valueToJava2D(dataY, dataArea, rangeAxisLocation);
    
    return new PlotDetails(dataX, dataY, javaX, javaY, orientation, 
                          domainAxisLocation, rangeAxisLocation);
}

private Shape drawShapeIfNeeded(Graphics2D graphics, Rectangle2D dataArea,
                               PlotDetails details, int series, int item, 
                               XYPlot plot) {
    if (!getShapesVisible()) {
        return null;
    }
    
    Shape shape = getItemShape(series, item);
    if (details.orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, details.javaY, details.javaX);
    } else {
        shape = ShapeUtilities.createTranslatedShape(shape, details.javaX, details.javaY);
    }
    
    if (shape.intersects(dataArea)) {
        graphics.setPaint(getItemPaint(series, item));
        graphics.fill(shape);
    }
    
    return shape;
}

private void addEntityIfNeeded(EntityCollection entities, Shape entityArea,
                               XYDataset dataset, int series, int item,
                               double javaX, double javaY) {
    if (entities == null) {
        return;
    }
    
    if (entityArea == null) {
        entityArea = new Rectangle2D.Double(javaX - 2, javaY - 2, 4, 4);
    }
    
    String tip = generateToolTip(series, item);
    String url = generateURL(dataset, series, item);
    
    XYItemEntity entity = new XYItemEntity(entityArea, dataset, series, item, tip, url);
    entities.add(entity);
}

private String generateToolTip(int series, int item) {
    XYToolTipGenerator tipGenerator = getToolTipGenerator(series, item);
    return tipGenerator != null ? tipGenerator.generateToolTip(null, series, item) : null;
}

private String generateURL(XYDataset dataset, int series, int item) {
    XYURLGenerator urlGenerator = getURLGenerator();
    return urlGenerator != null ? urlGenerator.generateURL(dataset, series, item) : null;
}

private void drawItemLabelIfNeeded(Graphics2D graphics, XYPlot plot, XYDataset dataset,
                                  int series, int item, PlotDetails details,
                                  double javaX, double javaY) {
    if (isItemLabelVisible(series, item)) {
        drawItemLabel(graphics, plot.getOrientation(), dataset, series, item, 
                     javaX, javaY, javaY < 0.0);
    }
}

private void drawConnectingLine(Graphics2D graphics, Rectangle2D dataArea,
                                XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis,
                                XYDataset dataset, int series, int item,
                                PlotDetails currentDetails) {
    double prevDataX = dataset.getXValue(series, item - 1);
    double prevDataY = dataset.getYValue(series, item - 1);
    
    double prevJavaX = domainAxis.valueToJava2D(prevDataX, dataArea, 
                                              currentDetails.domainAxisLocation);
    double prevJavaY = rangeAxis.valueToJava2D(prevDataY, dataArea, 
                                              currentDetails.rangeAxisLocation);
    
    Line2D line = createLine(currentDetails.orientation, 
                            currentDetails.javaX, currentDetails.javaY,
                            prevJavaX, prevJavaY);
    
    if (line != null && line.intersects(dataArea)) {
        graphics.setPaint(getItemPaint(series, item));
        graphics.setStroke(getItemStroke(series, item));
        graphics.draw(line);
    }
}

private Line2D createLine(PlotOrientation orientation, double x1, double y1, 
                         double x2, double y2) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Line2D.Double(y1, x1, y2, x2);
    } else if (orientation == PlotOrientation.VERTICAL) {
        return new Line2D.Double(x1, y1, x2, y2);
    }
    return null;
}