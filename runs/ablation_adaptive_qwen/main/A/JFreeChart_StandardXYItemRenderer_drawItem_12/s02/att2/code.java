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

    boolean itemVisible = prepareItemVisibility(dataset, series, item);

    // setup for collecting optional entity info...
    Shape entityArea = null;
    EntityCollection entities = getEntityCollection(info);

    PlotOrientation orientation = plot.getOrientation();
    configureGraphics(g2, series, item);

    DataPoint dataPoint = extractDataPoint(dataset, series, item);
    if (!dataPoint.isValid()) {
        itemVisible = false;
    }

    AxisEdges axisEdges = getAxisEdges(plot);
    TransformedPoint transformedPoint = transformDataPoint(dataPoint, domainAxis, rangeAxis, dataArea, axisEdges);

    if (getPlotLines()) {
        handleLineDrawing(g2, state, plot, dataset, series, item, dataPoint, transformedPoint, orientation);
    }

    if (!itemVisible) {
        return;
    }

    if (getBaseShapesVisible()) {
        entityArea = drawShape(g2, series, item, transformedPoint, dataArea, orientation);
    }

    if (getPlotImages()) {
        entityArea = drawImage(g2, plot, series, item, transformedPoint, entityArea);
    }

    TransformedPoint orientedPoint = applyOrientation(transformedPoint, orientation);
    
    if (isItemLabelVisible(series, item)) {
        drawItemLabel(g2, orientation, dataset, series, item, orientedPoint.x, orientedPoint.y, (dataPoint.y < 0.0));
    }

    updateCrosshairAndAddEntity(info, crosshairState, dataPoint, transformedPoint, orientedPoint, 
                               plot, domainAxis, rangeAxis, dataset, series, item, entityArea, dataArea);
}

// Helper methods extracted for better readability and maintainability

private boolean prepareItemVisibility(XYDataset dataset, int series, int item) {
    return getItemVisible(series, item);
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    if (info != null) {
        return info.getOwner().getEntityCollection();
    }
    return null;
}

private void configureGraphics(Graphics2D g2, int series, int item) {
    Paint paint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);
    g2.setPaint(paint);
    g2.setStroke(seriesStroke);
}

private DataPoint extractDataPoint(XYDataset dataset, int series, int item) {
    double x = dataset.getXValue(series, item);
    double y = dataset.getYValue(series, item);
    return new DataPoint(x, y);
}

private AxisEdges getAxisEdges(XYPlot plot) {
    return new AxisEdges(plot.getDomainAxisEdge(), plot.getRangeAxisEdge());
}

private TransformedPoint transformDataPoint(DataPoint dataPoint, ValueAxis domainAxis, ValueAxis rangeAxis, 
                                          Rectangle2D dataArea, AxisEdges axisEdges) {
    double transX = domainAxis.valueToJava2D(dataPoint.x, dataArea, axisEdges.xAxisLocation);
    double transY = rangeAxis.valueToJava2D(dataPoint.y, dataArea, axisEdges.yAxisLocation);
    return new TransformedPoint(transX, transY);
}

private void handleLineDrawing(Graphics2D g2, XYItemRendererState state, XYPlot plot, XYDataset dataset, 
                              int series, int item, DataPoint dataPoint, TransformedPoint transformedPoint, 
                              PlotOrientation orientation) {
    if (this.drawSeriesLineAsPath) {
        handlePathLineDrawing(g2, state, series, item, dataPoint, transformedPoint, orientation, dataset);
    } else if (item != 0) {
        handleSegmentLineDrawing(g2, state, plot, dataset, series, item, dataPoint, transformedPoint, orientation);
    }
}

