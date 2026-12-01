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

    Shape imageArea = drawItemImage(g2, plot, series, item,
            translatedX, translatedY);
    if (imageArea != null) {
        entityArea = imageArea;
    }

    double itemX = orientation == PlotOrientation.HORIZONTAL
            ? translatedY : translatedX;
    double itemY = orientation == PlotOrientation.HORIZONTAL
            ? translatedX : translatedY;

    drawLabelIfVisible(g2, orientation, dataset, series, item,
            itemX, itemY, y);

    updateItemCrosshair(crosshairState, plot, domainAxis, rangeAxis,
            x, y, translatedX, translatedY, orientation);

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
            || !isLineWithinGapThreshold(dataset, series, previousX, x)) {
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

    if (itemVisible
            && !Double.isNaN(translatedX)
            && !Double.isNaN(translatedY)) {
        addPointToSeriesPath(state, orientation, translatedX, translatedY);
    } else {
        state.setLastPointGood(false);
    }

    if (item == dataset.getItemCount(series) - 1
            && state.getSeriesIndex() == series) {
        g2.setStroke(lookupSeriesStroke(series));
        g2.setPaint(lookupSeriesPaint(series));
        g2.draw(state.seriesPath);
    }
}

private void addPointToSeriesPath(State state,
                                  PlotOrientation orientation,
                                  double translatedX,
                                  double translatedY) {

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
    state.setLastPointGood(true);
}

private boolean isLineWithinGapThreshold(XYDataset dataset,
                                         int series,
                                         double previousX,
                                         double currentX) {

    if (!getPlotDiscontinuous()) {
        return true;
    }

    double gap = Math.abs(currentX - previousX);
    if (this.gapThresholdType == UnitType.ABSOLUTE) {
        return gap <= this.gapThreshold;
    }

    int itemCount = dataset.getItemCount(series);
    double minimumX = dataset.getXValue(series, 0);
    double maximumX = dataset.getXValue(series, itemCount - 1);
    double threshold = (maximumX - minimumX)
            / itemCount * getGapThreshold();

    return gap <= threshold;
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
                            double previousX,
                            double previousY,
                            double currentX,
                            double currentY) {

    if (orientation == PlotOrientation.HORIZONTAL) {
        state.workingLine.setLine(
                previousY, previousX, currentY, currentX);
    } else if (orientation == PlotOrientation.VERTICAL) {
        state.workingLine.setLine(
                previousX, previousY, currentX, currentY);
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
                            double translatedY) {

    if (!getPlotImages()) {
        return null;
    }

    Image image = getImage(plot, series, item, translatedX, translatedY);
    if (image == null) {
        return null;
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

private void drawLabelIfVisible(Graphics2D g2,
                                PlotOrientation orientation,
                                XYDataset dataset,
                                int series,
                                int item,
                                double x,
                                double y,
                                double dataY) {

    if (isItemLabelVisible(series, item)) {
        drawItemLabel(g2, orientation, dataset, series, item,
                x, y, dataY < 0.0);
    }
}

private void updateItemCrosshair(CrosshairState crosshairState,
                                 XYPlot plot,
                                 ValueAxis domainAxis,
                                 ValueAxis rangeAxis,
                                 double x,
                                 double y,
                                 double translatedX,
                                 double translatedY,
                                 PlotOrientation orientation) {

    int domainAxisIndex = plot.getDomainAxisIndex(domainAxis);
    int rangeAxisIndex = plot.getRangeAxisIndex(rangeAxis);

    updateCrosshairValues(crosshairState, x, y,
            domainAxisIndex, rangeAxisIndex,
            translatedX, translatedY, orientation);
}