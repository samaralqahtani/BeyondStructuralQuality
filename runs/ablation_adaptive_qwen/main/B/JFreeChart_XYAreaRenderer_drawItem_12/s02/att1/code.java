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

        // get the data points and translations...
        DataPointPoints points = getDataPointPoints(dataset, series, item, 
                domainAxis, rangeAxis, dataArea, plot);
        
        Polygon hotspot = createHotspot(points, orientation);
        
        // Handle area polygon creation for first item
        if (item == 0) {
            createInitialAreaPolygon(areaState, points.transZero, orientation);
        }

        // Add current point to area polygon
        addPointToArea(areaState.area, points.transX1, points.transY1, orientation);

        // Set rendering properties
        Paint paint = getItemPaint(series, item);
        Stroke stroke = getItemStroke(series, item);
        g2.setPaint(paint);
        g2.setStroke(stroke);

        // Draw shapes if enabled
        if (getPlotShapes()) {
            drawItemShape(g2, series, item, points.transX1, points.transY1, orientation);
        }

        // Draw lines if enabled
        if (getPlotLines() && item > 0) {
            drawConnectingLine(g2, areaState, points, orientation);
        }

        // Complete and draw area for last item
        if (getPlotArea() && item > 0 && item == (dataset.getItemCount(series) - 1)) {
            completeAndDrawArea(g2, areaState, points, orientation, series, dataArea);
        }

        // Update crosshairs and entities
        updateCrosshairAndEntities(crosshairState, plot, points.x1, points.y1, 
                points.transX1, points.transY1, orientation, state, dataset, series, item, hotspot);
    }

    private static class DataPointPoints {
        double x1, y1, x0, y0, x2, y2;
        double transX1, transY1, transX0, transY0, transX2, transY2, transZero;
    }

    private DataPointPoints getDataPointPoints(XYDataset dataset, int series, int item,
            ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
        
        DataPointPoints points = new DataPointPoints();
        int itemCount = dataset.getItemCount(series);
        
        // Current point
        points.x1 = dataset.getXValue(series, item);
        points.y1 = dataset.getYValue(series, item);
        if (Double.isNaN(points.y1)) {
            points.y1 = 0.0;
        }
        points.transX1 = domainAxis.valueToJava2D(points.x1, dataArea, plot.getDomainAxisEdge());
        points.transY1 = rangeAxis.valueToJava2D(points.y1, dataArea, plot.getRangeAxisEdge());

        // Previous point
        points.x0 = dataset.getXValue(series, Math.max(item - 1, 0));
        points.y0 = dataset.getYValue(series, Math.max(item - 1, 0));
        if (Double.isNaN(points.y0)) {
            points.y0 = 0.0;
        }
        points.transX0 = domainAxis.valueToJava2D(points.x0, dataArea, plot.getDomainAxisEdge());
        points.transY0 = rangeAxis.valueToJava2D(points.y0, dataArea, plot.getRangeAxisEdge());

        // Next point
        points.x2 = dataset.getXValue(series, Math.min(item + 1, itemCount - 1));
        points.y2 = dataset.getYValue(series, Math.min(item + 1, itemCount - 1));
        if (Double.isNaN(points.y2)) {
            points.y2 = 0.0;
        }
        points.transX2 = domainAxis.valueToJava2D(points.x2, dataArea, plot.getDomainAxisEdge());
        points.transY2 = rangeAxis.valueToJava2D(points.y2, dataArea, plot.getRangeAxisEdge());

        // Zero translation
        points.transZero = rangeAxis.valueToJava2D(0.0, dataArea, plot.getRangeAxisEdge());
        
        return points;
    }

    private Polygon createHotspot(DataPointPoints points, PlotOrientation orientation) {
        Polygon hotspot = new Polygon();
        
        if (orientation == PlotOrientation.HORIZONTAL) {
            hotspot.addPoint((int) points.transZero, (int) ((points.transX0 + points.transX1) / 2.0));
            hotspot.addPoint((int) ((points.transY0 + points.transY1) / 2.0), (int) ((points.transX0 + points.transX1) / 2.0));
            hotspot.addPoint((int) points.transY1, (int) points.transX1);
            hotspot.addPoint((int) ((points.transY1 + points.transY2) / 2.0), (int) ((points.transX1 + points.transX2) / 2.0));
            hotspot.addPoint((int) points.transZero, (int) ((points.transX1 + points.transX2) / 2.0));
        } else { // VERTICAL
            hotspot.addPoint((int) ((points.transX0 + points.transX1) / 2.0), (int) points.transZero);
            hotspot.addPoint((int) ((points.transX0 + points.transX1) / 2.0), (int) ((points.transY0 + points.transY1) / 2.0));
            hotspot.addPoint((int) points.transX1, (int) points.transY1);
            hotspot.addPoint((int) ((points.transX1 + points.transX2) / 2.0), (int) ((points.transY1 + points.transY2) / 2.0));
            hotspot.addPoint((int) ((points.transX1 + points.transX2) / 2.0), (int) points.transZero);
        }
        
        return hotspot;
    }

    private void createInitialAreaPolygon(XYAreaRendererState areaState, 
            double transZero, PlotOrientation orientation) {
        areaState.area = new Polygon();
        if (orientation == PlotOrientation.VERTICAL) {
            areaState.area.addPoint((int) transZero, (int) transZero);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            areaState.area.addPoint((int) transZero, (int) transZero);
        }
    }

    private void addPointToArea(Polygon area, double transX, double transY, 
            PlotOrientation orientation) {
        if (orientation == PlotOrientation.VERTICAL) {
            area.addPoint((int) transX, (int) transY);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            area.addPoint((int) transY, (int) transX);
        }
    }

    private void drawItemShape(Graphics2D g2, int series, int item, 
            double transX, double transY, PlotOrientation orientation) {
        Shape shape = getItemShape(series, item);
        if (orientation == PlotOrientation.VERTICAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transX, transY);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transY, transX);
        }
        g2.draw(shape);
    }

    private void drawConnectingLine(Graphics2D g2, XYAreaRendererState areaState,
            DataPointPoints points, PlotOrientation orientation) {
        if (orientation == PlotOrientation.VERTICAL) {
            areaState.line.setLine(points.transX0, points.transY0, points.transX1, points.transY1);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            areaState.line.setLine(points.transY0, points.transX0, points.transY1, points.transX1);
        }
        g2.draw(areaState.line);
    }

    private void completeAndDrawArea(Graphics2D g2, XYAreaRendererState areaState,
            DataPointPoints points, PlotOrientation orientation, int series,
            Rectangle2D dataArea) {
            
        // Add the last point to close the area
        if (orientation == PlotOrientation.VERTICAL) {
            areaState.area.addPoint((int) points.transX1, (int) points.transZero);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            areaState.area.addPoint((int) points.transZero, (int) points.transX1);
        }

        g2.fill(areaState.area);

        // Draw outline if enabled
        if (isOutline()) {
            drawAreaOutline(g2, areaState.area, series, dataArea);
        }
    }

    private void drawAreaOutline(Graphics2D g2, Polygon area, int series, Rectangle2D dataArea) {
        Shape outlineShape = area;

        Stroke outlineStroke = lookupSeriesOutlineStroke(series);
        if (outlineStroke instanceof BasicStroke) {
            BasicStroke bs = (BasicStroke) outlineStroke;
            if (bs.getDashArray() != null) {
                Area poly = new Area(area);
                Area clip = new Area(new Rectangle2D.Double(
                        dataArea.getX() - 5.0, dataArea.getY() - 5.0,
                        dataArea.getWidth() + 10.0, dataArea.getHeight() + 10.0));
                poly.intersect(clip);
                outlineShape = poly;
            }
        }

        g2.setStroke(outlineStroke);
        g2.setPaint(lookupSeriesOutlinePaint(series));
        g2.draw(outlineShape);
    }

    private void updateCrosshairAndEntities(CrosshairState crosshairState, XYPlot plot,
            double x, double y, double transX, double transY, PlotOrientation orientation,
            XYItemRendererState state, XYDataset dataset, int series, int item, Polygon hotspot) {
                
        int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
        int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
        updateCrosshairValues(crosshairState, x, y, domainAxisIndex,
                rangeAxisIndex, transX, transY, orientation);

        EntityCollection entities = state.getEntityCollection();
        if (entities != null && hotspot != null) {
            addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
        }
    }