private void handlePathLineDrawing(Graphics2D g2, XYItemRendererState state, int series, int item, 
                                 DataPoint dataPoint, TransformedPoint transformedPoint, 
                                 PlotOrientation orientation, XYDataset dataset) {
    State s = (State) state;
    if (s.getSeriesIndex() != series) {
        s.seriesPath.reset();
        s.lastPointGood = false;
        s.setSeriesIndex(series);
    }

    if (dataPoint.isValid() && !Double.isNaN(transformedPoint.x) && !Double.isNaN(transformedPoint.y)) {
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

private void handleSegmentLineDrawing(Graphics2D g2, XYItemRendererState state, XYPlot plot, XYDataset dataset, 
                                    int series, int item, DataPoint dataPoint, TransformedPoint transformedPoint, 
                                    PlotOrientation orientation) {
    if (!dataPoint.isValid()) return;
    
    double x0 = dataset.getXValue(series, item - 1);
    double y0 = dataset.getYValue(series, item - 1);
    if (Double.isNaN(x0) || Double.isNaN(y0)) return;

    if (shouldDrawLine(plot, dataset, series, x0, dataPoint.x)) {
        ValueAxis domainAxis = plot.getDomainAxis();
        ValueAxis rangeAxis = plot.getRangeAxis();
        Rectangle2D dataArea = state.getArea();
        RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
        RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
        
        double transX0 = domainAxis.valueToJava2D(x0, dataArea, xAxisLocation);
        double transY0 = rangeAxis.valueToJava2D(y0, dataArea, yAxisLocation);

        if (Double.isNaN(transX0) || Double.isNaN(transY0) || 
            Double.isNaN(transformedPoint.x) || Double.isNaN(transformedPoint.y)) {
            return;
        }

        if (orientation == PlotOrientation.HORIZONTAL) {
            state.workingLine.setLine(transformedPoint.y, transformedPoint.x, transY0, transX0);
        } else if (orientation == PlotOrientation.VERTICAL) {
            state.workingLine.setLine(transformedPoint.x, transformedPoint.y, transX0, transY0);
        }

        if (state.workingLine.intersects(dataArea)) {
            g2.draw(state.workingLine);
        }
    }
}

private boolean shouldDrawLine(XYPlot plot, XYDataset dataset, int series, double x0, double x1) {
    if (!getPlotDiscontinuous()) {
        return true;
    }
    
    // only draw a line if the gap between the current and previous data point is within the threshold
    int numX = dataset.getItemCount(series);
    double minX = dataset.getXValue(series, 0);
    double maxX = dataset.getXValue(series, numX - 1);
    
    if (this.gapThresholdType == UnitType.ABSOLUTE) {
        return Math.abs(x1 - x0) <= this.gapThreshold;
    } else {
        return Math.abs(x1 - x0) <= ((maxX - minX) / numX * getGapThreshold());
    }
}

private Shape drawShape(Graphics2D g2, int series, int item, TransformedPoint transformedPoint, 
                       Rectangle2D dataArea, PlotOrientation orientation) {
    Shape shape = getItemShape(series, item);
    Shape translatedShape;
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        translatedShape = ShapeUtilities.createTranslatedShape(shape, transformedPoint.y, transformedPoint.x);
    } else if (orientation == PlotOrientation.VERTICAL) {
        translatedShape = ShapeUtilities.createTranslatedShape(shape, transformedPoint.x, transformedPoint.y);
    } else {
        translatedShape = shape;
    }
    
    if (translatedShape.intersects(dataArea)) {
        if (getItemShapeFilled(series, item)) {
            g2.fill(translatedShape);
        } else {
            g2.draw(translatedShape);
        }
    }
    
    return translatedShape;
}

private Shape drawImage(Graphics2D g2, XYPlot plot, int series, int item, TransformedPoint transformedPoint, Shape entityArea) {
    Image image = getImage(plot, series, item, transformedPoint.x, transformedPoint.y);
    if (image != null) {
        Point hotspot = getImageHotspot(plot, series, item, transformedPoint.x, transformedPoint.y, image);
        int x = (int) (transformedPoint.x - hotspot.getX());
        int y = (int) (transformedPoint.y - hotspot.getY());
        g2.drawImage(image, x, y, null);
        return new Rectangle2D.Double(x, y, image.getWidth(null), image.getHeight(null));
    }
    return entityArea;
}

private TransformedPoint applyOrientation(TransformedPoint point, PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new TransformedPoint(point.y, point.x);
    }
    return point;
}

private void updateCrosshairAndAddEntity(PlotRenderingInfo info, CrosshairState crosshairState, 
                                       DataPoint dataPoint, TransformedPoint transformedPoint, 
                                       TransformedPoint orientedPoint, XYPlot plot, ValueAxis domainAxis, 
                                       ValueAxis rangeAxis, XYDataset dataset, int series, int item, 
                                       Shape entityArea, Rectangle2D dataArea) {
    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, dataPoint.x, dataPoint.y, domainAxisIndex,
            rangeAxisIndex, transformedPoint.x, transformedPoint.y, plot.getOrientation());

    // add an entity for the item...
    if (info != null && isPointInRect(dataArea, orientedPoint.x, orientedPoint.y)) {
        EntityCollection entities = info.getOwner().getEntityCollection();
        if (entities != null) {
            addEntity(entities, entityArea, dataset, series, item, orientedPoint.x, orientedPoint.y);
        }
    }
}

// Helper classes to encapsulate related data
private static class DataPoint {
    final double x;
    final double y;
    
    DataPoint(double x, double y) {
        this.x = x;
        this.y = y;
    }
    
    boolean isValid() {
        return !Double.isNaN(x) && !Double.isNaN(y);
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

private static class AxisEdges {
    final RectangleEdge xAxisLocation;
    final RectangleEdge yAxisLocation;
    
    AxisEdges(RectangleEdge xAxisLocation, RectangleEdge yAxisLocation) {
        this.xAxisLocation = xAxisLocation;
        this.yAxisLocation = yAxisLocation;
    }
}