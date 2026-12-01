public void drawItem(Graphics2D g2, XYItemRendererState state,
                     Rectangle2D dataArea, PlotRenderingInfo info, XYPlot plot,
                     ValueAxis domainAxis, ValueAxis rangeAxis, XYDataset dataset,
                     int series, int item, CrosshairState crosshairState, int pass) {

    if (!getItemVisible(series, item)) {
        return;
    }
    XYAreaRendererState areaState = (XYAreaRendererState) state;

    // get the data point...
    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    if (Double.isNaN(y1)) {
        y1 = 0.0;
    }
    double transX1 = domainAxis.valueToJava2D(x1, dataArea,
            plot.getDomainAxisEdge());
    double transY1 = rangeAxis.valueToJava2D(y1, dataArea,
            plot.getRangeAxisEdge());

    // get the previous point and the next point so we can calculate a
    // "hot spot" for the area (used by the chart entity)...
    double[] prevPoint = getPreviousPoint(dataset, series, item, dataArea, plot, domainAxis, rangeAxis);
    double transX0 = prevPoint[0];
    double transY0 = prevPoint[1];

    int itemCount = dataset.getItemCount(series);
    double[] nextPoint = getNextPoint(dataset, series, item, itemCount, dataArea, plot, domainAxis, rangeAxis);
    double transX2 = nextPoint[0];
    double transY2 = nextPoint[1];

    double transZero = rangeAxis.valueToJava2D(0.0, dataArea,
            plot.getRangeAxisEdge());
    Polygon hotspot = calculateHotspot(plot, transZero, transX0, transX1, transX2, transY0, transY1, transY2);

    if (item == 0) {  // create a new area polygon for the series
        createNewAreaPolygonForSeries(areaState, plot, rangeAxis, dataArea, transX1);
    }

    // Add each point to Area (x, y)
    addPointToArea(areaState, plot, transX1, transY1);

    PlotOrientation orientation = plot.getOrientation();
    Paint paint = getItemPaint(series, item);
    Stroke stroke = getItemStroke(series, item);
    g2.setPaint(paint);
    g2.setStroke(stroke);

    if (getPlotShapes()) {
        drawItemShape(g2, series, item, orientation, transX1, transY1);
    }

    if (getPlotLines()) {
        drawPlotLines(g2, plot, item, areaState, transX0, transY0, transX1, transY1);
    }

    // Check if the item is the last item for the series.
    // and number of items > 0.  We can't draw an area for a single point.
    if (getPlotArea() && item > 0 && item == (itemCount - 1)) {
        drawPlotArea(g2, plot, series, areaState, orientation, transX1, transZero, dataArea);
    }

    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, x1, y1, domainAxisIndex,
            rangeAxisIndex, transX1, transY1, orientation);

    // collect entity and tool tip information...
    EntityCollection entities = state.getEntityCollection();
    if (entities != null && hotspot != null) {
        addEntity(entities, hotspot, dataset, series, item, 0.0, 0.0);
    }
}

private double[] getPreviousPoint(XYDataset dataset, int series, int item, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis) {
    double x0 = dataset.getXValue(series, Math.max(item - 1, 0));
    double y0 = dataset.getYValue(series, Math.max(item - 1, 0));
    if (Double.isNaN(y0)) {
        y0 = 0.0;
    }
    double transX0 = domainAxis.valueToJava2D(x0, dataArea,
            plot.getDomainAxisEdge());
    double transY0 = rangeAxis.valueToJava2D(y0, dataArea,
            plot.getRangeAxisEdge());

    return new double[]{transX0, transY0};
}

private double[] getNextPoint(XYDataset dataset, int series, int item, int itemCount, Rectangle2D dataArea, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis) {
    double x2 = dataset.getXValue(series, Math.min(item + 1,
            itemCount - 1));
    double y2 = dataset.getYValue(series, Math.min(item + 1,
            itemCount - 1));
    if (Double.isNaN(y2)) {
        y2 = 0.0;
    }
    double transX2 = domainAxis.valueToJava2D(x2, dataArea,
            plot.getDomainAxisEdge());
    double transY2 = rangeAxis.valueToJava2D(y2, dataArea,
            plot.getRangeAxisEdge());

    return new double[]{transX2, transY2};
}

