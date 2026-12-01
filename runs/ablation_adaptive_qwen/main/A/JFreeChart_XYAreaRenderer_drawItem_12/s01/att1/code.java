public void drawItem(Graphics2D g2, XYItemRendererState state,
            Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
            ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset,
            int series, int item, CrosshairState crosshairState, int pass)
{

        if (!getItemVisible(series, item)) {
            return;
        }
        
        XYAreaRendererState areaState = (XYAreaRendererState) state;
        PlotOrientation orientation = plot.getOrientation();

        // Get data points and their translations
        DataPoint currentPoint = getDataPoint(dataset, series, item);
        DataPoint previousPoint = getPreviousDataPoint(dataset, series, item);
        DataPoint nextPoint = getNextDataPoint(dataset, series, item, dataset.getItemCount(series));
        
        TranslatedPoint transCurrent = translatePoint(currentPoint, domainAxis, rangeAxis, dataArea, plot);
        TranslatedPoint transPrevious = translatePoint(previousPoint, domainAxis, rangeAxis, dataArea, plot);
        TranslatedPoint transNext = translatePoint(nextPoint, domainAxis, rangeAxis, dataArea, plot);
        
        double transZero = rangeAxis.valueToJava2D(0.0, dataArea, plot.getRangeAxisEdge());
        
        Polygon hotspot = createHotspot(orientation, transZero, transPrevious, transCurrent, transNext);

        // Handle area polygon creation and updates
        handleAreaPolygon(areaState, orientation, transCurrent, transZero, item);

        // Drawing operations
        drawItemShape(g2, series, item, orientation, transCurrent);
        drawItemLine(g2, areaState, series, item, orientation, transPrevious, transCurrent);
        
        // Fill area for last item
        if (getPlotArea() && item > 0 && item == (dataset.getItemCount(series) - 1)) {
            fillAndDrawArea(g2, areaState, orientation, transCurrent, transZero, series);
        }

        // Update crosshair and collect entities
        updateCrosshairAndCollectEntities(crosshairState, plot, currentPoint, 
                                         transCurrent.x, transCurrent.y, orientation, 
                                         state.getEntityCollection(), hotspot, 
                                         dataset, series, item);
}

private DataPoint getDataPoint(XYDataset dataset, int series, int item) {
    double x = dataset.getXValue(series, item);
    double y = dataset.getYValue(series, item);
    if (Double.isNaN(y)) {
        y = 0.0;
    }
    return new DataPoint(x, y);
}

private DataPoint getPreviousDataPoint(XYDataset dataset, int series, int item) {
    int prevIndex = Math.max(item - 1, 0);
    double x = dataset.getXValue(series, prevIndex);
    double y = dataset.getYValue(series, prevIndex);
    if (Double.isNaN(y)) {
        y = 0.0;
    }
    return new DataPoint(x, y);
}

private DataPoint getNextDataPoint(XYDataset dataset, int series, int item, int itemCount) {
    int nextIndex = Math.min(item + 1, itemCount - 1);
    double x = dataset.getXValue(series, nextIndex);
    double y = dataset.getYValue(series, nextIndex);
    if (Double.isNaN(y)) {
        y = 0.0;
    }
    return new DataPoint(x, y);
}

private TranslatedPoint translatePoint(DataPoint point, ValueAxis domainAxis, 
                                     ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    double transX = domainAxis.valueToJava2D(point.x, dataArea, plot.getDomainAxisEdge());
    double transY = rangeAxis.valueToJava2D(point.y, dataArea, plot.getRangeAxisEdge());
    return new TranslatedPoint(transX, transY);
}

private Polygon createHotspot(PlotOrientation orientation, double transZero,
                            TranslatedPoint transPrevious, TranslatedPoint transCurrent, 
                            TranslatedPoint transNext) {
    Polygon hotspot = new Polygon();
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        hotspot.addPoint((int) transZero, (int) ((transPrevious.x + transCurrent.x) / 2.0));
        hotspot.addPoint((int) ((transPrevious.y + transCurrent.y) / 2.0), 
                         (int) ((transPrevious.x + transCurrent.x) / 2.0));
        hotspot.addPoint((int) transCurrent.y, (int) transCurrent.x);
        hotspot.addPoint((int) ((transCurrent.y + transNext.y) / 2.0), 
                         (int) ((transCurrent.x + transNext.x) / 2.0));
        hotspot.addPoint((int) transZero, (int) ((transCurrent.x + transNext.x) / 2.0));
    } else {
        hotspot.addPoint((int) ((transPrevious.x + transCurrent.x) / 2.0), (int) transZero);
        hotspot.addPoint((int) ((transPrevious.x + transCurrent.x) / 2.0), 
                         (int) ((transPrevious.y + transCurrent.y) / 2.0));
        hotspot.addPoint((int) transCurrent.x, (int) transCurrent.y);
        hotspot.addPoint((int) ((transCurrent.x + transNext.x) / 2.0), 
                         (int) ((transCurrent.y + transNext.y) / 2.0));
        hotspot.addPoint((int) ((transCurrent.x + transNext.x) / 2.0), (int) transZero);
    }
    
    return hotspot;
}

