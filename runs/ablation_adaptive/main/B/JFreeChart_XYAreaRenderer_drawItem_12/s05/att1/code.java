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
    double[] prevDataPoint = getPrevDataPoint(dataset, series, item);
    double transX0 = domainAxis.valueToJava2D(prevDataPoint[0], dataArea, plot.getDomainAxisEdge());
    double transY0 = rangeAxis.valueToJava2D(prevDataPoint[1], dataArea, plot.getRangeAxisEdge());

    double[] nextDataPoint = getNextDataPoint(dataset, series, item);
    double transX2 = domainAxis.valueToJava2D(nextDataPoint[0], dataArea, plot.getDomainAxisEdge());
    double transY2 = rangeAxis.valueToJava2D(nextDataPoint[1], dataArea, plot.getRangeAxisEdge());

    double transZero = rangeAxis.valueToJava2D(0.0, dataArea, plot.getRangeAxisEdge());
    Polygon hotspot = calculateHotspot(plot, transZero, transX0, transX1, transX2, transY0, transY1, transY2);

    if (item == 0) {  // create a new area polygon for the series
        createNewAreaPolygon(plot, areaState, transX1, transZero);
    }

    // Add each point to Area (x, y)
    addPointToArea(plot, areaState, transX1, transY1);

    PlotOrientation orientation = plot.getOrientation();
    Paint paint = getItemPaint(series, item);
    Stroke stroke = getItemStroke(series, item);
    g2.setPaint(paint);
    g2.setStroke(stroke);

    Shape shape = null;
    if (getPlotShapes()) {
        shape = drawItemShape(g2, series, item, transX1, transY1, orientation);
    }

    if (getPlotLines()) {
        drawPlotLines(g2, plot, areaState, item, transX0, transY0, transX1, transY1);
    }

    // Check if the item is the last item for the series and number of items > 0. We can't draw an area for a single point.
    if (getPlotArea() && item > 0 && item == (dataset.getItemCount(series) - 1)) {
        drawPlotArea(g2, plot, areaState, series, transX1, transZero, dataArea);
    }

    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, dataPoint[0], dataPoint[1], domainAxisIndex,
            rangeAxisIndex, transX1, transY1, orientation);

    // collect entity and tool tip information...
    EntityCollection entities = state.getEntityCollection();
    if (entities != null && hotspot != null) {
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}

private double[] getDataPoint(XYDataset dataset, int series, int item) {
    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    if (Double.isNaN(y1)) {
        y1 = 0.0;
    }
    return new double[]{x1, y1};
}

private double[] getPrevDataPoint(XYDataset dataset, int series, int item) {
    double x0 = dataset.getXValue(series, Math.max(item - 1, 0));
    double y0 = dataset.getYValue(series, Math.max(item - 1, 0));
    if (Double.isNaN(y0)) {
        y0 = 0.0;
    }
    return new double[]{x0, y0};
}

private double[] getNextDataPoint(XYDataset dataset, int series, int item) {
    int itemCount = dataset.getItemCount(series);
    double x2 = dataset.getXValue(series, Math.min(item + 1, itemCount - 1));
    double y2 = dataset.getYValue(series, Math.min(item + 1, itemCount - 1));
    if (Double.isNaN(y2)) {
        y2 = 0.0;
    }
    return new double[]{x2, y2};
}

private Polygon calculateHotspot(XYPlot plot, double transZero, double transX0, double transX1, double transX2, double transY0, double transY1, double transY2) {
    Polygon hotspot;
    if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        hotspot = new Polygon();
        hotspot.addPoint((int) transZero, (int) ((transX0 + transX1) / 2.0));
        hotspot.addPoint((int) ((transY0 + transY1) / 2.0), (int) ((transX0 + transX1) / 2.0));
        hotspot.addPoint((int) transY1, (int) transX1);
        hotspot.addPoint((int) ((transY1 + transY2) / 2.0), (int) ((transX1 + transX2) / 2.0));
        hotspot.addPoint((int) transZero, (int) ((transX1 + transX2) / 2.0));
    } else {  // vertical orientation
        hotspot = new Polygon();
        hotspot.addPoint((int) ((transX0 + transX1) / 2.0), (int) transZero);
        hotspot.addPoint((int) ((transX0 + transX1) / 2.0), (int) ((transY0 + transY1) / 2.0));
        hotspot.addPoint((int) transX1, (int) transY1);
        hotspot.addPoint((int) ((transX1 + transX2) / 2.0), (int) ((transY1 + transY2) / 2.0));
        hotspot.addPoint((int) ((transX1 + transX2) / 2.0), (int) transZero);
    }
    return hotspot;
}

private void createNewAreaPolygon(XYPlot plot, XYAreaRendererState areaState, double transX1, double transZero) {
    areaState.area = new Polygon();
    // the first point is (x, 0)
    if (plot.getOrientation() == PlotOrientation.VERTICAL) {
        areaState.area.addPoint((int) transX1, (int) transZero);
    } else if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        areaState.area.addPoint((int) transZero, (int) transX1);
    }
}

private void addPointToArea(XYPlot plot, XYAreaRendererState areaState, double transX1, double transY1) {
    if (plot.getOrientation() == PlotOrientation.VERTICAL) {
        areaState.area.addPoint((int) transX1, (int) transY1);
    } else if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        areaState.area.addPoint((int) transY1, (int) transX1);
    }
}

private Shape drawItemShape(Graphics2D g2, int series, int item, double transX1, double transY1, PlotOrientation orientation) {
    Shape shape = getItemShape(series, item);
    if (orientation == PlotOrientation.VERTICAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, transX1, transY1);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, transY1, transX1);
    }
    g2.draw(shape);
    return shape;
}

private void drawPlotLines(Graphics2D g2, XYPlot plot, XYAreaRendererState areaState, int item, double transX0, double transY0, double transX1, double transY1) {
    if (item > 0) {
        if (plot.getOrientation() == PlotOrientation.VERTICAL) {
            areaState.line.setLine(transX0, transY0, transX1, transY1);
        } else if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
            areaState.line.setLine(transY0, transX0, transY1, transX1);
        }
        g2.draw(areaState.line);
    }
}

private void drawPlotArea(Graphics2D g2, XYPlot plot, XYAreaRendererState areaState, int series, double transX1, double transZero, Rectangle2D dataArea) {
    PlotOrientation orientation = plot.getOrientation();
    if (orientation == PlotOrientation.VERTICAL) {
        // Add the last point (x,0)
        areaState.area.addPoint((int) transX1, (int) transZero);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        // Add the last point (x,0)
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
                area = applyClipping(areaState, dataArea, area);
            }
        } // end of workaround

        g2.setStroke(outlineStroke);
        g2.setPaint(lookupSeriesOutlinePaint(series));
        g2.draw(area);
    }
}

private Shape applyClipping(XYAreaRendererState areaState, Rectangle2D dataArea, Shape area) {
    Area poly = new Area(areaState.area);
    // we make the clip region slightly larger than the dataArea so that the clipped edges don't show lines on the chart
    Area clip = new Area(new Rectangle2D.Double(
            dataArea.getX() - 5.0, dataArea.getY() - 5.0,
            dataArea.getWidth() + 10.0,
            dataArea.getHeight() + 10.0));
    poly.intersect(clip);
    area = poly;
    return area;
}