private Polygon calculateHotspot(XYPlot plot, double transZero, double transX0, double transX1, double transX2, double transY0, double transY1, double transY2) {
    Polygon hotspot;
    if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        hotspot = new Polygon();
        hotspot.addPoint((int) transZero,
                (int) ((transX0 + transX1) / 2.0));
        hotspot.addPoint((int) ((transY0 + transY1) / 2.0),
                (int) ((transX0 + transX1) / 2.0));
        hotspot.addPoint((int) transY1, (int) transX1);
        hotspot.addPoint((int) ((transY1 + transY2) / 2.0),
                (int) ((transX1 + transX2) / 2.0));
        hotspot.addPoint((int) transZero,
                (int) ((transX1 + transX2) / 2.0));
    } else {  // vertical orientation
        hotspot = new Polygon();
        hotspot.addPoint((int) ((transX0 + transX1) / 2.0),
                (int) transZero);
        hotspot.addPoint((int) ((transX0 + transX1) / 2.0),
                (int) ((transY0 + transY1) / 2.0));
        hotspot.addPoint((int) transX1, (int) transY1);
        hotspot.addPoint((int) ((transX1 + transX2) / 2.0),
                (int) ((transY1 + transY2) / 2.0));
        hotspot.addPoint((int) ((transX1 + transX2) / 2.0),
                (int) transZero);
    }
    return hotspot;
}

private void createNewAreaPolygonForSeries(XYAreaRendererState areaState, XYPlot plot, ValueAxis rangeAxis, Rectangle2D dataArea, double transX1) {
    areaState.area = new Polygon();
    // the first point is (x, 0)
    double zero = rangeAxis.valueToJava2D(0.0, dataArea,
            plot.getRangeAxisEdge());
    if (plot.getOrientation() == PlotOrientation.VERTICAL) {
        areaState.area.addPoint((int) transX1, (int) zero);
    } else if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        areaState.area.addPoint((int) zero, (int) transX1);
    }
}

private void addPointToArea(XYAreaRendererState areaState, XYPlot plot, double transX1, double transY1) {
    if (plot.getOrientation() == PlotOrientation.VERTICAL) {
        areaState.area.addPoint((int) transX1, (int) transY1);
    } else if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        areaState.area.addPoint((int) transY1, (int) transX1);
    }
}

private void drawItemShape(Graphics2D g2, int series, int item, PlotOrientation orientation, double transX1, double transY1) {
    Shape shape = getItemShape(series, item);
    if (orientation == PlotOrientation.VERTICAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, transX1,
                transY1);
    } else if (orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, transY1,
                transX1);
    }
    g2.draw(shape);
}

private void drawPlotLines(Graphics2D g2, XYPlot plot, int item, XYAreaRendererState areaState, double transX0, double transY0, double transX1, double transY1) {
    if (item > 0) {
        if (plot.getOrientation() == PlotOrientation.VERTICAL) {
            areaState.line.setLine(transX0, transY0, transX1, transY1);
        } else if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
            areaState.line.setLine(transY0, transX0, transY1, transX1);
        }
        g2.draw(areaState.line);
    }
}

private void drawPlotArea(Graphics2D g2, XYPlot plot, int series, XYAreaRendererState areaState, PlotOrientation orientation, double transX1, double transZero, Rectangle2D dataArea) {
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

        // Java2D has some issues drawing dashed lines around "large"
        // geometrical shapes - for example, see bug 6620013 in the
        // Java bug database.  So, we'll check if the outline is
        // dashed and, if it is, do our own clipping before drawing
        // the outline...
        Stroke outlineStroke = lookupSeriesOutlineStroke(series);
        if (outlineStroke instanceof BasicStroke) {
            BasicStroke bs = (BasicStroke) outlineStroke;
            if (bs.getDashArray() != null) {
                Area poly = new Area(areaState.area);
                // we make the clip region slightly larger than the
                // dataArea so that the clipped edges don't show lines
                // on the chart
                Area clip = new Area(new Rectangle2D.Double(
                        dataArea.getX() - 5.0, dataArea.getY() - 5.0,
                        dataArea.getWidth() + 10.0,
                        dataArea.getHeight() + 10.0));
                poly.intersect(clip);
                area = poly;
            }
        } // end of workaround

        g2.setStroke(outlineStroke);
        g2.setPaint(lookupSeriesOutlinePaint(series));
        g2.draw(area);
    }
}