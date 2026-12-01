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

    boolean itemVisible = getItemVisible(series, item);
    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    
    if (Double.isNaN(x1) || Double.isNaN(y1)) {
        itemVisible = false;
    }

    // Setup for collecting optional entity info
    EntityCollection entities = getEntityCollection(info);
    PlotOrientation orientation = plot.getOrientation();
    
    // Get transformed coordinates
    TransformedPoint transformedPoint = getTransformedPoint(
        dataset, series, item, plot, domainAxis, rangeAxis, dataArea, x1, y1);

    // Handle line drawing
    if (getPlotLines()) {
        drawLines(g2, state, dataset, series, item, itemVisible, 
                  plot, domainAxis, rangeAxis, dataArea, orientation, 
                  x1, y1, transformedPoint.x, transformedPoint.y);
    }

    // Early return for invisible items
    if (!itemVisible) {
        return;
    }

    Shape entityArea = null;
    
    // Handle shape drawing
    if (getBaseShapesVisible()) {
        entityArea = drawShape(g2, dataset, series, item, orientation, 
                              transformedPoint.x, transformedPoint.y, dataArea);
    }

    // Handle image drawing
    if (getPlotImages()) {
        entityArea = drawImage(g2, plot, dataset, series, item, 
                              transformedPoint.x, transformedPoint.y, entityArea);
    }

    // Draw item labels
    drawLabels(g2, dataset, series, item, orientation, 
               transformedPoint.x, transformedPoint.y, y1);

    // Update crosshairs
    updateCrosshairs(crosshairState, plot, x1, y1, 
                     transformedPoint.x, transformedPoint.y, orientation);

    // Add entity
    addEntityIfValid(entities, entityArea, dataset, series, item, 
                     info, dataArea, orientation, transformedPoint);
}

// Helper methods to reduce complexity
private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return info != null ? info.getOwner().getEntityCollection() : null;
}

private TransformedPoint getTransformedPoint(XYDataset dataset, int series, int item,
                                            XYPlot plot, ValueAxis domainAxis, 
                                            ValueAxis rangeAxis, Rectangle2D dataArea,
                                            double x1, double y1) {
    RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    double transX1 = domainAxis.valueToJava2D(x1, dataArea, xAxisLocation);
    double transY1 = rangeAxis.valueToJava2D(y1, dataArea, yAxisLocation);
    return new TransformedPoint(transX1, transY1);
}

private void drawLines(Graphics2D g2, XYItemRendererState state, XYDataset dataset,
                      int series, int item, boolean itemVisible, XYPlot plot,
                      ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea,
                      PlotOrientation orientation, double x1, double y1, 
                      double transX1, double transY1) {
    
    if (this.drawSeriesLineAsPath) {
        drawPathBasedLines(g2, state, dataset, series, item, itemVisible,
                          orientation, transX1, transY1);
    } else if (item != 0 && itemVisible) {
        drawSegmentBasedLines(g2, state, dataset, series, item, plot,
                             domainAxis, rangeAxis, dataArea, orientation,
                             x1, y1, transX1, transY1);
    }
}

private void drawPathBasedLines(Graphics2D g2, XYItemRendererState state,
                               XYDataset dataset, int series, int item,
                               boolean itemVisible, PlotOrientation orientation,
                               double transX1, double transY1) {
    
    State s = (State) state;
    if (s.getSeriesIndex() != series) {
        s.seriesPath.reset();
        s.lastPointGood = false;
        s.setSeriesIndex(series);
    }

    if (itemVisible && !Double.isNaN(transX1) && !Double.isNaN(transY1)) {
        float x = (float) (orientation == PlotOrientation.HORIZONTAL ? transY1 : transX1);
        float y = (float) (orientation == PlotOrientation.HORIZONTAL ? transX1 : transY1);
        
        if (s.isLastPointGood()) {
            s.seriesPath.lineTo(x, y);
        } else {
            s.seriesPath.moveTo(x, y);
        }
        s.setLastPointGood(true);
    } else {
        s.setLastPointGood(false);
    }
    
    if (item == dataset.getItemCount(series) - 1 && s.seriesIndex == series) {
        g2.setStroke(lookupSeriesStroke(series));
        g2.setPaint(lookupSeriesPaint(series));
        g2.draw(s.seriesPath);
    }
}

private void drawSegmentBasedLines(Graphics2D g2, XYItemRendererState state,
                                  XYDataset dataset, int series, int item,
                                  XYPlot plot, ValueAxis domainAxis,
                                  ValueAxis rangeAxis, Rectangle2D dataArea,
                                  PlotOrientation orientation, double x1, double y1,
                                  double transX1, double transY1) {
    
    double x0 = dataset.getXValue(series, item - 1);
    double y0 = dataset.getYValue(series, item - 1);
    
    if (Double.isNaN(x0) || Double.isNaN(y0)) {
        return;
    }

    if (shouldDrawLine(dataset, series, x0, x1) && 
        isValidLineCoordinates(domainAxis, rangeAxis, dataArea, plot,
                               x0, y0, x1, y1, transX1, transY1)) {
        
        double transX0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
        double transY0 = rangeAxis.valueToJava2D(y0, dataArea, plot.getRangeAxisEdge());

        if (orientation == PlotOrientation.HORIZONTAL) {
            state.workingLine.setLine(transY0, transX0, transY1, transX1);
        } else if (orientation == PlotOrientation.VERTICAL) {
            state.workingLine.setLine(transX0, transY0, transX1, transY1);
        }

        if (state.workingLine.intersects(dataArea)) {
            applyLinePaintAndStroke(g2, series);
            g2.draw(state.workingLine);
        }
    }
}

