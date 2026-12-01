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

    if (!isItemVisible(series, item, dataset)) {
        return;
    }

    EntityCollection entities = getEntityCollection(info);
    PlotOrientation orientation = plot.getOrientation();
    setupGraphics(g2, series, item);

    Point2D dataPoint = getDataPoint(dataset, series, item, domainAxis, rangeAxis, dataArea, plot);
    if (dataPoint == null) {
        return;
    }

    if (getPlotLines()) {
        handlePlotLines(g2, state, dataset, series, item, dataPoint, orientation, domainAxis, rangeAxis, dataArea, plot);
    }

    if (getBaseShapesVisible()) {
        drawShape(g2, series, item, dataPoint, orientation, dataArea, entities, dataset);
    }

    if (getPlotImages()) {
        drawImage(g2, plot, series, item, dataPoint, entities);
    }

    drawItemLabelIfVisible(g2, dataset, series, item, dataPoint, orientation);
    updateCrosshair(crosshairState, dataset, series, item, dataPoint, domainAxis, rangeAxis, plot, orientation);
    addEntityIfRequired(entities, dataArea, dataPoint, dataset, series, item);
}

private boolean isItemVisible(int series, int item, XYDataset dataset) {
    boolean visible = getItemVisible(series, item);
    if (visible) {
        double x = dataset.getXValue(series, item);
        double y = dataset.getYValue(series, item);
        visible = !Double.isNaN(x) && !Double.isNaN(y);
    }
    return visible;
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return (info != null) ? info.getOwner().getEntityCollection() : null;
}

private void setupGraphics(Graphics2D g2, int series, int item) {
    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));
}

private Point2D getDataPoint(XYDataset dataset, int series, int item, ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    double x = dataset.getXValue(series, item);
    double y = dataset.getYValue(series, item);
    if (Double.isNaN(x) || Double.isNaN(y)) {
        return null;
    }
    double transX = domainAxis.valueToJava2D(x, dataArea, plot.getDomainAxisEdge());
    double transY = rangeAxis.valueToJava2D(y, dataArea, plot.getRangeAxisEdge());
    return new Point2D.Double(transX, transY);
}

private void handlePlotLines(Graphics2D g2, XYItemRendererState state, XYDataset dataset, int series, int item, Point2D dataPoint, PlotOrientation orientation, ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    if (this.drawSeriesLineAsPath) {
        handleSeriesPath(g2, state, series, item, dataPoint, orientation, dataset);
    } else if (item > 0) {
        drawLineBetweenPoints(g2, state, dataset, series, item, dataPoint, orientation, domainAxis, rangeAxis, dataArea, plot);
    }
}

private void handleSeriesPath(Graphics2D g2, XYItemRendererState state, int series, int item, Point2D dataPoint, PlotOrientation orientation, XYDataset dataset) {
    State s = (State) state;
    if (s.getSeriesIndex() != series) {
        s.seriesPath.reset();
        s.lastPointGood = false;
        s.setSeriesIndex(series);
    }

    updateSeriesPath(s, dataPoint, orientation);
    if (item == dataset.getItemCount(series) - 1) {
        drawSeriesPath(g2, s, series);
    }
}

private void updateSeriesPath(State s, Point2D dataPoint, PlotOrientation orientation) {
    float x = (float) dataPoint.getX();
    float y = (float) dataPoint.getY();
    if (orientation == PlotOrientation.HORIZONTAL) {
        x = (float) dataPoint.getY();
        y = (float) dataPoint.getX();
    }
    if (s.isLastPointGood()) {
        s.seriesPath.lineTo(x, y);
    } else {
        s.seriesPath.moveTo(x, y);
    }
    s.setLastPointGood(true);
}

private void drawSeriesPath(Graphics2D g2, State s, int series) {
    g2.setStroke(lookupSeriesStroke(series));
    g2.setPaint(lookupSeriesPaint(series));
    g2.draw(s.seriesPath);
}

private void drawLineBetweenPoints(Graphics2D g2, XYItemRendererState state, XYDataset dataset, int series, int item, Point2D dataPoint, PlotOrientation orientation, ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    Point2D previousPoint = getDataPoint(dataset, series, item - 1, domainAxis, rangeAxis, dataArea, plot);
    if (previousPoint == null || !shouldDrawLine(dataset, series, item)) {
        return;
    }

    Line2D line = createLine(previousPoint, dataPoint, orientation);
    if (line.intersects(dataArea)) {
        g2.draw(line);
    }
}

