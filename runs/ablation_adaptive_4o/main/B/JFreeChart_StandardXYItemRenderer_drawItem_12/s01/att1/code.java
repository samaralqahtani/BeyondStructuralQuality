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

    Shape entityArea = initializeEntityArea(info);
    PlotOrientation orientation = plot.getOrientation();
    setupGraphics(g2, series, item);

    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    if (Double.isNaN(x1) || Double.isNaN(y1)) {
        return;
    }

    double transX1 = domainAxis.valueToJava2D(x1, dataArea, plot.getDomainAxisEdge());
    double transY1 = rangeAxis.valueToJava2D(y1, dataArea, plot.getRangeAxisEdge());

    if (getPlotLines()) {
        drawLines(g2, state, dataset, series, item, orientation, transX1, transY1, dataArea, domainAxis, rangeAxis);
    }

    if (getBaseShapesVisible()) {
        entityArea = drawShapes(g2, series, item, orientation, transX1, transY1, dataArea);
    }

    if (getPlotImages()) {
        entityArea = drawImages(g2, plot, series, item, transX1, transY1);
    }

    double xx = orientation == PlotOrientation.HORIZONTAL ? transY1 : transX1;
    double yy = orientation == PlotOrientation.HORIZONTAL ? transX1 : transY1;

    drawItemLabelIfNeeded(g2, dataset, series, item, xx, yy, y1);
    updateCrosshair(crosshairState, x1, y1, plot, domainAxis, rangeAxis, transX1, transY1, orientation);
    addEntityIfNeeded(info, entityArea, dataset, series, item, xx, yy, dataArea);
}

private Shape initializeEntityArea(PlotRenderingInfo info) {
    return (info != null) ? info.getOwner().getEntityCollection() : null;
}

private void setupGraphics(Graphics2D g2, int series, int item) {
    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));
}

private void drawLines(Graphics2D g2, XYItemRendererState state, XYDataset dataset, int series, int item,
                       PlotOrientation orientation, double transX1, double transY1, Rectangle2D dataArea,
                       ValueAxis domainAxis, ValueAxis rangeAxis) {
    if (this.drawSeriesLineAsPath) {
        drawSeriesLineAsPath(g2, (State) state, dataset, series, item, orientation, transX1, transY1);
    } else if (item > 0) {
        drawLineBetweenPoints(g2, state, dataset, series, item, orientation, transX1, transY1, dataArea, domainAxis, rangeAxis);
    }
}

private void drawSeriesLineAsPath(Graphics2D g2, State state, XYDataset dataset, int series, int item,
                                  PlotOrientation orientation, double transX1, double transY1) {
    if (state.getSeriesIndex() != series) {
        state.seriesPath.reset();
        state.lastPointGood = false;
        state.setSeriesIndex(series);
    }

    if (!Double.isNaN(transX1) && !Double.isNaN(transY1)) {
        float x = (float) transX1;
        float y = (float) transY1;
        if (orientation == PlotOrientation.HORIZONTAL) {
            x = (float) transY1;
            y = (float) transX1;
        }
        if (state.isLastPointGood()) {
            state.seriesPath.lineTo(x, y);
        } else {
            state.seriesPath.moveTo(x, y);
        }
        state.setLastPointGood(true);
    } else {
        state.setLastPointGood(false);
    }

    if (item == dataset.getItemCount(series) - 1 && state.getSeriesIndex() == series) {
        g2.setStroke(lookupSeriesStroke(series));
        g2.setPaint(lookupSeriesPaint(series));
        g2.draw(state.seriesPath);
    }
}

private void drawLineBetweenPoints(Graphics2D g2, XYItemRendererState state, XYDataset dataset, int series, int item,
                                   PlotOrientation orientation, double transX1, double transY1, Rectangle2D dataArea,
                                   ValueAxis domainAxis, ValueAxis rangeAxis) {
    double x0 = dataset.getXValue(series, item - 1);
    double y0 = dataset.getYValue(series, item - 1);

    if (!Double.isNaN(x0) && !Double.isNaN(y0) && shouldDrawLine(dataset, series, x0, x1)) {
        double transX0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
        double transY0 = rangeAxis.valueToJava2D(y0, dataArea, plot.getRangeAxisEdge());

        if (!Double.isNaN(transX0) && !Double.isNaN(transY0)) {
            if (orientation == PlotOrientation.HORIZONTAL) {
                state.workingLine.setLine(transY0, transX0, transY1, transX1);
            } else {
                state.workingLine.setLine(transX0, transY0, transX1, transY1);
            }

            if (state.workingLine.intersects(dataArea)) {
                g2.draw(state.workingLine);
            }
        }
    }
}

private boolean shouldDrawLine(XYDataset dataset, int series, double x0, double x1) {
    if (!getPlotDiscontinuous()) {
        return true;
    }

    int numX = dataset.getItemCount(series);
    double minX = dataset.getXValue(series, 0);
    double maxX = dataset.getXValue(series, numX - 1);

    if (this.gapThresholdType == UnitType.ABSOLUTE) {
        return Math.abs(x1 - x0) <= this.gapThreshold;
    } else {
        return Math.abs(x1 - x0) <= ((maxX - minX) / numX * getGapThreshold());
    }
}

private Shape drawShapes(Graphics2D g2, int series, int item, PlotOrientation orientation,
                         double transX1, double transY1, Rectangle2D dataArea) {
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
    return shape;
}

private Shape drawImages(Graphics2D g2, XYPlot plot, int series, int item, double transX1, double transY1) {
    Image image = getImage(plot, series, item, transX1, transY1);
    if (image != null) {
        Point hotspot = getImageHotspot(plot, series, item, transX1, transY1, image);
        g2.drawImage(image, (int) (transX1 - hotspot.getX()), (int) (transY1 - hotspot.getY()), null);
        return new Rectangle2D.Double(transX1 - hotspot.getX(), transY1 - hotspot.getY(),
                image.getWidth(null), image.getHeight(null));
    }
    return null;
}

private void drawItemLabelIfNeeded(Graphics2D g2, XYDataset dataset, int series, int item, double xx, double yy, double y1) {
    if (isItemLabelVisible(series, item)) {
        drawItemLabel(g2, plot.getOrientation(), dataset, series, item, xx, yy, y1 < 0.0);
    }
}

private void updateCrosshair(CrosshairState crosshairState, double x1, double y1, XYPlot plot,
                             ValueAxis domainAxis, ValueAxis rangeAxis, double transX1, double transY1,
                             PlotOrientation orientation) {
    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);
    updateCrosshairValues(crosshairState, x1, y1, domainAxisIndex, rangeAxisIndex, transX1, transY1, orientation);
}

private void addEntityIfNeeded(PlotRenderingInfo info, Shape entityArea, XYDataset dataset, int series, int item,
                               double xx, double yy, Rectangle2D dataArea) {
    if (info != null && isPointInRect(dataArea, xx, yy)) {
        addEntity(info.getOwner().getEntityCollection(), entityArea, dataset, series, item, xx, yy);
    }
}