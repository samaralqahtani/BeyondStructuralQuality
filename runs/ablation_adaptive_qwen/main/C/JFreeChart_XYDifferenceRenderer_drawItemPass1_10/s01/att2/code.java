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

    EntityCollection l_entities = null;
    if (null != x_info) {
        l_entities = x_info.getOwner().getEntityCollection();
    }
    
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

    Shape l_entityArea = null;
    if (getShapesVisible()) {
        l_entityArea = drawAndReturnShape(x_graphics, x_dataset, x_series, 
                                         x_item, l_x1, l_y1, l_orientation, x_dataArea);
    }

    // add an entity for the item...
    if (null != l_entities) {
        if (null == l_entityArea) {
            l_entityArea = new Rectangle2D.Double((l_x1 - 2), (l_y1 - 2), 4, 4);
        }
        addEntity(l_entities, l_entityArea, x_dataset, x_series, x_item, l_x0, l_y0);
    }

    // draw the item label if there is one...
    if (isItemLabelVisible(x_series, x_item)) {
        drawItemLabel(x_graphics, l_orientation, x_dataset, x_series,
                      x_item, l_x1, l_y1, (l_y1 < 0.0));
    }

    int l_domainAxisIndex = x_plot.getDomainAxisIndex(x_domainAxis);
    int l_rangeAxisIndex = x_plot.getRangeAxisIndex(x_rangeAxis);
    updateCrosshairValues(x_crosshairState, l_x0, l_y0, l_domainAxisIndex,
                          l_rangeAxisIndex, l_x1, l_y1, l_orientation);

    if (0 == x_item) {
        return;
    }

    drawConnectingLine(x_graphics, x_dataset, x_series, x_item, x_dataArea,
                     x_domainAxis, x_rangeAxis, l_orientation, l_domainAxisLocation, 
                     l_rangeAxisLocation, l_x1, l_y1);
}

private Shape drawAndReturnShape(Graphics2D graphics, XYDataset dataset, 
                                int series, int item, double x, double y,
                                PlotOrientation orientation, Rectangle2D dataArea) {
    Shape shape = getItemShape(series, item);
    if (PlotOrientation.HORIZONTAL == orientation) {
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

protected void addEntity(EntityCollection entities, Shape entityArea, 
                      XYDataset dataset, int series, int item, 
                      double x, double y) {
    if (null == entityArea) {
        entityArea = new Rectangle2D.Double((x - 2), (y - 2), 4, 4);
    }
    
    String tip = null;
    XYToolTipGenerator tipGenerator = getToolTipGenerator(series, item);
    if (null != tipGenerator) {
        tip = tipGenerator.generateToolTip(dataset, series, item);
    }
    
    String url = null;
    XYURLGenerator urlGenerator = getURLGenerator();
    if (null != urlGenerator) {
        url = urlGenerator.generateURL(dataset, series, item);
    }
    
    XYItemEntity entity = new XYItemEntity(entityArea, dataset, series, item, tip, url);
    entities.add(entity);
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

    Line2D line = null;
    if (PlotOrientation.HORIZONTAL == orientation) {
        line = new Line2D.Double(y1, x1, y2, x2);
    } else if (PlotOrientation.VERTICAL == orientation) {
        line = new Line2D.Double(x1, y1, x2, y2);
    }

    if ((null != line) && line.intersects(dataArea)) {
        graphics.setPaint(getItemPaint(series, item));
        graphics.setStroke(getItemStroke(series, item));
        graphics.draw(line);
    }
}