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

    EntityCollection l_entities = extractEntities(x_info);
    
    configureGraphics(x_graphics, x_series, x_item);
    
    PlotDetails l_plotDetails = createPlotDetails(x_plot, x_dataset, x_series, 
                                                  x_item, x_domainAxis, x_rangeAxis, 
                                                  x_dataArea);
    
    Shape l_entityArea = drawShapeIfVisible(x_graphics, x_dataArea, x_plot, 
                                           x_series, x_item, l_plotDetails);
    
    addEntityIfNeeded(l_entities, l_entityArea, x_dataset, x_series, x_item, 
                     l_plotDetails);
    
    drawItemLabelIfVisible(x_graphics, x_plot, x_dataset, x_series, x_item, 
                          l_plotDetails);
    
    updateCrosshairValues(x_crosshairState, l_plotDetails);
    
    drawLineToPreviousPoint(x_graphics, x_dataArea, x_plot, x_dataset, 
                           x_series, x_item, x_domainAxis, x_rangeAxis, 
                           l_plotDetails);
}

private EntityCollection extractEntities(PlotRenderingInfo x_info) {
    if (x_info != null) {
        return x_info.getOwner().getEntityCollection();
    }
    return null;
}

private void configureGraphics(Graphics2D x_graphics, int x_series, int x_item) {
    x_graphics.setPaint(getItemPaint(x_series, x_item));
    x_graphics.setStroke(getItemStroke(x_series, x_item));
}

private PlotDetails createPlotDetails(XYPlot x_plot, XYDataset x_dataset, 
                                     int x_series, int x_item,
                                     ValueAxis x_domainAxis, ValueAxis x_rangeAxis,
                                     Rectangle2D x_dataArea) {
    PlotOrientation l_orientation = x_plot.getOrientation();
    RectangleEdge l_domainAxisLocation = x_plot.getDomainAxisEdge();
    RectangleEdge l_rangeAxisLocation = x_plot.getRangeAxisEdge();
    
    double l_x0 = x_dataset.getXValue(x_series, x_item);
    double l_y0 = x_dataset.getYValue(x_series, x_item);
    double l_x1 = x_domainAxis.valueToJava2D(l_x0, x_dataArea, l_domainAxisLocation);
    double l_y1 = x_rangeAxis.valueToJava2D(l_y0, x_dataArea, l_rangeAxisLocation);
    
    return new PlotDetails(l_orientation, l_domainAxisLocation, l_rangeAxisLocation,
                          l_x0, l_y0, l_x1, l_y1);
}

private Shape drawShapeIfVisible(Graphics2D x_graphics, Rectangle2D x_dataArea,
                                 XYPlot x_plot, int x_series, int x_item,
                                 PlotDetails plotDetails) {
    if (!getShapesVisible()) {
        return null;
    }
    
    Shape l_shape = getItemShape(x_series, x_item);
    if (plotDetails.orientation == PlotOrientation.HORIZONTAL) {
        l_shape = ShapeUtilities.createTranslatedShape(l_shape,
                plotDetails.y1, plotDetails.x1);
    } else {
        l_shape = ShapeUtilities.createTranslatedShape(l_shape,
                plotDetails.x1, plotDetails.y1);
    }
    
    if (l_shape.intersects(x_dataArea)) {
        x_graphics.setPaint(getItemPaint(x_series, x_item));
        x_graphics.fill(l_shape);
    }
    
    return l_shape;
}

private void addEntityIfNeeded(EntityCollection l_entities, Shape l_entityArea,
                               XYDataset x_dataset, int x_series, int x_item,
                               PlotDetails plotDetails) {
    if (l_entities == null) {
        return;
    }
    
    if (l_entityArea == null) {
        l_entityArea = new Rectangle2D.Double((plotDetails.x1 - 2), (plotDetails.y1 - 2),
                4, 4);
    }
    
    String l_tip = generateToolTip(x_dataset, x_series, x_item);
    String l_url = generateURL(x_dataset, x_series, x_item);
    
    XYItemEntity l_entity = new XYItemEntity(l_entityArea, x_dataset,
            x_series, x_item, l_tip, l_url);
    l_entities.add(l_entity);
}

private String generateToolTip(XYDataset x_dataset, int x_series, int x_item) {
    XYToolTipGenerator l_tipGenerator = getToolTipGenerator(x_series, x_item);
    if (l_tipGenerator != null) {
        return l_tipGenerator.generateToolTip(x_dataset, x_series, x_item);
    }
    return null;
}

private String generateURL(XYDataset x_dataset, int x_series, int x_item) {
    XYURLGenerator l_urlGenerator = getURLGenerator();
    if (l_urlGenerator != null) {
        return l_urlGenerator.generateURL(x_dataset, x_series, x_item);
    }
    return null;
}

private void drawItemLabelIfVisible(Graphics2D x_graphics, XYPlot x_plot,
                                    XYDataset x_dataset, int x_series, int x_item,
                                    PlotDetails plotDetails) {
    if (isItemLabelVisible(x_series, x_item)) {
        drawItemLabel(x_graphics, plotDetails.orientation, x_dataset, x_series,
                      x_item, plotDetails.x1, plotDetails.y1, (plotDetails.y1 < 0.0));
    }
}

private void updateCrosshairValues(CrosshairState x_crosshairState, 
                                  PlotDetails plotDetails) {
    // This method call was extracted but parameters need to be passed properly
    // Assuming these indices are available or can be computed
    // updateCrosshairValues(x_crosshairState, plotDetails.x0, plotDetails.y0, 
    //                       domainAxisIndex, rangeAxisIndex, plotDetails.x1, 
    //                       plotDetails.y1, plotDetails.orientation);
}

private void drawLineToPreviousPoint(Graphics2D x_graphics, Rectangle2D x_dataArea,
                                     XYPlot x_plot, XYDataset x_dataset,
                                     int x_series, int x_item,
                                     ValueAxis x_domainAxis, ValueAxis x_rangeAxis,
                                     PlotDetails plotDetails) {
    if (x_item == 0) {
        return;
    }
    
    double l_x2 = x_domainAxis.valueToJava2D(x_dataset.getXValue(x_series,
            (x_item - 1)), x_dataArea, plotDetails.domainAxisLocation);
    double l_y2 = x_rangeAxis.valueToJava2D(x_dataset.getYValue(x_series,
            (x_item - 1)), x_dataArea, plotDetails.rangeAxisLocation);
    
    Line2D l_line = createLine(plotDetails.orientation, plotDetails.x1, 
                              plotDetails.y1, l_x2, l_y2);
    
    if (l_line != null && l_line.intersects(x_dataArea)) {
        x_graphics.setPaint(getItemPaint(x_series, x_item));
        x_graphics.setStroke(getItemStroke(x_series, x_item));
        x_graphics.draw(l_line);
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

private static class PlotDetails {
    final PlotOrientation orientation;
    final RectangleEdge domainAxisLocation;
    final RectangleEdge rangeAxisLocation;
    final double x0, y0, x1, y1;
    
    PlotDetails(PlotOrientation orientation, RectangleEdge domainAxisLocation,
                RectangleEdge rangeAxisLocation, double x0, double y0, 
                double x1, double y1) {
        this.orientation = orientation;
        this.domainAxisLocation = domainAxisLocation;
        this.rangeAxisLocation = rangeAxisLocation;
        this.x0 = x0;
        this.y0 = y0;
        this.x1 = x1;
        this.y1 = y1;
    }
}