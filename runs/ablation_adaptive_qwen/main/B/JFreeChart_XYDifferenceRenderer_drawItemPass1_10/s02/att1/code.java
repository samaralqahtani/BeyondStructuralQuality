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
    
    Paint l_seriesPaint = getItemPaint(x_series, x_item);
    Stroke l_seriesStroke = getItemStroke(x_series, x_item);
    x_graphics.setPaint(l_seriesPaint);
    x_graphics.setStroke(l_seriesStroke);

    PlotOrientation l_orientation = x_plot.getOrientation();
    RectangleEdge l_domainAxisLocation = x_plot.getDomainAxisEdge();
    RectangleEdge l_rangeAxisLocation = x_plot.getRangeAxisEdge();

    double l_x0 = x_dataset.getXValue(x_series, x_item);
    double l_y0 = x_dataset.getYValue(x_series, x_item);
    double l_x1 = x_domainAxis.valueToJava2D(l_x0, x_dataArea, l_domainAxisLocation);
    double l_y1 = x_rangeAxis.valueToJava2D(l_y0, x_dataArea, l_rangeAxisLocation);

    Shape l_entityArea = drawShapeIfVisible(x_graphics, x_dataset, x_series, 
                                           x_item, l_x1, l_y1, l_orientation, x_dataArea);

    if (null != l_entities) {
        addEntityForItem(l_entities, l_entityArea, x_dataset, x_series, 
                        x_item, l_x1, l_y1);
    }

    drawItemLabelIfVisible(x_graphics, l_orientation, x_dataset, x_series, 
                          x_item, l_x1, l_y1);

    updateCrosshairState(x_crosshairState, x_plot, x_domainAxis, x_rangeAxis, 
                        l_x0, l_y0, l_x1, l_y1, l_orientation);

    if (shouldDrawLine(x_item)) {
        drawConnectingLine(x_graphics, x_dataset, x_series, x_item, 
                          x_dataArea, x_domainAxis, x_rangeAxis, 
                          l_orientation, l_domainAxisLocation, l_rangeAxisLocation, 
                          l_x1, l_y1);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo x_info) {
    if (null != x_info) {
        return x_info.getOwner().getEntityCollection();
    }
    return null;
}

private Shape drawShapeIfVisible(Graphics2D graphics, XYDataset dataset, 
                                int series, int item, double x, double y, 
                                PlotOrientation orientation, Rectangle2D dataArea) {
    if (!getShapesVisible()) {
        return null;
    }
    
    Shape shape = getItemShape(series, item);
    if (orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, y, x);
    } else {
        shape = ShapeUtilities.createTranslatedShape(shape, x, y);
    }
    
    if (shape.intersects(dataArea)) {
        graphics.setPaint(getItemPaint(series, item));
        graphics.fill(shape);
    }
    
    return shape;
}

private void addEntityForItem(EntityCollection entities, Shape entityArea, 
                             XYDataset dataset, int series, int item, 
                             double x, double y) {
    if (null == entityArea) {
        entityArea = new Rectangle2D.Double((x - 2), (y - 2), 4, 4);
    }
    
    String tip = generateToolTip(dataset, series, item);
    String url = generateURL(dataset, series, item);
    
    XYItemEntity entity = new XYItemEntity(entityArea, dataset, series, item, tip, url);
    entities.add(entity);
}

private String generateToolTip(XYDataset dataset, int series, int item) {
    XYToolTipGenerator tipGenerator = getToolTipGenerator(series, item);
    if (null != tipGenerator) {
        return tipGenerator.generateToolTip(dataset, series, item);
    }
    return null;
}

private String generateURL(XYDataset dataset, int series, int item) {
    XYURLGenerator urlGenerator = getURLGenerator();
    if (null != urlGenerator) {
        return urlGenerator.generateURL(dataset, series, item);
    }
    return null;
}

private void drawItemLabelIfVisible(Graphics2D graphics, PlotOrientation orientation, 
                                   XYDataset dataset, int series, int item, 
                                   double x, double y) {
    if (isItemLabelVisible(series, item)) {
        drawItemLabel(graphics, orientation, dataset, series, item, x, y, (y < 0.0));
    }
}

private void updateCrosshairState(CrosshairState crosshairState, XYPlot plot, 
                                 ValueAxis domainAxis, ValueAxis rangeAxis, 
                                 double x0, double y0, double x1, double y1, 
                                 PlotOrientation orientation) {
    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, x0, y0, domainAxisIndex, rangeAxisIndex, 
                         x1, y1, orientation);
}

private boolean shouldDrawLine(int item) {
    return item > 0;
}

private void drawConnectingLine(Graphics2D graphics, XYDataset dataset, 
                               int series, int item, Rectangle2D dataArea, 
                               ValueAxis domainAxis, ValueAxis rangeAxis, 
                               PlotOrientation orientation, 
                               RectangleEdge domainAxisLocation, 
                               RectangleEdge rangeAxisLocation, 
                               double x1, double y1) {
    double x2 = domainAxis.valueToJava2D(dataset.getXValue(series, (item - 1)), 
                                        dataArea, domainAxisLocation);
    double y2 = rangeAxis.valueToJava2D(dataset.getYValue(series, (item - 1)), 
                                        dataArea, rangeAxisLocation);

    Line2D line = createLine(orientation, x1, y1, x2, y2);
    if ((null != line) && line.intersects(dataArea)) {
        graphics.setPaint(getItemPaint(series, item));
        graphics.setStroke(getItemStroke(series, item));
        graphics.draw(line);
    }
}

private Line2D createLine(PlotOrientation orientation, double x1, double y1, 
                        double x2, double y2) {
    if (PlotOrientation.HORIZONTAL == orientation) {
        return new Line2D.Double(y1, x1, y2, x2);
    } else if (PlotOrientation.VERTICAL == orientation) {
        return new Line2D.Double(x1, y1, x2, y2);
    }
    return null;
}