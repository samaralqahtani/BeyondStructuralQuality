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

    boolean itemVisible = initializeVisibility(dataset, series, item);

    // setup for collecting optional entity info...
    Shape entityArea = null;
    EntityCollection entities = getEntityCollection(info);

    PlotOrientation orientation = plot.getOrientation();
    
    prepareGraphicsContext(g2, series, item);
    
    DataPoint dataPoint = createDataPoint(dataset, series, item);
    TransformedPoint transformedPoint = transformCoordinates(dataPoint, domainAxis, rangeAxis, dataArea, plot, orientation);

    if (getPlotLines()) {
        drawLineSegments(g2, state, dataArea, plot, dataset, series, item, 
                        dataPoint, transformedPoint, orientation);
    }

    // Early exit for invisible items after necessary path updates
    if (!itemVisible) {
        return;
    }

    entityArea = drawShapesAndImages(g2, series, item, dataArea, plot, 
                                     transformedPoint.transX1, transformedPoint.transY1, 
                                     orientation);

    // draw the item label if there is one...
    if (isItemLabelVisible(series, item)) {
        drawItemLabel(g2, orientation, dataset, series, item, 
                     transformedPoint.xx, transformedPoint.yy,
                     (dataPoint.y1 < 0.0));
    }

    updateCrosshairs(crosshairState, dataPoint, transformedPoint, plot, domainAxis, rangeAxis, orientation);

    // add an entity for the item...
    if (entities != null && isPointInRect(dataArea, transformedPoint.xx, transformedPoint.yy)) {
        addEntity(entities, entityArea, dataset, series, item, 
                 transformedPoint.xx, transformedPoint.yy);
    }
}

// Helper methods
private boolean initializeVisibility(XYDataset dataset, int series, int item) {
    boolean itemVisible = getItemVisible(series, item);
    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    if (Double.isNaN(x1) || Double.isNaN(y1)) {
        itemVisible = false;
    }
    return itemVisible;
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    if (info != null) {
        return info.getOwner().getEntityCollection();
    }
    return null;
}

private void prepareGraphicsContext(Graphics2D g2, int series, int item) {
    Paint paint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);
    g2.setPaint(paint);
    g2.setStroke(seriesStroke);
}

private DataPoint createDataPoint(XYDataset dataset, int series, int item) {
    return new DataPoint(
        dataset.getXValue(series, item),
        dataset.getYValue(series, item)
    );
}

private TransformedPoint transformCoordinates(DataPoint dataPoint, 
                                             ValueAxis domainAxis, 
                                             ValueAxis rangeAxis, 
                                             Rectangle2D dataArea, 
                                             XYPlot plot, 
                                             PlotOrientation orientation) {
    RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    
    double transX1 = domainAxis.valueToJava2D(dataPoint.x1, dataArea, xAxisLocation);
    double transY1 = rangeAxis.valueToJava2D(dataPoint.y1, dataArea, yAxisLocation);
    
    double xx = transX1;
    double yy = transY1;
    if (orientation == PlotOrientation.HORIZONTAL) {
        xx = transY1;
        yy = transX1;
    }
    
    return new TransformedPoint(transX1, transY1, xx, yy);
}

private void drawLineSegments(Graphics2D g2, 
                             XYItemRendererState state,
                             Rectangle2D dataArea,
                             XYPlot plot,
                             XYDataset dataset,
                             int series,
                             int item,
                             DataPoint dataPoint,
                             TransformedPoint transformedPoint,
                             PlotOrientation orientation) {
    
    if (this.drawSeriesLineAsPath) {
        drawPathBasedLines(g2, state, series, item, dataset, 
                          transformedPoint, orientation);
    } else if (item != 0) {
        drawDirectLines(g2, state, dataArea, plot, dataset, series, item, 
                       dataPoint, transformedPoint, orientation);
    }
}

private void drawPathBasedLines(Graphics2D g2,
                               XYItemRendererState state,
                               int series,
                               int item,
                               XYDataset dataset,
                               TransformedPoint transformedPoint,
                               PlotOrientation orientation) {
    
    State s = (State) state;
    if (s.getSeriesIndex() != series) {
        // we are starting a new series path
        s.seriesPath.reset();
        s.lastPointGood = false;
        s.setSeriesIndex(series);
    }

    // update path to reflect latest point
    if (!Double.isNaN(transformedPoint.transX1) && !Double.isNaN(transformedPoint.transY1)) {
        float x = (float) transformedPoint.transX1;
        float y = (float) transformedPoint.transY1;
        if (orientation == PlotOrientation.HORIZONTAL) {
            x = (float) transformedPoint.transY1;
            y = (float) transformedPoint.transX1;
        }
        if (s.isLastPointGood()) {
            // TODO: check threshold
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
            // draw path
            g2.setStroke(lookupSeriesStroke(series));
            g2.setPaint(lookupSeriesPaint(series));
            g2.draw(s.seriesPath);
        }
    }
}

