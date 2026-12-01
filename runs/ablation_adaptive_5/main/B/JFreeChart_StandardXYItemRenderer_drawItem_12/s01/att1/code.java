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

    boolean itemVisible = getItemVisible(series, item);
    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);

    if (Double.isNaN(x1) || Double.isNaN(y1)) {
        itemVisible = false;
    }

    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();

    double transX1 = domainAxis.valueToJava2D(
            x1, dataArea, xAxisLocation);
    double transY1 = rangeAxis.valueToJava2D(
            y1, dataArea, yAxisLocation);

    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));

    if (!drawItemLine(g2, state, dataArea, orientation, domainAxis,
            rangeAxis, dataset, series, item, itemVisible, x1,
            transX1, transY1, xAxisLocation, yAxisLocation)) {
        return;
    }

    if (!itemVisible) {
        return;
    }

    Shape entityArea = drawItemShape(g2, dataArea, orientation, series,
            item, transX1, transY1);

    Shape imageArea = drawItemImage(g2, plot, series, item,
            transX1, transY1);
    if (imageArea != null) {
        entityArea = imageArea;
    }

    double xx = transX1;
    double yy = transY1;
    if (orientation == PlotOrientation.HORIZONTAL) {
        xx = transY1;
        yy = transX1;
    }

    if (isItemLabelVisible(series, item)) {
        drawItemLabel(g2, orientation, dataset, series, item, xx, yy,
                y1 < 0.0);
    }

    updateCrosshairValues(crosshairState, x1, y1,
            plot.getDomainAxisIndex(domainAxis),
            plot.getRangeAxisIndex(rangeAxis),
            transX1, transY1, orientation);

    EntityCollection entities = getEntityCollection(info);
    if (entities != null && isPointInRect(dataArea, xx, yy)) {
        addEntity(entities, entityArea, dataset, series, item, xx, yy);
    }
}

private boolean drawItemLine(Graphics2D g2,
                             XYItemRendererState state,
                             Rectangle2D dataArea,
                             PlotOrientation orientation,
                             ValueAxis domainAxis,
                             ValueAxis rangeAxis,
                             XYDataset dataset,
                             int series,
                             int item,
                             boolean itemVisible,
                             double x1,
                             double transX1,
                             double transY1,
                             RectangleEdge xAxisLocation,
                             RectangleEdge yAxisLocation) {

    if (!getPlotLines()) {
        return true;
    }

    if (this.drawSeriesLineAsPath) {
        updateSeriesPath(g2, state, orientation, dataset, series, item,
                itemVisible, transX1, transY1);
        return true;
    }

    if (item == 0 || !itemVisible) {
        return true;
    }

    double x0 = dataset.getXValue(series, item - 1);
    double y0 = dataset.getYValue(series, item - 1);
    if (Double.isNaN(x0) || Double.isNaN(y0)) {
        return true;
    }

    if (!isLineWithinGapThreshold(dataset, series, x0, x1)) {
        return true;
    }

    double transX0 = domainAxis.valueToJava2D(
            x0, dataArea, xAxisLocation);
    double transY0 = rangeAxis.valueToJava2D(
            y0, dataArea, yAxisLocation);

    if (Double.isNaN(transX0) || Double.isNaN(transY0)
            || Double.isNaN(transX1) || Double.isNaN(transY1)) {
        return false;
    }

    setWorkingLine(state, orientation, transX0, transY0,
            transX1, transY1);

    if (state.workingLine.intersects(dataArea)) {
        g2.draw(state.workingLine);
    }
    return true;
}

private void updateSeriesPath(Graphics2D g2,
                              XYItemRendererState state,
                              PlotOrientation orientation,
                              XYDataset dataset,
                              int series,
                              int item,
                              boolean itemVisible,
                              double transX1,
                              double transY1) {

    State rendererState = (State) state;
    if (rendererState.getSeriesIndex() != series) {
        rendererState.seriesPath.reset();
        rendererState.setLastPointGood(false);
        rendererState.setSeriesIndex(series);
    }

    boolean validPoint = itemVisible
            && !Double.isNaN(transX1)
            && !Double.isNaN(transY1);

    if (validPoint) {
        float x = (float) transX1;
        float y = (float) transY1;

        if (orientation == PlotOrientation.HORIZONTAL) {
            x = (float) transY1;
            y = (float) transX1;
        }

        if (rendererState.isLastPointGood()) {
            rendererState.seriesPath.lineTo(x, y);
        }
        else {
            rendererState.seriesPath.moveTo(x, y);
        }
        rendererState.setLastPointGood(true);
    }
    else {
        rendererState.setLastPointGood(false);
    }

    if (item == dataset.getItemCount(series) - 1
            && rendererState.getSeriesIndex() == series) {
        g2.setStroke(lookupSeriesStroke(series));
        g2.setPaint(lookupSeriesPaint(series));
        g2.draw(rendererState.seriesPath);
    }
}

private boolean isLineWithinGapThreshold(XYDataset dataset,
                                         int series,
                                         double x0,
                                         double x1) {

    if (!getPlotDiscontinuous()) {
        return true;
    }

    if (this.gapThresholdType == UnitType.ABSOLUTE) {
        return Math.abs(x1 - x0) <= this.gapThreshold;
    }

    int itemCount = dataset.getItemCount(series);
    double minX = dataset.getXValue(series, 0);
    double maxX = dataset.getXValue(series, itemCount - 1);
    double threshold = (maxX - minX) / itemCount * getGapThreshold();
    return Math.abs(x1 - x0) <= threshold;
}

private void setWorkingLine(XYItemRendererState state,
                            PlotOrientation orientation,
                            double transX0,
                            double transY0,
                            double transX1,
                            double transY1) {

    if (orientation == PlotOrientation.HORIZONTAL) {
        state.workingLine.setLine(
                transY0, transX0, transY1, transX1);
    }
    else if (orientation == PlotOrientation.VERTICAL) {
        state.workingLine.setLine(
                transX0, transY0, transX1, transY1);
    }
}

private Shape drawItemShape(Graphics2D g2,
                            Rectangle2D dataArea,
                            PlotOrientation orientation,
                            int series,
                            int item,
                            double transX1,
                            double transY1) {

    if (!getBaseShapesVisible()) {
        return null;
    }

    Shape shape = getItemShape(series, item);
    if (orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(
                shape, transY1, transX1);
    }
    else if (orientation == PlotOrientation.VERTICAL) {
        shape = ShapeUtilities.createTranslatedShape(
                shape, transX1, transY1);
    }

    if (shape.intersects(dataArea)) {
        if (getItemShapeFilled(series, item)) {
            g2.fill(shape);
        }
        else {
            g2.draw(shape);
        }
    }
    return shape;
}

private Shape drawItemImage(Graphics2D g2,
                            XYPlot plot,
                            int series,
                            int item,
                            double transX1,
                            double transY1) {

    if (!getPlotImages()) {
        return null;
    }

    Image image = getImage(plot, series, item, transX1, transY1);
    if (image == null) {
        return null;
    }

    Point hotspot = getImageHotspot(
            plot, series, item, transX1, transY1, image);
    double imageX = transX1 - hotspot.getX();
    double imageY = transY1 - hotspot.getY();

    g2.drawImage(image, (int) imageX, (int) imageY, null);
    return new Rectangle2D.Double(
            imageX, imageY, image.getWidth(null), image.getHeight(null));
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    if (info == null) {
        return null;
    }
    return info.getOwner().getEntityCollection();
}