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

    if (!isItemVisible(series, item)) {
        return;
    }

    EntityCollection entities = getEntityCollection(info);
    PlotOrientation orientation = plot.getOrientation();
    Paint paint = getItemPaint(series, item);
    Stroke seriesStroke = getItemStroke(series, item);
    g2.setPaint(paint);
    g2.setStroke(seriesStroke);

    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);

    if (Double.isNaN(x1) || Double.isNaN(y1)) {
        return;
    }

    double transX1 = domainAxis.valueToJava2D(x1, dataArea, plot.getDomainAxisEdge());
    double transY1 = rangeAxis.valueToJava2D(y1, dataArea, plot.getRangeAxisEdge());

    if (getPlotLines()) {
        handlePlotLines(g2, state, dataset, series, item, orientation, transX1, transY1, dataArea, domainAxis, rangeAxis, plot);
    }

    if (getBaseShapesVisible()) {
        drawShape(g2, series, item, orientation, transX1, transY1, dataArea);
    }

    if (getPlotImages()) {
        drawImage(g2, plot, series, item, transX1, transY1);
    }

    drawItemLabelIfVisible(g2, dataset, series, item, orientation, transX1, transY1, y1);

    updateCrosshair(crosshairState, x1, y1, plot, domainAxis, rangeAxis, transX1, transY1, orientation);

    addEntityIfRequired(entities, dataset, series, item, transX1, transY1, dataArea);
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return (info != null) ? info.getOwner().getEntityCollection() : null;
}

private void handlePlotLines(Graphics2D g2, XYItemRendererState state, XYDataset dataset, int series, int item,
                             PlotOrientation orientation, double transX1, double transY1, Rectangle2D dataArea,
                             ValueAxis domainAxis, ValueAxis rangeAxis, XYPlot plot) {
    if (drawSeriesLineAsPath) {
        handleSeriesPath(g2, state, dataset, series, item, orientation, transX1, transY1);
    } else {
        drawLineBetweenPoints(g2, state, dataset, series, item, orientation, transX1, transY1, dataArea, domainAxis, rangeAxis, plot);
    }
}

private void handleSeriesPath(Graphics2D g2, XYItemRendererState state, XYDataset dataset, int series, int item,
                              PlotOrientation orientation, double transX1, double transY1) {
    State s = (State) state;
    if (s.getSeriesIndex() != series) {
        s.seriesPath.reset();
        s.lastPointGood = false;
        s.setSeriesIndex(series);
    }

    if (!Double.isNaN(transX1) && !Double.isNaN(transY1)) {
        float x = (float) transX1;
        float y = (float) transY1;
        if (orientation == PlotOrientation.HORIZONTAL) {
            x = (float) transY1;
            y = (float) transX1;
        }
        if (s.isLastPointGood()) {
            s.seriesPath.lineTo(x, y);
        } else {
            s.seriesPath.moveTo(x, y);
        }
        s.setLastPointGood(true);
    } else {
        s.setLastPointGood(false);
    }

    if (item == dataset.getItemCount(series) - 1 && s.seriesIndex == series) {
        g2.setStroke(lookupSeriesStroke(series));
        g2.setPaint(lookupSeriesPaint(series));
        g2.draw(s.seriesPath);
    }
}

private void drawLineBetweenPoints(Graphics2D g2, XYItemRendererState state, XYDataset dataset, int series, int item,
                                   PlotOrientation orientation, double transX1, double transY1, Rectangle2D dataArea,
                                   ValueAxis domainAxis, ValueAxis rangeAxis, XYPlot plot) {
    if (item == 0) {
        return;
    }

    double x0 = dataset.getXValue(series, item - 1);
    double y0 = dataset.getYValue(series, item - 1);

    if (Double.isNaN(x0) || Double.isNaN(y0)) {
        return;
    }

    if (getPlotDiscontinuous() && !isWithinGapThreshold(dataset, series, x0, x1)) {
        return;
    }

    double transX0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
    double transY0 = rangeAxis.valueToJava2D(y0, dataArea, plot.getRangeAxisEdge());

    if (Double.isNaN(transX0) || Double.isNaN(transY0)) {
        return;
    }

    Line2D line = createLine(orientation, transX0, transY0, transX1, transY1);
    if (line.intersects(dataArea)) {
        g2.draw(line);
    }
}

private boolean isWithinGapThreshold(XYDataset dataset, int series, double x0, double x1) {
    int numX = dataset.getItemCount(series);
    double minX = dataset.getXValue(series, 0);
    double maxX = dataset.getXValue(series, numX - 1);

    if (gapThresholdType == UnitType.ABSOLUTE) {
        return Math.abs(x1 - x0) <= gapThreshold;
    } else {
        return Math.abs(x1 - x0) <= ((maxX - minX) / numX * gapThreshold);
    }
}

private Line2D createLine(PlotOrientation orientation, double x0, double y0, double x1, double y1) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Line2D.Double(y0, x0, y1, x1);
    } else {
        return new Line2D.Double(x0, y0, x1, y1);
    }
}

private void drawShape(Graphics2D g2, int series, int item, PlotOrientation orientation, double transX1, double transY1, Rectangle2D dataArea) {
    Shape shape = getItemShape(series, item);
    shape = (orientation == PlotOrientation.HORIZONTAL)
            ? ShapeUtilities.createTranslatedShape(shape, transY1, transX1)
            : ShapeUtilities.createTranslatedShape(shape, transX1, transY1);

    if (shape.intersects(dataArea)) {
        if (getItemShapeFilled(series, item)) {
            g2.fill(shape);
        } else {
            g2.draw(shape);
        }
    }
}

private void drawImage(Graphics2D g2, XYPlot plot, int series, int item, double transX1, double transY1) {
    Image image = getImage(plot, series, item, transX1, transY1);
    if (image != null) {
        Point hotspot = getImageHotspot(plot, series, item, transX1, transY1, image);
        g2.drawImage(image, (int) (transX1 - hotspot.getX()), (int) (transY1 - hotspot.getY()), null);
    }
}

private void drawItemLabelIfVisible(Graphics2D g2, XYDataset dataset, int series, int item, PlotOrientation orientation, double transX1, double transY1, double y1) {
    if (isItemLabelVisible(series, item)) {
        double xx = (orientation == PlotOrientation.HORIZONTAL) ? transY1 : transX1;
        double yy = (orientation == PlotOrientation.HORIZONTAL) ? transX1 : transY1;
        drawItemLabel(g2, orientation, dataset, series, item, xx, yy, (y1 < 0.0));
    }
}

private void updateCrosshair(CrosshairState crosshairState, double x1, double y1, XYPlot plot, ValueAxis domainAxis, ValueAxis rangeAxis, double transX1, double transY1, PlotOrientation orientation) {
    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, x1, y1, domainAxisIndex, rangeAxisIndex, transX1, transY1, orientation);
}

private void addEntityIfRequired(EntityCollection entities, XYDataset dataset, int series, int item, double transX1, double transY1, Rectangle2D dataArea) {
    if (entities != null && isPointInRect(dataArea, transX1, transY1)) {
        addEntity(entities, null, dataset, series, item, transX1, transY1);
    }
}