private void handleAreaPolygon(XYAreaRendererState areaState, PlotOrientation orientation,
                             TranslatedPoint transCurrent, double transZero, int item) {
    if (item == 0) {
        areaState.area = new Polygon();
        if (orientation == PlotOrientation.VERTICAL) {
            areaState.area.addPoint((int) transCurrent.x, (int) transZero);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            areaState.area.addPoint((int) transZero, (int) transCurrent.x);
        }
    }

    if (orientation == PlotOrientation.VERTICAL) {
        areaState.area.addPoint((int) transCurrent.x, (int) transCurrent.y);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        areaState.area.addPoint((int) transCurrent.y, (int) transCurrent.x);
    }
}

private void drawItemShape(Graphics2D g2, int series, int item, PlotOrientation orientation,
                         TranslatedPoint transCurrent) {
    if (getPlotShapes()) {
        Paint paint = getItemPaint(series, item);
        Stroke stroke = getItemStroke(series, item);
        g2.setPaint(paint);
        g2.setStroke(stroke);
        
        Shape shape = getItemShape(series, item);
        if (orientation == PlotOrientation.VERTICAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transCurrent.x, transCurrent.y);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transCurrent.y, transCurrent.x);
        }
        g2.draw(shape);
    }
}

private void drawItemLine(Graphics2D g2, XYAreaRendererState areaState, int series, int item,
                        PlotOrientation orientation, TranslatedPoint transPrevious, 
                        TranslatedPoint transCurrent) {
    if (getPlotLines() && item > 0) {
        if (orientation == PlotOrientation.VERTICAL) {
            areaState.line.setLine(transPrevious.x, transPrevious.y, transCurrent.x, transCurrent.y);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            areaState.line.setLine(transPrevious.y, transPrevious.x, transCurrent.y, transCurrent.x);
        }
        g2.draw(areaState.line);
    }
}

private void fillAndDrawArea(Graphics2D g2, XYAreaRendererState areaState, PlotOrientation orientation,
                           TranslatedPoint transCurrent, double transZero, int series) {
    if (orientation == PlotOrientation.VERTICAL) {
        areaState.area.addPoint((int) transCurrent.x, (int) transZero);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        areaState.area.addPoint((int) transZero, (int) transCurrent.x);
    }

    g2.fill(areaState.area);

    if (isOutline()) {
        drawAreaOutline(g2, areaState, series);
    }
}

private void drawAreaOutline(Graphics2D g2, XYAreaRendererState areaState, int series) {
    Shape area = areaState.area;
    Stroke outlineStroke = lookupSeriesOutlineStroke(series);
    
    if (outlineStroke instanceof BasicStroke) {
        BasicStroke bs = (BasicStroke) outlineStroke;
        if (bs.getDashArray() != null) {
            Area poly = new Area(areaState.area);
            Area clip = new Area(new Rectangle2D.Double(
                    areaState.area.getBounds2D().getX() - 5.0, 
                    areaState.area.getBounds2D().getY() - 5.0,
                    areaState.area.getBounds2D().getWidth() + 10.0,
                    areaState.area.getBounds2D().getHeight() + 10.0));
            poly.intersect(clip);
            area = poly;
        }
    }

    g2.setStroke(outlineStroke);
    g2.setPaint(lookupSeriesOutlinePaint(series));
    g2.draw(area);
}

private void updateCrosshairAndCollectEntities(CrosshairState crosshairState, XYPlot plot,
                                             DataPoint currentPoint, double transX, double transY,
                                             PlotOrientation orientation, EntityCollection entities,
                                             Polygon hotspot, XYDataset dataset, int series, int item) {
    int domainAxisIndex = plot.getDomainAxisIndex(plot.getDomainAxis());
    int rangeAxisIndex = plot.getRangeAxisIndex(plot.getRangeAxis());
    updateCrosshairValues(crosshairState, currentPoint.x, currentPoint.y, domainAxisIndex,
                         rangeAxisIndex, transX, transY, orientation);

    if (entities != null && hotspot != null) {
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}

// Helper classes to encapsulate data
private static class DataPoint {
    final double x;
    final double y;
    
    DataPoint(double x, double y) {
        this.x = x;
        this.y = y;
    }
}

private static class TranslatedPoint {
    final double x;
    final double y;
    
    TranslatedPoint(double x, double y) {
        this.x = x;
        this.y = y;
    }
}