private boolean shouldDrawLine(XYDataset dataset, int series, double x0, double x1) {
    if (!getPlotDiscontinuous()) {
        return true;
    }
    
    int numX = dataset.getItemCount(series);
    double minX = dataset.getXValue(series, 0);
    double maxX = dataset.getXValue(series, numX - 1);
    
    if (this.gapThresholdType == UnitType.ABSOLUTE) {
        return Math.abs(x1 - x0) <= this.gapThreshold;
    } else {
        return Math.abs(x1 - x0) <= ((maxX - minX) / numX * getGapThreshold());
    }
}

private boolean isValidLineCoordinates(ValueAxis domainAxis, ValueAxis rangeAxis,
                                     Rectangle2D dataArea, XYPlot plot,
                                     double x0, double y0, double x1, double y1,
                                     double transX1, double transY1) {
    
    double transX0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
    double transY0 = rangeAxis.valueToJava2D(y0, dataArea, plot.getRangeAxisEdge());
    
    return !(Double.isNaN(transX0) || Double.isNaN(transY0) ||
             Double.isNaN(transX1) || Double.isNaN(transY1));
}

private void applyLinePaintAndStroke(Graphics2D g2, int series) {
    g2.setPaint(getItemPaint(series, 0));
    g2.setStroke(getItemStroke(series, 0));
}

private Shape drawShape(Graphics2D g2, XYDataset dataset, int series, int item,
                       PlotOrientation orientation, double transX1, double transY1,
                       Rectangle2D dataArea) {
    
    Shape shape = getItemShape(series, item);
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, transY1, transX1);
    } else if (orientation == PlotOrientation.VERTICAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, transX1, transY1);
    }
    
    if (shape.intersects(dataArea)) {
        g2.setPaint(getItemPaint(series, item));
        g2.setStroke(getItemStroke(series, item));
        
        if (getItemShapeFilled(series, item)) {
            g2.fill(shape);
        } else {
            g2.draw(shape);
        }
    }
    
    return shape;
}

private Shape drawImage(Graphics2D g2, XYPlot plot, XYDataset dataset, int series, 
                       int item, double transX1, double transY1, Shape entityArea) {
    
    Image image = getImage(plot, series, item, transX1, transY1);
    if (image != null) {
        Point hotspot = getImageHotspot(plot, series, item, transX1, transY1, image);
        g2.drawImage(image, (int) (transX1 - hotspot.getX()),
                     (int) (transY1 - hotspot.getY()), null);
        
        return new Rectangle2D.Double(transX1 - hotspot.getX(),
                                      transY1 - hotspot.getY(), 
                                      image.getWidth(null),
                                      image.getHeight(null));
    }
    return entityArea;
}

private void drawLabels(Graphics2D g2, XYDataset dataset, int series, int item,
                       PlotOrientation orientation, double transX1, double transY1,
                       double y1) {
    
    if (isItemLabelVisible(series, item)) {
        drawItemLabel(g2, orientation, dataset, series, item, transX1, transY1, (y1 < 0.0));
    }
}

private void updateCrosshairs(CrosshairState crosshairState, XYPlot plot,
                             double x1, double y1, double transX1, double transY1,
                             PlotOrientation orientation) {
    
    int domainAxisIndex = plot.getDomainAxisIndex(plot.getDomainAxis());
    int rangeAxisIndex = plot.getRangeAxisIndex(plot.getRangeAxis());
    updateCrosshairValues(crosshairState, x1, y1, domainAxisIndex,
                         rangeAxisIndex, transX1, transY1, orientation);
}

private void addEntityIfValid(EntityCollection entities, Shape entityArea,
                             XYDataset dataset, int series, int item,
                             PlotRenderingInfo info, Rectangle2D dataArea,
                             PlotOrientation orientation, TransformedPoint point) {
    
    if (entities != null) {
        double xx = orientation == PlotOrientation.HORIZONTAL ? point.y : point.x;
        double yy = orientation == PlotOrientation.HORIZONTAL ? point.x : point.y;
        
        if (isPointInRect(dataArea, xx, yy)) {
            addEntity(entities, entityArea, dataset, series, item, xx, yy);
        }
    }
}

// Helper class to hold transformed coordinates
private static class TransformedPoint {
    final double x;
    final double y;
    
    TransformedPoint(double x, double y) {
        this.x = x;
        this.y = y;
    }
}