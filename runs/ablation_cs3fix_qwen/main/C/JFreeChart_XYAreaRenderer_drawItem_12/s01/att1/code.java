public void drawItem(Graphics2D g2, XYItemRendererState state,
            Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
            ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset,
            int series, int item, CrosshairState crosshairState, int pass)
{

        if (!getItemVisible(series, item)) {
            return;
        }
        XYAreaRendererState areaState = (XYAreaRendererState) state;

        // get the data points
        DataPointPoints points = calculateDataPoints(dataset, series, item, 
                domainAxis, rangeAxis, dataArea, plot);
        
        Polygon hotspot = createHotspot(plot.getOrientation(), points);

        if (item == 0) {
            initializeAreaPolygon(areaState, rangeAxis, dataArea, plot, points.transX1);
        }

        addPointToArea(areaState, plot.getOrientation(), points.transX1, points.transY1);

        PlotOrientation orientation = plot.getOrientation();
        Paint paint = getItemPaint(series, item);
        Stroke stroke = getItemStroke(series, item);
        g2.setPaint(paint);
        g2.setStroke(stroke);

        Shape shape = null;
        if (getPlotShapes()) {
            shape = drawShape(g2, series, item, orientation, points.transX1, points.transY1);
        }

        if (getPlotLines() && item > 0) {
            drawLine(g2, areaState, plot.getOrientation(), points);
        }

        // Check if the item is the last item for the series.
        if (getPlotArea() && item > 0 && item == (dataset.getItemCount(series) - 1)) {
            completeAndDrawArea(g2, areaState, plot, orientation, points.transX1, points.transZero);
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

    private DataPointPoints calculateDataPoints(XYDataset dataset, int series, int item,
            ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
        
        DataPointPoints points = new DataPointPoints();
        
        // current point
        points.x1 = dataset.getXValue(series, item);
        points.y1 = dataset.getYValue(series, item);
        if (Double.isNaN(points.y1)) {
            points.y1 = 0.0;
        }
        points.transX1 = domainAxis.valueToJava2D(points.x1, dataArea, plot.getDomainAxisEdge());
        points.transY1 = rangeAxis.valueToJava2D(points.y1, dataArea, plot.getRangeAxisEdge());

        // previous point
        int itemCount = dataset.getItemCount(series);
        points.x0 = dataset.getXValue(series, Math.max(item - 1, 0));
        points.y0 = dataset.getYValue(series, Math.max(item - 1, 0));
        if (Double.isNaN(points.y0)) {
            points.y0 = 0.0;
        }
        points.transX0 = domainAxis.valueToJava2D(points.x0, dataArea, plot.getDomainAxisEdge());
        points.transY0 = rangeAxis.valueToJava2D(points.y0, dataArea, plot.getRangeAxisEdge());

        // next point
        points.x2 = dataset.getXValue(series, Math.min(item + 1, itemCount - 1));
        points.y2 = dataset.getYValue(series, Math.min(item + 1, itemCount - 1));
        if (Double.isNaN(points.y2)) {
            points.y2 = 0.0;
        }
        points.transX2 = domainAxis.valueToJava2D(points.x2, dataArea, plot.getDomainAxisEdge());
        points.transY2 = rangeAxis.valueToJava2D(points.y2, dataArea, plot.getRangeAxisEdge());

        points.transZero = rangeAxis.valueToJava2D(0.0, dataArea, plot.getRangeAxisEdge());
        
        return points;
    }

    private Polygon createHotspot(PlotOrientation orientation, DataPointPoints points) {
        Polygon hotspot = new Polygon();
        
        if (orientation == PlotOrientation.HORIZONTAL) {
            hotspot.addPoint((int) points.transZero, (int) ((points.transX0 + points.transX1) / 2.0));
            hotspot.addPoint((int) ((points.transY0 + points.transY1) / 2.0), (int) ((points.transX0 + points.transX1) / 2.0));
            hotspot.addPoint((int) points.transY1, (int) points.transX1);
            hotspot.addPoint((int) ((points.transY1 + points.transY2) / 2.0), (int) ((points.transX1 + points.transX2) / 2.0));
            hotspot.addPoint((int) points.transZero, (int) ((points.transX1 + points.transX2) / 2.0));
        } else { // vertical orientation
            hotspot.addPoint((int) ((points.transX0 + points.transX1) / 2.0), (int) points.transZero);
            hotspot.addPoint((int) ((points.transX0 + points.transX1) / 2.0), (int) ((points.transY0 + points.transY1) / 2.0));
            hotspot.addPoint((int) points.transX1, (int) points.transY1);
            hotspot.addPoint((int) ((points.transX1 + points.transX2) / 2.0), (int) ((points.transY1 + points.transY2) / 2.0));
            hotspot.addPoint((int) ((points.transX1 + points.transX2) / 2.0), (int) points.transZero);
        }
        
        return hotspot;
    }

    private void initializeAreaPolygon(XYAreaRendererState areaState, ValueAxis rangeAxis,
            Rectangle2D dataArea, XYPlot plot, double transX1) {
        areaState.area = new Polygon();
        double zero = rangeAxis.valueToJava2D(0.0, dataArea, plot.getRangeAxisEdge());
        if (plot.getOrientation() == PlotOrientation.VERTICAL) {
            areaState.area.addPoint((int) transX1, (int) zero);
        } else if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
            areaState.area.addPoint((int) zero, (int) transX1);
        }
    }

    private void addPointToArea(XYAreaRendererState areaState, PlotOrientation orientation,
            double transX1, double transY1) {
        if (orientation == PlotOrientation.VERTICAL) {
            areaState.area.addPoint((int) transX1, (int) transY1);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            areaState.area.addPoint((int) transY1, (int) transX1);
        }
    }

    private Shape drawShape(Graphics2D g2, int series, int item, PlotOrientation orientation,
            double transX1, double transY1) {
        Shape shape = getItemShape(series, item);
        if (orientation == PlotOrientation.VERTICAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transX1, transY1);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transY1, transX1);
        }
        g2.draw(shape);
        return shape;
    }

    private void drawLine(Graphics2D g2, XYAreaRendererState areaState, PlotOrientation orientation,
            DataPointPoints points) {
        if (orientation == PlotOrientation.VERTICAL) {
            areaState.line.setLine(points.transX0, points.transY0, points.transX1, points.transY1);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            areaState.line.setLine(points.transY0, points.transX0, points.transY1, points.transX1);
        }
        g2.draw(areaState.line);
    }

    private void completeAndDrawArea(Graphics2D g2, XYAreaRendererState areaState, XYPlot plot,
            PlotOrientation orientation, double transX1, double transZero) {
            
        if (orientation == PlotOrientation.VERTICAL) {
            areaState.area.addPoint((int) transX1, (int) transZero);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            areaState.area.addPoint((int) transZero, (int) transX1);
        }

        g2.fill(areaState.area);

        if (isOutline()) {
            drawAreaOutline(g2, areaState, plot, areaState.area);
        }
    }

    private void drawAreaOutline(Graphics2D g2, XYAreaRendererState areaState, XYPlot plot, Shape area) {
        Stroke outlineStroke = lookupSeriesOutlineStroke(plot.getIndexOf(plot.getDataset()));
        Shape outlineShape = area;
        
        if (outlineStroke instanceof BasicStroke) {
            BasicStroke bs = (BasicStroke) outlineStroke;
            if (bs.getDashArray() != null) {
                Area poly = new Area(areaState.area);
                Area clip = new Area(new Rectangle2D.Double(
                        plot.getDomainAxis().getLowerBound() - 5.0, 
                        plot.getRangeAxis().getLowerBound() - 5.0,
                        plot.getDomainAxis().getUpperBound() + 10.0,
                        plot.getRangeAxis().getUpperBound() + 10.0));
                poly.intersect(clip);
                outlineShape = poly;
            }
        }

        g2.setStroke(outlineStroke);
        g2.setPaint(lookupSeriesOutlinePaint(plot.getIndexOf(plot.getDataset())));
        g2.draw(outlineShape);
    }

    private static class DataPointPoints {
        double x0, y0, x1, y1, x2, y2;
        double transX0, transY0, transX1, transY1, transX2, transY2, transZero;
    }