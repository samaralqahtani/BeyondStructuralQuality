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
        DataPoint currentPoint = getDataPoint(dataset, series, item, domainAxis, rangeAxis, dataArea);
        
        // Get previous and next points for hotspot calculation
        int itemCount = dataset.getItemCount(series);
        DataPoint previousPoint = getDataPoint(dataset, series, Math.max(item - 1, 0), domainAxis, rangeAxis, dataArea);
        DataPoint nextPoint = getDataPoint(dataset, series, Math.min(item + 1, itemCount - 1), domainAxis, rangeAxis, dataArea);
        
        double transZero = rangeAxis.valueToJava2D(0.0, dataArea, plot.getRangeAxisEdge());
        
        // Create hotspot polygon
        Polygon hotspot = createHotspotPolygon(previousPoint, currentPoint, nextPoint, transZero, orientation);

        // Handle area polygon creation/updating
        handleAreaPolygon(areaState, currentPoint, transZero, orientation, item, itemCount);

        // Draw shapes and lines
        drawShapesAndLines(g2, plot, series, item, currentPoint, previousPoint, orientation);

        // Fill area and draw outline for last item
        if (getPlotArea() && item > 0 && item == (itemCount - 1)) {
            fillAreaAndDrawOutline(g2, plot, areaState, currentPoint, transZero, orientation, series, dataArea);
        }

        // Update crosshair and collect entities
        updateCrosshairAndCollectEntities(plot, crosshairState, currentPoint, orientation, state, dataset, series, item, hotspot);
    }

    private DataPoint getDataPoint(XYDataset dataset, int series, int item, 
                                  ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea) {
        double x = dataset.getXValue(series, item);
        double y = dataset.getYValue(series, item);
        if (Double.isNaN(y)) {
            y = 0.0;
        }
        
        double transX = domainAxis.valueToJava2D(x, dataArea, plot.getDomainAxisEdge());
        double transY = rangeAxis.valueToJava2D(y, dataArea, plot.getRangeAxisEdge());
        
        return new DataPoint(x, y, transX, transY);
    }

    private Polygon createHotspotPolygon(DataPoint prev, DataPoint curr, DataPoint next, 
                                       double transZero, PlotOrientation orientation) {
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

    private void handleAreaPolygon(XYAreaRendererState areaState, DataPoint currentPoint, 
                                 double transZero, PlotOrientation orientation, int item, int itemCount) {
        if (item == 0) {
            areaState.area = new Polygon();
            if (orientation == PlotOrientation.VERTICAL) {
                areaState.area.addPoint((int) currentPoint.transX, (int) transZero);
            } else if (orientation == PlotOrientation.HORIZONTAL) {
                areaState.area.addPoint((int) transZero, (int) currentPoint.transX);
            }
        }

        if (orientation == PlotOrientation.VERTICAL) {
            areaState.area.addPoint((int) currentPoint.transX, (int) currentPoint.transY);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            areaState.area.addPoint((int) currentPoint.transY, (int) currentPoint.transX);
        }
    }

    private void drawShapesAndLines(Graphics2D g2, XYPlot plot, int series, int item, 
                                  DataPoint currentPoint, DataPoint previousPoint, PlotOrientation orientation) {
        Paint paint = getItemPaint(series, item);
        Stroke stroke = getItemStroke(series, item);
        g2.setPaint(paint);
        g2.setStroke(stroke);

        if (getPlotShapes()) {
            Shape shape = getItemShape(series, item);
            if (orientation == PlotOrientation.VERTICAL) {
                shape = ShapeUtilities.createTranslatedShape(shape, currentPoint.transX, currentPoint.transY);
            } else if (orientation == PlotOrientation.HORIZONTAL) {
                shape = ShapeUtilities.createTranslatedShape(shape, currentPoint.transY, currentPoint.transX);
            }
            g2.draw(shape);
        }

        if (getPlotLines() && item > 0) {
            if (orientation == PlotOrientation.VERTICAL) {
                ((XYAreaRendererState) plot.getRenderer()).line.setLine(
                    previousPoint.transX, previousPoint.transY, 
                    currentPoint.transX, currentPoint.transY);
            } else if (orientation == PlotOrientation.HORIZONTAL) {
                ((XYAreaRendererState) plot.getRenderer()).line.setLine(
                    previousPoint.transY, previousPoint.transX, 
                    currentPoint.transY, currentPoint.transX);
            }
            g2.draw(((XYAreaRendererState) plot.getRenderer()).line);
        }
    }

    private void fillAreaAndDrawOutline(Graphics2D g2, XYPlot plot, XYAreaRendererState areaState, 
                                      DataPoint currentPoint, double transZero, 
                                      PlotOrientation orientation, int series, Rectangle2D dataArea) {
        if (orientation == PlotOrientation.VERTICAL) {
            areaState.area.addPoint((int) currentPoint.transX, (int) transZero);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            areaState.area.addPoint((int) transZero, (int) currentPoint.transX);
        }

        g2.fill(areaState.area);

        if (isOutline()) {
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
    }

    private void updateCrosshairAndCollectEntities(XYPlot plot, CrosshairState crosshairState, 
                                                 DataPoint currentPoint, PlotOrientation orientation,
                                                 XYItemRendererState state, XYDataset dataset, 
                                                 int series, int item, Polygon hotspot) {
        int domainAxisIndex = plot.getDomainAxisIndex(plot.getDomainAxis());
        int rangeAxisIndex = plot.getRangeAxisIndex(plot.getRangeAxis());
        updateCrosshairValues(crosshairState, currentPoint.x, currentPoint.y, domainAxisIndex,
                rangeAxisIndex, currentPoint.transX, currentPoint.transY, orientation);

        EntityCollection entities = state.getEntityCollection();
        if (entities != null && hotspot != null) {
            addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
        }
    }

    private static class DataPoint {
        final double x, y, transX, transY;
        
        DataPoint(double x, double y, double transX, double transY) {
            this.x = x;
            this.y = y;
            this.transX = transX;
            this.transY = transY;
        }
    }
}