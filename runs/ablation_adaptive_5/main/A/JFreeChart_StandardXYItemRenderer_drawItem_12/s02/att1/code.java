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

    EntityCollection entities = getEntityCollection(info);
    PlotOrientation orientation = plot.getOrientation();

    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));

    double x = dataset.getXValue(series, item);
    double y = dataset.getYValue(series, item);
    boolean itemVisible = getItemVisible(series, item)
            && !Double.isNaN(x)
            && !Double.isNaN(y);

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();
    double translatedX = domainAxis.valueToJava2D(x, dataArea, domainEdge);
    double translatedY = rangeAxis.valueToJava2D(y, dataArea, rangeEdge);

    if (!drawItemLine(g2, state, dataArea, orientation, domainAxis, rangeAxis,
            dataset, series, item, itemVisible, x, translatedX, translatedY,
            domainEdge, rangeEdge)) {
        return;
    }

    if (!itemVisible) {
        return;
    }

    Shape entityArea = drawItemShape(g2, dataArea, orientation, series, item,
            translatedX, translatedY);

    entityArea = drawItemImage(g2, plot, series, item, translatedX,
            translatedY, entityArea);

    double itemX = orientation == PlotOrientation.HORIZONTAL
            ? translatedY : translatedX;
    double itemY = orientation == PlotOrientation.HORIZONTAL
            ? translatedX : translatedY;

    if (isItemLabelVisible(series, item)) {
        drawItemLabel(g2, orientation, dataset, series, item, itemX, itemY,
                y < 0.0);
    }

    updateCrosshairValues(
            crosshairState,
            x,
            y,
            plot.getDomainAxisIndex(domainAxis),
            plot.getRangeAxisIndex(rangeAxis),
            translatedX,
            translatedY,
            orientation);

    if (entities != null && isPointInRect(dataArea, itemX, itemY)) {
        addEntity(entities, entityArea, dataset, series, item, itemX, itemY);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return info == null ? null : info.getOwner().getEntityCollection();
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
                             double x,
                             double translatedX,
                             double translatedY,
                             RectangleEdge domainEdge,
                             RectangleEdge rangeEdge) {

    if (!getPlotLines()) {
        return true;
    }

    if (this.drawSeriesLineAsPath) {
        updateSeriesPath(g2, (State) state, orientation, dataset, series, item,
                itemVisible, translatedX, translatedY);
        return true;
    }

    if (item == 0 || !itemVisible) {
        return true;
    }

    double previousX = dataset.getXValue(series, item - 1);
    double previousY = dataset.getYValue(series, item - 1);
    if (Double.isNaN(previousX) || Double.isNaN(previousY)
            || !isLineWithinGap(dataset, series, x, previousX)) {
        return true;
    }

    double translatedPreviousX = domainAxis.valueToJava2D(
            previousX, dataArea, domainEdge);
    double translatedPreviousY = rangeAxis.valueToJava2D(
            previousY, dataArea, rangeEdge);

    if (hasNaN(translatedPreviousX, translatedPreviousY,
            translatedX, translatedY)) {
        return false;
    }

    setWorkingLine(state, orientation, translatedPreviousX,
            translatedPreviousY, translatedX, translatedY);

    if (state.workingLine.intersects(dataArea)) {
        g2.draw(state.workingLine);
    }
    return true;
}

private void updateSeriesPath(Graphics2D g2,
                              State state,
                              PlotOrientation orientation,
                              XYDataset dataset,
                              int series,
                              int item,
                              boolean itemVisible,
                              double translatedX,
                              double translatedY) {

    if (state.getSeriesIndex() != series) {
        state.seriesPath.reset();
        state.setLastPointGood(false);
        state.setSeriesIndex(series);
    }

    boolean validPoint = itemVisible
            && !Double.isNaN(translatedX)
            && !Double.isNaN(translatedY);

    if (validPoint) {
        float pathX = (float) translatedX;
        float pathY = (float) translatedY;

        if (orientation == PlotOrientation.HORIZONTAL) {
            pathX = (float) translatedY;
            pathY = (float) translatedX;
        }

        if (state.isLastPointGood()) {
            state.seriesPath.lineTo(pathX, pathY);
        } else {
            state.seriesPath.moveTo(pathX, pathY);
        }
    }

    state.setLastPointGood(validPoint);

    boolean lastItem = item == dataset.getItemCount(series) - 1;
    if (lastItem && state.getSeriesIndex() == series) {
        g2.setStroke(lookupSeriesStroke(series));
        g2.setPaint(lookupSeriesPaint(series));
        g2.draw(state.seriesPath);
    }
}

private boolean isLineWithinGap(XYDataset dataset,
                                int series,
                                double x,
                                double previousX) {

    if (!getPlotDiscontinuous()) {
        return true;
    }

    double allowedGap = this.gapThreshold;
    if (this.gapThresholdType != UnitType.ABSOLUTE) {
        int itemCount = dataset.getItemCount(series);
        double minimumX = dataset.getXValue(series, 0);
        double maximumX = dataset.getXValue(series, itemCount - 1);
        allowedGap = (maximumX - minimumX) / itemCount * getGapThreshold();
    }

    return Math.abs(x - previousX) <= allowedGap;
}

private boolean hasNaN(double first,
                       double second,
                       double third,
                       double fourth) {
    return Double.isNaN(first)
            || Double.isNaN(second)
            || Double.isNaN(third)
            || Double.isNaN(fourth);
}

private void setWorkingLine(XYItemRendererState state,
                            PlotOrientation orientation,
                            double x0,
                            double y0,
                            double x1,
                            double y1) {

    if (orientation == PlotOrientation.HORIZONTAL) {
        state.workingLine.setLine(y0, x0, y1, x1);
    } else if (orientation == PlotOrientation.VERTICAL) {
        state.workingLine.setLine(x0, y0, x1, y1);
    }
}

private Shape drawItemShape(Graphics2D g2,
                            Rectangle2D dataArea,
                            PlotOrientation orientation,
                            int series,
                            int item,
                            double translatedX,
                            double translatedY) {

    if (!getBaseShapesVisible()) {
        return null;
    }

    Shape shape = getItemShape(series, item);
    if (orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(
                shape, translatedY, translatedX);
    } else if (orientation == PlotOrientation.VERTICAL) {
        shape = ShapeUtilities.createTranslatedShape(
                shape, translatedX, translatedY);
    }

    if (shape.intersects(dataArea)) {
        if (getItemShapeFilled(series, item)) {
            g2.fill(shape);
        } else {
            g2.draw(shape);
        }
    }

    return shape;
}

private Shape drawItemImage(Graphics2D g2,
                            XYPlot plot,
                            int series,
                            int item,
                            double translatedX,
                            double translatedY,
                            Shape currentEntityArea) {

    if (!getPlotImages()) {
        return currentEntityArea;
    }

    Image image = getImage(
            plot, series, item, translatedX, translatedY);
    if (image == null) {
        return currentEntityArea;
    }

    Point hotspot = getImageHotspot(
            plot, series, item, translatedX, translatedY, image);
    double imageX = translatedX - hotspot.getX();
    double imageY = translatedY - hotspot.getY();

    g2.drawImage(image, (int) imageX, (int) imageY, null);

    return new Rectangle2D.Double(
            imageX,
            imageY,
            image.getWidth(null),
            image.getHeight(null));
}