private void drawDirectLines(Graphics2D g2,
                            XYItemRendererState state,
                            Rectangle2D dataArea,
                            XYPlot plot,
                            XYDataset dataset,
                            int series,
                            int item,
                            DataPoint dataPoint,
                            TransformedPoint transformedPoint,
                            PlotOrientation orientation) {
    
    // get the previous data point...
    double x0 = dataset.getXValue(series, item - 1);
    double y0 = dataset.getYValue(series, item - 1);
    if (Double.isNaN(x0) || Double.isNaN(y0)) {
        return;
    }
    
    if (!shouldDrawLine(plot, dataset, series, item, x0, dataPoint.x1)) {
        return;
    }
    
    ValueAxis domainAxis = plot.getDomainAxis();
    ValueAxis rangeAxis = plot.getRangeAxis();
    RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    
    double transX0 = domainAxis.valueToJava2D(x0, dataArea, xAxisLocation);
    double transY0 = rangeAxis.valueToJava2D(y0, dataArea, yAxisLocation);

    // only draw if we have good values
    if (Double.isNaN(transX0) || Double.isNaN(transY0)
        || Double.isNaN(transformedPoint.transX1) || Double.isNaN(transformedPoint.transY1)) {
        return;
    }

    if (orientation == PlotOrientation.HORIZONTAL) {
        state.workingLine.setLine(transY0, transX0,
                transformedPoint.transY1, transformedPoint.transX1);
    }
    else if (orientation == PlotOrientation.VERTICAL) {
        state.workingLine.setLine(transX0, transY0,
                transformedPoint.transX1, transformedPoint.transY1);
    }

    if (state.workingLine.intersects(dataArea)) {
        g2.draw(state.workingLine);
    }
}

private boolean shouldDrawLine(XYPlot plot, XYDataset dataset, int series, 
                               int item, double x0, double x1) {
    if (!getPlotDiscontinuous()) {
        return true;
    }
    
    // only draw a line if the gap between the current and
    // previous data point is within the threshold
    int numX = dataset.getItemCount(series);
    double minX = dataset.getXValue(series, 0);
    double maxX = dataset.getXValue(series, numX - 1);
    if (this.gapThresholdType == UnitType.ABSOLUTE) {
        return Math.abs(x1 - x0) <= this.gapThreshold;
    }
    else {
        return Math.abs(x1 - x0) <= ((maxX - minX)
            / numX * getGapThreshold());
    }
}

private Shape drawShapesAndImages(Graphics2D g2,
                                 int series,
                                 int item,
                                 Rectangle2D dataArea,
                                 XYPlot plot,
                                 double transX1,
                                 double transY1,
                                 PlotOrientation orientation) {
    
    Shape entityArea = null;
    
    if (getBaseShapesVisible()) {
        entityArea = drawShape(g2, series, item, dataArea, transX1, transY1, orientation);
    }

    if (getPlotImages()) {
        Image image = getImage(plot, series, item, transX1, transY1);
        if (image != null) {
            Point hotspot = getImageHotspot(plot, series, item, transX1,
                    transY1, image);
            g2.drawImage(image, (int) (transX1 - hotspot.getX()),
                    (int) (transY1 - hotspot.getY()), null);
            entityArea = new Rectangle2D.Double(transX1 - hotspot.getX(),
                    transY1 - hotspot.getY(), image.getWidth(null),
                    image.getHeight(null));
        }
    }
    
    return entityArea;
}

private Shape drawShape(Graphics2D g2, int series, int item, 
                       Rectangle2D dataArea, double transX1, double transY1,
                       PlotOrientation orientation) {
    
    Shape shape = getItemShape(series, item);
    if (orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, transY1, transX1);
    }
    else if (orientation == PlotOrientation.VERTICAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, transX1, transY1);
    }
    if (shape.intersects(dataArea)) {
        if (getItemShapeFilled(series, item)) {
            g2.fill(shape);
        }
        else {
            g2.draw(shape);
        }
    }
    return shape;
}

private void updateCrosshairs(CrosshairState crosshairState,
                             DataPoint dataPoint,
                             TransformedPoint transformedPoint,
                             XYPlot plot,
                             ValueAxis domainAxis,
                             ValueAxis rangeAxis,
                             PlotOrientation orientation) {
    
    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, dataPoint.x1, dataPoint.y1, domainAxisIndex,
            rangeAxisIndex, transformedPoint.transX1, transformedPoint.transY1, orientation);
}

// Helper classes
private static class DataPoint {
    final double x1;
    final double y1;
    
    DataPoint(double x1, double y1) {
        this.x1 = x1;
        this.y1 = y1;
    }
}

private static class TransformedPoint {
    final double transX1;
    final double transY1;
    final double xx;
    final double yy;
    
    TransformedPoint(double transX1, double transY1, double xx, double yy) {
        this.transX1 = transX1;
        this.transY1 = transY1;
        this.xx = xx;
        this.yy = yy;
    }
}