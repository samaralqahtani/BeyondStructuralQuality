public void drawItem(Graphics2D g2, XYItemRendererState state,
            Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
            ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset,
            int series, int item, CrosshairState crosshairState, int pass) {

        if (!getItemVisible(series, item)) {
            return;
        }

        XYAreaRendererState areaState = (XYAreaRendererState) state;

        // get the data point...
        double[] dataPoint = getDataPoint(dataset, series, item);
        double transX1 = domainAxis.valueToJava2D(dataPoint[0], dataArea, plot.getDomainAxisEdge());
        double transY1 = rangeAxis.valueToJava2D(dataPoint[1], dataArea, plot.getRangeAxisEdge());

        // get the previous point and the next point so we can calculate a "hot spot" for the area...
        double[] prevDataPoint = getDataPoint(dataset, series, Math.max(item - 1, 0));
        double transX0 = domainAxis.valueToJava2D(prevDataPoint[0], dataArea, plot.getDomainAxisEdge());
        double transY0 = rangeAxis.valueToJava2D(prevDataPoint[1], dataArea, plot.getRangeAxisEdge());

        double[] nextDataPoint = getDataPoint(dataset, series, Math.min(item + 1, dataset.getItemCount(series) - 1));
        double transX2 = domainAxis.valueToJava2D(nextDataPoint[0], dataArea, plot.getDomainAxisEdge());
        double transY2 = rangeAxis.valueToJava2D(nextDataPoint[1], dataArea, plot.getRangeAxisEdge());

        double transZero = rangeAxis.valueToJava2D(0.0, dataArea, plot.getRangeAxisEdge());

        Polygon hotspot = calculateHotspot(plot.getOrientation(), transZero, transX0, transX1, transX2, transY0, transY1, transY2);

        if (item == 0) {  // create a new area polygon for the series
            areaState.area = new Polygon();
            double zero = rangeAxis.valueToJava2D(0.0, dataArea, plot.getRangeAxisEdge());
            addPointToArea(plot.getOrientation(), areaState.area, transX1, zero);
        }

        // Add each point to Area (x, y)
        addPointToArea(plot.getOrientation(), areaState.area, transX1, transY1);

        drawItemPass(g2, series, item, plot.getOrientation(), transX0, transX1, transY0, transY1, transZero, areaState, dataArea);

        int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
        int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
        updateCrosshairValues(crosshairState, dataPoint[0], dataPoint[1], domainAxisIndex, rangeAxisIndex, transX1, transY1, plot.getOrientation());

        // collect entity and tool tip information...
        EntityCollection entities = state.getEntityCollection();
        if (entities != null && hotspot != null) {
            addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
        }
    }

    private double[] getDataPoint(XYDataset dataset, int series, int item) {
        double x = dataset.getXValue(series, item);
        double y = dataset.getYValue(series, item);
        if (Double.isNaN(y)) {
            y = 0.0;
        }
        return new double[]{x, y};
    }

    private Polygon calculateHotspot(PlotOrientation orientation, double transZero, double transX0, double transX1, double transX2, double transY0, double transY1, double transY2) {
        Polygon hotspot = new Polygon();
        if (orientation == PlotOrientation.HORIZONTAL) {
            addPointsToPolygon(hotspot, new double[]{transZero, (transX0 + transX1) / 2.0, (transY0 + transY1) / 2.0, transY1, (transY1 + transY2) / 2.0, transZero},
                    new double[]{(transX0 + transX1) / 2.0, (transX0 + transX1) / 2.0, transX1, (transX1 + transX2) / 2.0, (transX1 + transX2) / 2.0});
        } else {  // vertical orientation
            addPointsToPolygon(hotspot, new double[]{(transX0 + transX1) / 2.0, (transX0 + transX1) / 2.0, transX1, (transX1 + transX2) / 2.0, (transX1 + transX2) / 2.0},
                    new double[]{transZero, (transY0 + transY1) / 2.0, transY1, (transY1 + transY2) / 2.0, transZero});
        }
        return hotspot;
    }

    private void addPointsToPolygon(Polygon polygon, double[] xPoints, double[] yPoints) {
        for (int i = 0; i < xPoints.length; i++) {
            polygon.addPoint((int) xPoints[i], (int) yPoints[i]);
        }
    }

    private void addPointToArea(PlotOrientation orientation, Polygon area, double x, double y) {
        if (orientation == PlotOrientation.VERTICAL) {
            area.addPoint((int) x, (int) y);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            area.addPoint((int) y, (int) x);
        }
    }

    private void drawItemPass(Graphics2D g2, int series, int item, PlotOrientation orientation, double transX0, double transX1, double transY0, double transY1, double transZero, XYAreaRendererState areaState, Rectangle2D dataArea) {
        Paint paint = getItemPaint(series, item);
        Stroke stroke = getItemStroke(series, item);
        g2.setPaint(paint);
        g2.setStroke(stroke);

        if (getPlotShapes()) {
            drawShape(g2, series, item, orientation, transX1, transY1);
        }

        if (getPlotLines() && item > 0) {
            drawLine(g2, orientation, transX0, transX1, transY0, transY1, areaState);
        }

        // Check if the item is the last item for the series and number of items > 0. We can't draw an area for a single point.
        if (getPlotArea() && item > 0 && item == (dataset.getItemCount(series) - 1)) {
            completeAreaDrawing(g2, series, orientation, transX1, transZero, areaState, dataArea);
        }
    }

    private void drawShape(Graphics2D g2, int series, int item, PlotOrientation orientation, double transX1, double transY1) {
        Shape shape = getItemShape(series, item);
        if (orientation == PlotOrientation.VERTICAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transX1, transY1);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            shape = ShapeUtilities.createTranslatedShape(shape, transY1, transX1);
        }
        g2.draw(shape);
    }

    private void drawLine(Graphics2D g2, PlotOrientation orientation, double transX0, double transX1, double transY0, double transY1, XYAreaRendererState areaState) {
        if (orientation == PlotOrientation.VERTICAL) {
            areaState.line.setLine(transX0, transY0, transX1, transY1);
        } else if (orientation == PlotOrientation.HORIZONTAL) {
            areaState.line.setLine(transY0, transX0, transY1, transX1);
        }
        g2.draw(areaState.line);
    }

    private void completeAreaDrawing(Graphics2D g2, int series, PlotOrientation orientation, double transX1, double transZero, XYAreaRendererState areaState, Rectangle2D dataArea) {
        addPointToArea(orientation, areaState.area, transX1, transZero);
        g2.fill(areaState.area);

        // draw an outline around the Area.
        if (isOutline()) {
            drawAreaOutline(g2, series, areaState, dataArea);
        }
    }

    private void drawAreaOutline(Graphics2D g2, int series, XYAreaRendererState areaState, Rectangle2D dataArea) {
        Shape area = areaState.area;

        Stroke outlineStroke = lookupSeriesOutlineStroke(series);
        if (outlineStroke instanceof BasicStroke) {
            BasicStroke bs = (BasicStroke) outlineStroke;
            if (bs.getDashArray() != null) {
                area = applyClipping(areaState, dataArea);
            }
        }

        g2.setStroke(outlineStroke);
        g2.setPaint(lookupSeriesOutlinePaint(series));
        g2.draw(area);
    }

    private Shape applyClipping(XYAreaRendererState areaState, Rectangle2D dataArea) {
        Area poly = new Area(areaState.area);
        Area clip = new Area(new Rectangle2D.Double(dataArea.getX() - 5.0, dataArea.getY() - 5.0, dataArea.getWidth() + 10.0, dataArea.getHeight() + 10.0));
        poly.intersect(clip);
        return poly;
    }