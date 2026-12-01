public void drawItem(Graphics2D g2, XYItemRendererState state,
            Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
            ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset,
            int series, int item, CrosshairState crosshairState, int pass)
{

        if (!getItemVisible(series, item)) {
            return;
        }
        XYAreaRendererState areaState = (XYAreaRendererState) state;

        // get the data points...
        DataPointPoints points = getDataPointPoints(dataset, series, item, dataArea, plot, domainAxis, rangeAxis);
        
        double transZero = rangeAxis.valueToJava2D(0.0, dataArea, plot.getRangeAxisEdge());
        Polygon hotspot = createHotspot(points, transZero, plot.getOrientation());

        if (item == 0) {
            initializeAreaPolygon(areaState, dataArea, rangeAxis, plot.getOrientation(), points.transX1);
        }

        // Add each point to Area (x, y)
        addPointToArea(areaState, points.transX1, points.transY1, plot.getOrientation());

        PlotOrientation orientation = plot.getOrientation();
        renderShapesAndLines(g2, state, series, item, points, orientation);

        // Check if the item is the last item for the series.
        if (getPlotArea() && item > 0 && item == (dataset.getItemCount(series) - 1)) {
            completeAndRenderArea(g2, areaState, dataArea, series, points.transX1, transZero, orientation);
        }

        int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
        int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
        updateCrosshairValues(crosshairState, points.x1, points.y1, domainAxisIndex,
                rangeAxisIndex, points.transX1, points.transY1, orientation);

        // collect entity and tool tip information...
        EntityCollection entities = state.getEntityCollection();
        if (entities != null && hotspot != null) {
            addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
        }

    }

    private DataPointPoints getDataPointPoints(XYDataset dataset, int series, int item, 
            Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis) {
        
        DataPointPoints points = new DataPointPoints();
        
        // Current point
        points.x1 = dataset.getXValue(series, item);
        points.y1 = dataset.getYValue(series, item);
        if (Double.isNaN(points.y1)) {
            points.y1 = 0.0;
        }
        points.transX1 = domainAxis.valueToJava2D(points.x1, dataArea, plot.getDomainAxisEdge());
        points.transY1 = rangeAxis.valueToJava2D(points.y1, dataArea, plot.getRangeAxisEdge());

        // Previous point
        int itemCount = dataset.getItemCount(series);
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
        
        return points;
    }

    private Polygon createHotspot(DataPointPoints points, double transZero, PlotOrientation orientation) {
        Polygon hotspot = new Polygon();
        if (orientation == PlotOrientation.HORIZONTAL) {
            hotspot.addPoint((int) transZero, (int) ((points.transX0 + points.transX1) / 2.0));
            hotspot.addPoint((int) ((points.transY0 + points.transY1) / 2.0), (int) ((points.transX0 + points.transX1) / 2.0));
            hotspot.addPoint((int) points.transY1, (int) points.transX1);
            hotspot.addPoint((int) ((points.transY1 + points.transY2) / 2.0), (int) ((points.transX1 + points.transX2) / 2.0));
            hotspot.addPoint((int) transZero, (int) ((points.transX1 + points.transX2) / 2.0));
        } else {  // vertical orientation
            hotspot.addPoint((int) ((points.transX0 + points.transX1) / 2.0), (int) transZero);
            hotspot.addPoint((int) ((points.transX0 + points.transX1) / 2.0), (int) ((points.transY0 + points.transY1) / 2.0));
            hotspot.addPoint((int) points.transX1, (int) points.transY1);
            hotspot.addPoint((int) ((points.transX1 + points.transX2) / 2.0), (int) ((points.transY1 + points.transY2) / 2.0));
            hotspot.addPoint((int) ((points.transX1 + points.transX2) / 2.0), (int) transZero);
        }
        return hotspot;
    }

    private void initializeAreaPolygon(XYAreaRendererState areaState, Rectangle2D dataArea, 
            ValueAxis rangeAxis, PlotOrientation orientation, double transX1) {
        areaState.area = new Polygon();
        double zero = rangeAxis.valueToJava2D(0.0, dataArea, rangeAxis.getRange().getUpperBound());
        if (orientation == PlotOrientation.VERTICAL) {
            areaState.area.addPoint((int) transX1, (int) zero);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            areaState.area.addPoint((int) zero, (int) transX1);
        }
    }

    private void addPointToArea(XYAreaRendererState areaState, double transX1, double transY1, 
            PlotOrientation orientation) {
        if (orientation == PlotOrientation.VERTICAL) {
            areaState.area.addPoint((int) transX1, (int) transY1);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            areaState.area.addPoint((int) transY1, (int) transX1);
        }
    }

    private void renderShapesAndLines(Graphics2D g2, XYItemRendererState state, int series, 
            int item, DataPointPoints points, PlotOrientation orientation) {
        g2.setPaint(getItemPaint(series, item));
        g2.setStroke(getItemStroke(series, item));

        if (getPlotShapes()) {
            Shape shape = getItemShape(series, item);
            if (orientation == PlotOrientation.VERTICAL) {
                shape = ShapeUtilities.createTranslatedShape(shape, points.transX1, points.transY1);
            } else if (orientation == PlotOrientation.HORIZONTAL) {
                shape = ShapeUtilities.createTranslatedShape(shape, points.transY1, points.transX1);
            }
            g2.draw(shape);
        }

        if (getPlotLines() && item > 0) {
            XYAreaRendererState areaState = (XYAreaRendererState) state;
            if (orientation == PlotOrientation.VERTICAL) {
                areaState.line.setLine(points.transX0, points.transY0, points.transX1, points.transY1);
            } else if (orientation == PlotOrientation.HORIZONTAL) {
                areaState.line.setLine(points.transY0, points.transX0, points.transY1, points.transX1);
            }
            g2.draw(areaState.line);
        }
    }

    private void completeAndRenderArea(Graphics2D g2, XYAreaRendererState areaState, 
            Rectangle2D dataArea, int series, double transX1, double transZero, 
            PlotOrientation orientation) {
            
        if (orientation == PlotOrientation.VERTICAL) {
            areaState.area.addPoint((int) transX1, (int) transZero);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            areaState.area.addPoint((int) transZero, (int) transX1);
        }

        g2.fill(areaState.area);

        // draw an outline around the Area.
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

    private static class DataPointPoints {
        double x1, y1, x0, y0, x2, y2;
        double transX1, transY1, transX0, transY0, transX2, transY2;
    }