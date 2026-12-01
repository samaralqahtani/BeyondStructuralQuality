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
    EntityCollection entities = getEntityCollection(info);
    PlotOrientation orientation = plot.getOrientation();

    // Setup graphics context
    setupGraphicsContext(g2, series, item);

    // Get data point coordinates
    DataPoint dataPoint = getDataPoint(dataset, series, item);
    if (dataPoint.hasInvalidCoordinates()) {
        itemVisible = false;
    }

    TransformedPoint transformedPoint = transformDataPoint(dataPoint, domainAxis, rangeAxis, dataArea, plot, orientation);

    // Draw lines if enabled
    if (getPlotLines()) {
        drawLines(g2, state, dataset, series, item, dataPoint, transformedPoint, orientation, dataArea, plot);
    }

    // Early exit for invisible items
    if (!itemVisible) {
        return;
    }

    // Draw shapes if enabled
    Shape entityArea = null;
    if (getBaseShapesVisible()) {
        entityArea = drawShape(g2, series, item, transformedPoint, dataArea, orientation);
    }

    // Draw images if enabled
    if (getPlotImages()) {
        Shape imageArea = drawImage(g2, plot, series, item, transformedPoint);
        if (entityArea == null) {
            entityArea = imageArea;
        }
    }

    // Draw labels
    drawLabelsIfVisible(g2, orientation, dataset, series, item, transformedPoint, dataPoint.y);

    // Update crosshairs
    updateCrosshairs(crosshairState, dataPoint, domainAxis, rangeAxis, transformedPoint, orientation, plot);

    // Add entity
    addEntityIfInBounds(entities, entityArea, dataset, series, item, transformedPoint);
}

// Helper methods
private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return info != null ? info.getOwner().getEntityCollection() : null;
}

private void setupGraphicsContext(Graphics2D g2, int series, int item) {
    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));
}

private DataPoint getDataPoint(XYDataset dataset, int series, int item) {
    double x = dataset.getXValue(series, item);
    double y = dataset.getYValue(series, item);
    return new DataPoint(x, y);
}

private TransformedPoint transformDataPoint(DataPoint dataPoint, ValueAxis domainAxis, ValueAxis rangeAxis, 
                                          Rectangle2D dataArea, XYPlot plot, PlotOrientation orientation) {
    RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    
    double transX = domainAxis.valueToJava2D(dataPoint.x, dataArea, xAxisLocation);
    double transY = rangeAxis.valueToJava2D(dataPoint.y, dataArea, yAxisLocation);
    
    return new TransformedPoint(transX, transY);
}

private void drawLines(Graphics2D g2, XYItemRendererState state, XYDataset dataset, int series, int item,
                      DataPoint dataPoint, TransformedPoint transformedPoint, PlotOrientation orientation,
                      Rectangle2D dataArea, XYPlot plot) {
    if (this.drawSeriesLineAsPath) {
        drawPathBasedLines(g2, state, dataset, series, item, transformedPoint, orientation);
    } else if (item != 0) {
        drawSegmentBasedLines(g2, state, dataset, series, item, dataPoint, transformedPoint, 
                             orientation, dataArea, plot);
    }
}

private void drawPathBasedLines(Graphics2D g2, XYItemRendererState state, XYDataset dataset, 
                               int series, int item, TransformedPoint transformedPoint, 
                               PlotOrientation orientation) {
    State s = (State) state;
    if (s.getSeriesIndex() != series) {
        s.seriesPath.reset();
        s.lastPointGood = false;
        s.setSeriesIndex(series);
    }

    if (!Double.isNaN(transformedPoint.x) && !Double.isNaN(transformedPoint.y)) {
        float x = (float) transformedPoint.x;
        float y = (float) transformedPoint.y;
        if (orientation == PlotOrientation.HORIZONTAL) {
            x = (float) transformedPoint.y;
            y = (float) transformedPoint.x;
        }
        if (s.isLastPointGood()) {
            s.seriesPath.lineTo(x, y);
        } else {
            s.seriesPath.moveTo(x, y);
        }
        s.setLastPointGood(true);
    } else {
        s.setLastPointGood(false);
    }
    
    if (item == dataset.getItemCount(series) - 1) {
        if (s.seriesIndex == series) {
            g2.setStroke(lookupSeriesStroke(series));
            g2.setPaint(lookupSeriesPaint(series));
            g2.draw(s.seriesPath);
        }
    }
}

private void drawSegmentBasedLines(Graphics2D g2, XYItemRendererState state, XYDataset dataset, 
                                  int series, int item, DataPoint dataPoint, TransformedPoint transformedPoint,
                                  PlotOrientation orientation, Rectangle2D dataArea, XYPlot plot) {
    double x0 = dataset.getXValue(series, item - 1);
    double y0 = dataset.getYValue(series, item - 1);
    
    if (Double.isNaN(x0) || Double.isNaN(y0)) {
        return;
    }

    if (shouldDrawLine(dataset, series, x0, dataPoint.x)) {
        drawLineSegment(g2, state, x0, y0, dataPoint, transformedPoint, orientation, dataArea, plot);
    }
}

