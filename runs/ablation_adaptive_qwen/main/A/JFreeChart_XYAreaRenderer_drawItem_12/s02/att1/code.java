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

        // Get current data point
        DataPoint currentPoint = getCurrentDataPoint(dataset, series, item, domainAxis, rangeAxis, dataArea);
        
        // Get previous and next points
        DataPoint previousPoint = getPreviousDataPoint(dataset, series, item, domainAxis, rangeAxis, dataArea);
        DataPoint nextPoint = getNextDataPoint(dataset, series, item, domainAxis, rangeAxis, dataArea);

        double transZero = rangeAxis.valueToJava2D(0.0, dataArea, plot.getRangeAxisEdge());
        Polygon hotspot = createHotspot(orientation, previousPoint, currentPoint, nextPoint, transZero);

        // Handle area polygon creation for first item
        if (item == 0) {
            initializeAreaPolygon(areaState, plot, dataArea, rangeAxis, orientation, currentPoint);
        }

        // Add current point to area polygon
        addPointToAreaPolygon(areaState, orientation, currentPoint);

        // Draw shapes and lines
        drawShapesAndLines(g2, series, item, plot, orientation, currentPoint, previousPoint);

        // Handle area filling for last item
        int itemCount = dataset.getItemCount(series);
        if (getPlotArea() && item > 0 && item == (itemCount - 1)) {
            completeAndFillArea(g2, areaState, plot, orientation, currentPoint, transZero);
        }

        // Update crosshair and collect entities
        updateCrosshairAndCollectEntities(g2, state, plot, domainAxis, rangeAxis, 
                                         crosshairState, dataset, series, item, 
                                         currentPoint, hotspot, orientation);
    }

    private DataPoint getCurrentDataPoint(XYDataset dataset, int series, int item, 
                                        ValueAxis domainAxis, ValueAxis rangeAxis, 
                                        Rectangle2D dataArea) {
        double x1 = dataset.getXValue(series, item);
        double y1 = dataset.getYValue(series, item);
        if (Double.isNaN(y1)) {
            y1 = 0.0;
        }
        double transX1 = domainAxis.valueToJava2D(x1, dataArea, plot.getDomainAxisEdge());
        double transY1 = rangeAxis.valueToJava2D(y1, dataArea, plot.getRangeAxisEdge());
        return new DataPoint(x1, y1, transX1, transY1);
    }

    private DataPoint getPreviousDataPoint(XYDataset dataset, int series, int item, 
                                         ValueAxis domainAxis, ValueAxis rangeAxis, 
                                         Rectangle2D dataArea) {
        int prevIndex = Math.max(item - 1, 0);
        double x0 = dataset.getXValue(series, prevIndex);
        double y0 = dataset.getYValue(series, prevIndex);
        if (Double.isNaN(y0)) {
            y0 = 0.0;
        }
        double transX0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
        double transY0 = rangeAxis.valueToJava2D(y0, dataArea, plot.getRangeAxisEdge());
        return new DataPoint(x0, y0, transX0, transY0);
    }

    private DataPoint getNextDataPoint(XYDataset dataset, int series, int item, 
                                     ValueAxis domainAxis, ValueAxis rangeAxis, 
                                     Rectangle2D dataArea) {
        int itemCount = dataset.getItemCount(series);
        int nextIndex = Math.min(item + 1, itemCount - 1);
        double x2 = dataset.getXValue(series, nextIndex);
        double y2 = dataset.getYValue(series, nextIndex);
        if (Double.isNaN(y2)) {
            y2 = 0.0;
        }
        double transX2 = domainAxis.valueToJava2D(x2, dataArea, plot.getDomainAxisEdge());
        double transY2 = rangeAxis.valueToJava2D(y2, dataArea, plot.getRangeAxisEdge());
        return new DataPoint(x2, y2, transX2, transY2);
    }

    private Polygon createHotspot(PlotOrientation orientation, DataPoint prev, DataPoint curr, DataPoint next, double transZero) {
        Polygon hotspot = new Polygon();
        
        if (orientation == PlotOrientation.HORIZONTAL) {
            hotspot.addPoint((int) transZero, (int) ((prev.transX + curr.transX) / 2.0));
            hotspot.addPoint((int) ((prev.transY + curr.transY) / 2.0), (int) ((prev.transX + curr.transX) / 2.0));
            hotspot.addPoint((int) curr.transY, (int) curr.transX);
            hotspot.addPoint((int) ((curr.transY + next.transY) / 2.0), (int) ((curr.transX + next.transX) / 2.0));
            hotspot.addPoint((int) transZero, (int) ((curr.transX + next.transX) / 2.0));
        } else { // VERTICAL
            hotspot.addPoint((int) ((prev.transX + curr.transX) / 2.0), (int) transZero);
            hotspot.addPoint((int) ((prev.transX + curr.transX) / 2.0), (int) ((prev.transY + curr.transY) / 2.0));
            hotspot.addPoint((int) curr.transX, (int) curr.transY);
            hotspot.addPoint((int) ((curr.transX + next.transX) / 2.0), (int) ((curr.transY + next.transY) / 2.0));
            hotspot.addPoint((int) ((curr.transX + next.transX) / 2.0), (int) transZero);
        }
        
        return hotspot;
    }

    private void initializeAreaPolygon(XYAreaRendererState areaState, XYPlot plot, 
                                     Rectangle2D dataArea, ValueAxis rangeAxis, 
                                     PlotOrientation orientation, DataPoint currentPoint) {
        areaState.area = new Polygon();
        double zero = rangeAxis.valueToJava2D(0.0, dataArea, plot.getRangeAxisEdge());
        
        if (orientation == PlotOrientation.VERTICAL) {
            areaState.area.addPoint((int) currentPoint.transX, (int) zero);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            areaState.area.addPoint((int) zero, (int) currentPoint.transX);
        }
    }

    private void addPointToAreaPolygon(XYAreaRendererState areaState, 
                                     PlotOrientation orientation, 
                                     DataPoint currentPoint) {
        if (orientation == PlotOrientation.VERTICAL) {
            areaState.area.addPoint((int) currentPoint.transX, (int) currentPoint.transY);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            areaState.area.addPoint((int) currentPoint.transY, (int) currentPoint.transX);
        }
    }

    private void drawShapesAndLines(Graphics2D g2, int series, int item, XYPlot plot, 
                                  PlotOrientation orientation, DataPoint currentPoint, 
                                  DataPoint previousPoint) {
        Paint paint = getItemPaint(series, item);
        Stroke stroke = getItemStroke(series, item);
        g2.setPaint(paint);
        g2.setStroke(stroke);

        Shape shape = null;
        if (getPlotShapes()) {
            shape = getItemShape(series, item);
            if (orientation == PlotOrientation.VERTICAL) {
                shape = ShapeUtilities.createTranslatedShape(shape, currentPoint.transX, currentPoint.transY);
            } else if (orientation == PlotOrientation.HORIZONTAL) {
                shape = ShapeUtilities.createTranslatedShape(shape, currentPoint.transY, currentPoint.transX);
            }
            g2.draw(shape);
        }

        if (getPlotLines() && item > 0) {
            if (orientation == PlotOrientation.VERTICAL) {
                areaState.line.setLine(previousPoint.transX, previousPoint.transY, 
                                     currentPoint.transX, currentPoint.transY);
            } else if (orientation == PlotOrientation.HORIZONTAL) {
                areaState.line.setLine(previousPoint.transY, previousPoint.transX, 
                                     currentPoint.transY, currentPoint.transX);
            }
            g2.draw(areaState.line);
        }
    }

    private void completeAndFillArea(Graphics2D g2, XYAreaRendererState areaState, 
                                   XYPlot plot, PlotOrientation orientation, 
                                   DataPoint currentPoint, double transZero) {
        if (orientation == PlotOrientation.VERTICAL) {
            areaState.area.addPoint((int) currentPoint.transX, (int) transZero);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            areaState.area.addPoint((int) transZero, (int) currentPoint.transX);
        }

        g2.fill(areaState.area);

        if (isOutline()) {
            drawAreaOutline(g2, areaState, plot);
        }
    }

    private void drawAreaOutline(Graphics2D g2, XYAreaRendererState areaState, XYPlot plot) {
        Shape area = areaState.area;
        Stroke outlineStroke = lookupSeriesOutlineStroke(series);
        
        if (outlineStroke instanceof BasicStroke) {
            BasicStroke bs = (BasicStroke) outlineStroke;
            if (bs.getDashArray() != null) {
                Area poly = new Area(areaState.area);
                Area clip = new Area(new Rectangle2D.Double(
                        dataArea.getX() - 5.0, dataArea.getY() - 5.0,
                        dataArea.getWidth() + 10.0, dataArea.getHeight() + 10.0));
                poly.intersect(clip);
                area = poly;
            }
        }

        g2.setStroke(outlineStroke);
        g2.setPaint(lookupSeriesOutlinePaint(series));
        g2.draw(area);
    }

    private void updateCrosshairAndCollectEntities(Graphics2D g2, XYItemRendererState state, 
                                                  XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis,
                                                  CrosshairState crosshairState, XYDataset dataset, 
                                                  int series, int item, DataPoint currentPoint, 
                                                  Polygon hotspot, PlotOrientation orientation) {
        int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
        int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
        updateCrosshairValues(crosshairState, currentPoint.x, currentPoint.y, 
                            domainAxisIndex, rangeAxisIndex, 
                            currentPoint.transX, currentPoint.transY, orientation);

        EntityCollection entities = state.getEntityCollection();
        if (entities != null && hotspot != null) {
            addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
        }
    }

    private static class DataPoint {
        final double x;
        final double y;
        final double transX;
        final double transY;
        
        DataPoint(double x, double y, double transX, double transY) {
            this.x = x;
            this.y = y;
            this.transX = transX;
            this.transY = transY;
        }
    }
}