private boolean shouldDrawLine(XYDataset dataset, int series, int item) {
    if (!getPlotDiscontinuous()) {
        return true;
    }
    double x1 = dataset.getXValue(series, item);
    double x0 = dataset.getXValue(series, item - 1);
    double gap = Math.abs(x1 - x0);
    if (this.gapThresholdType == UnitType.ABSOLUTE) {
        return gap <= this.gapThreshold;
    }
    double minX = dataset.getXValue(series, 0);
    double maxX = dataset.getXValue(series, dataset.getItemCount(series) - 1);
    double threshold = (maxX - minX) / dataset.getItemCount(series) * getGapThreshold();
    return gap <= threshold;
}

private Line2D createLine(Point2D p1, Point2D p2, PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Line2D.Double(p1.getY(), p1.getX(), p2.getY(), p2.getX());
    }
    return new Line2D.Double(p1.getX(), p1.getY(), p2.getX(), p2.getY());
}

private void drawShape(Graphics2D g2, int series, int item, Point2D dataPoint, PlotOrientation orientation, Rectangle2D dataArea, EntityCollection entities, XYDataset dataset) {
    Shape shape = getItemShape(series, item);
    shape = translateShape(shape, dataPoint, orientation);
    if (shape.intersects(dataArea)) {
        if (getItemShapeFilled(series, item)) {
            g2.fill(shape);
        } else {
            g2.draw(shape);
        }
        addEntity(entities, shape, dataset, series, item, dataPoint.getX(), dataPoint.getY());
    }
}

private Shape translateShape(Shape shape, Point2D dataPoint, PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return ShapeUtilities.createTranslatedShape(shape, dataPoint.getY(), dataPoint.getX());
    }
    return ShapeUtilities.createTranslatedShape(shape, dataPoint.getX(), dataPoint.getY());
}

private void drawImage(Graphics2D g2, XYPlot plot, int series, int item, Point2D dataPoint, EntityCollection entities) {
    Image image = getImage(plot, series, item, dataPoint.getX(), dataPoint.getY());
    if (image != null) {
        Point hotspot = getImageHotspot(plot, series, item, dataPoint.getX(), dataPoint.getY(), image);
        g2.drawImage(image, (int) (dataPoint.getX() - hotspot.getX()), (int) (dataPoint.getY() - hotspot.getY()), null);
        addEntity(entities, new Rectangle2D.Double(dataPoint.getX() - hotspot.getX(), dataPoint.getY() - hotspot.getY(), image.getWidth(null), image.getHeight(null)), null, series, item, dataPoint.getX(), dataPoint.getY());
    }
}

private void drawItemLabelIfVisible(Graphics2D g2, XYDataset dataset, int series, int item, Point2D dataPoint, PlotOrientation orientation) {
    if (isItemLabelVisible(series, item)) {
        double xx = dataPoint.getX();
        double yy = dataPoint.getY();
        if (orientation == PlotOrientation.HORIZONTAL) {
            xx = dataPoint.getY();
            yy = dataPoint.getX();
        }
        drawItemLabel(g2, orientation, dataset, series, item, xx, yy, dataset.getYValue(series, item) < 0.0);
    }
}

private void updateCrosshair(CrosshairState crosshairState, XYDataset dataset, int series, int item, Point2D dataPoint, ValueAxis domainAxis, ValueAxis rangeAxis, XYPlot plot, PlotOrientation orientation) {
    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, dataset.getXValue(series, item), dataset.getYValue(series, item), domainAxisIndex, rangeAxisIndex, dataPoint.getX(), dataPoint.getY(), orientation);
}

private void addEntityIfRequired(EntityCollection entities, Rectangle2D dataArea, Point2D dataPoint, XYDataset dataset, int series, int item) {
    if (entities != null && isPointInRect(dataArea, dataPoint.getX(), dataPoint.getY())) {
        addEntity(entities, null, dataset, series, item, dataPoint.getX(), dataPoint.getY());
    }
}