private boolean shouldDrawLine(XYDataset dataset, int series, double x0, double x1) {
    if (!getPlotDiscontinuous()) {
        return true;
    }

    // Check gap threshold
    if (this.gapThresholdType == UnitType.ABSOLUTE) {
        return Math.abs(x1 - x0) <= this.gapThreshold;
    } else {
        int numX = dataset.getItemCount(series);
        double minX = dataset.getXValue(series, 0);
        double maxX = dataset.getXValue(series, numX - 1);
        return Math.abs(x1 - x0) <= ((maxX - minX) / numX * getGapThreshold());
    }
}

private void drawLineSegment(Graphics2D g2, XYItemRendererState state, double x0, double y0, DataPoint dataPoint,
                           TransformedPoint transformedPoint, PlotOrientation orientation, 
                           Rectangle2D dataArea, XYPlot plot) {
    RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    
    ValueAxis domainAxis = plot.getDomainAxis();
    ValueAxis rangeAxis = plot.getRangeAxis();
    
    double transX0 = domainAxis.valueToJava2D(x0, dataArea, xAxisLocation);
    double transY0 = rangeAxis.valueToJava2D(y0, dataArea, yAxisLocation);

    if (Double.isNaN(transX0) || Double.isNaN(transY0) || 
        Double.isNaN(transformedPoint.x) || Double.isNaN(transformedPoint.y)) {
        return;
    }

    if (orientation == PlotOrientation.HORIZONTAL) {
        state.workingLine.setLine(transY0, transX0, transformedPoint.y, transformedPoint.x);
    } else if (orientation == PlotOrientation.VERTICAL) {
        state.workingLine.setLine(transX0, transY0, transformedPoint.x, transformedPoint.y);
    }

    if (state.workingLine.intersects(dataArea)) {
        g2.draw(state.workingLine);
    }
}

private Shape drawShape(Graphics2D g2, int series, int item, TransformedPoint transformedPoint,
                       Rectangle2D dataArea, PlotOrientation orientation) {
    Shape shape = getItemShape(series, item);
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, transformedPoint.y, transformedPoint.x);
    } else if (orientation == PlotOrientation.VERTICAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, transformedPoint.x, transformedPoint.y);
    }
    
    if (shape.intersects(dataArea)) {
        if (getItemShapeFilled(series, item)) {
            g2.fill(shape);
        } else {
            g2.draw(shape);
        }
    }
    
    return shape;
}

private Shape drawImage(Graphics2D g2, XYPlot plot, int series, int item, TransformedPoint transformedPoint) {
    Image image = getImage(plot, series, item, transformedPoint.x, transformedPoint.y);
    if (image == null) {
        return null;
    }

    Point hotspot = getImageHotspot(plot, series, item, transformedPoint.x, transformedPoint.y, image);
    int x = (int) (transformedPoint.x - hotspot.getX());
    int y = (int) (transformedPoint.y - hotspot.getY());
    
    g2.drawImage(image, x, y, null);
    
    return new Rectangle2D.Double(x, y, image.getWidth(null), image.getHeight(null));
}

private void drawLabelsIfVisible(Graphics2D g2, PlotOrientation orientation, XYDataset dataset, 
                                int series, int item, TransformedPoint transformedPoint, double yValue) {
    if (isItemLabelVisible(series, item)) {
        double xx = transformedPoint.x;
        double yy = transformedPoint.y;
        if (orientation == PlotOrientation.HORIZONTAL) {
            xx = transformedPoint.y;
            yy = transformedPoint.x;
        }
        drawItemLabel(g2, orientation, dataset, series, item, xx, yy, (yValue < 0.0));
    }
}

private void updateCrosshairs(CrosshairState crosshairState, DataPoint dataPoint, 
                             ValueAxis domainAxis, ValueAxis rangeAxis,
                             TransformedPoint transformedPoint, PlotOrientation orientation, XYPlot plot) {
    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, dataPoint.x, dataPoint.y, domainAxisIndex,
            rangeAxisIndex, transformedPoint.x, transformedPoint.y, orientation);
}

private void addEntityIfInBounds(EntityCollection entities, Shape entityArea, 
                                XYDataset dataset, int series, int item, TransformedPoint transformedPoint) {
    if (entities != null && isPointInRect(new Rectangle2D.Double(), transformedPoint.x, transformedPoint.y)) {
        addEntity(entities, entityArea, dataset, series, item, transformedPoint.x, transformedPoint.y);
    }
}

// Helper classes
private static class DataPoint {
    final double x;
    final double y;
    
    DataPoint(double x, double y) {
        this.x = x;
        this.y = y;
    }
    
    boolean hasInvalidCoordinates() {
        return Double.isNaN(x) || Double.isNaN(y);
    }
}

private static class TransformedPoint {
    final double x;
    final double y;
    
    TransformedPoint(double x, double y) {
        this.x = x;
        this.y = y;
    }
}