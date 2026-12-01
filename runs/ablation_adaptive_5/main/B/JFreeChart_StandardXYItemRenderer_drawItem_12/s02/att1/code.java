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
    double x = dataset.getXValue(series, item);
    double y = dataset.getYValue(series, item);

    if (Double.isNaN(x) || Double.isNaN(y)) {
        itemVisible = false;
    }

    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();
    double transX = domainAxis.valueToJava2D(x, dataArea, domainEdge);
    double transY = rangeAxis.valueToJava2D(y, dataArea, rangeEdge);

    g2.setPaint(getItemPaint(series, item));
    g2.setStroke(getItemStroke(series, item));

    if (!drawItemLine(g2, state, dataArea, dataset, domainAxis, rangeAxis,
            domainEdge, rangeEdge, orientation, series, item, itemVisible,
            x, transX, transY)) {
        return;
    }

    if (!itemVisible) {
        return;
    }

    Shape entityArea = drawItemShape(
            g2, dataArea, orientation, series, item, transX, transY
    );

    Shape imageArea = drawItemImage(
            g2, plot, series, item, transX, transY
    );
    if (imageArea != null) {
        entityArea = imageArea;
    }

    double xx = transX;
    double yy = transY;
    if (orientation == PlotOrientation.HORIZONTAL) {
        xx = transY;
        yy = transX;
    }

    if (isItemLabelVisible(series, item)) {
        drawItemLabel(g2, orientation, dataset, series, item,
                xx, yy, y < 0.0);
    }

    updateCrosshairValues(
            crosshairState, x, y,
            plot.getDomainAxisIndex(domainAxis),
            plot.getRangeAxisIndex(rangeAxis),
            transX, transY, orientation
    );

    EntityCollection entities = getEntityCollection(info);
    if (entities != null && isPointInRect(dataArea, xx, yy)) {
        addEntity(entities, entityArea, dataset, series, item, xx, yy);
    }
}

private boolean drawItemLine(Graphics2D g2,
                             XYItemRendererState state,
                             Rectangle2D dataArea,
                             XYDataset dataset,
                             ValueAxis domainAxis,
                             ValueAxis rangeAxis,
                             RectangleEdge domainEdge,
                             RectangleEdge rangeEdge,
                             PlotOrientation orientation,
                             int series,
                             int item,
                             boolean itemVisible,
                             double x,
                             double transX,
                             double transY) {

    if (!getPlotLines()) {
        return true;
    }

    if (this.drawSeriesLineAsPath) {
        updateSeriesPath(g2, state, dataset, orientation, series, item,
                itemVisible, transX, transY);
        return true;
    }

    return drawLineToPreviousItem(
            g2, state, dataArea, dataset, domainAxis, rangeAxis,
            domainEdge, rangeEdge, orientation, series, item,
            itemVisible, x, transX, transY
    );
}

private void updateSeriesPath(Graphics2D g2,
                              XYItemRendererState state,
                              XYDataset dataset,
                              PlotOrientation orientation,
                              int series,
                              int item,
                              boolean itemVisible,
                              double transX,
                              double transY) {

    State rendererState = (State) state;
    if (rendererState.getSeriesIndex() != series) {
        rendererState.seriesPath.reset();
        rendererState.setLastPointGood(false);
        rendererState.setSeriesIndex(series);
    }

    boolean pointGood = itemVisible
            && !Double.isNaN(transX)
            && !Double.isNaN(transY);

    if (pointGood) {
        float pathX = (float) transX;
        float pathY = (float) transY;

        if (orientation == PlotOrientation.HORIZONTAL) {
            pathX = (float) transY;
            pathY = (float) transX;
        }

        if (rendererState.isLastPointGood()) {
            rendererState.seriesPath.lineTo(pathX, pathY);
        }
        else {
            rendererState.seriesPath.moveTo(pathX, pathY);
        }
    }

    rendererState.setLastPointGood(pointGood);

    if (item == dataset.getItemCount(series) - 1
            && rendererState.getSeriesIndex() == series) {
        g2.setStroke(lookupSeriesStroke(series));
        g2.setPaint(lookupSeriesPaint(series));
        g2.draw(rendererState.seriesPath);
    }
}

private boolean drawLineToPreviousItem(Graphics2D g2,
                                       XYItemRendererState state,
                                       Rectangle2D dataArea,
                                       XYDataset dataset,
                                       ValueAxis domainAxis,
                                       ValueAxis rangeAxis,
                                       RectangleEdge domainEdge,
                                       RectangleEdge rangeEdge,
                                       PlotOrientation orientation,
                                       int series,
                                       int item,
                                       boolean itemVisible,
                                       double x,
                                       double transX,
                                       double transY) {

    if (item == 0 || !itemVisible) {
        return true;
    }

    double previousX = dataset.getXValue(series, item - 1);
    double previousY = dataset.getYValue(series, item - 1);

    if (Double.isNaN(previousX) || Double.isNaN(previousY)) {
        return true;
    }

    if (!isLineWithinGapThreshold(dataset, series, previousX, x)) {
        return true;
    }

    double previousTransX = domainAxis.valueToJava2D(
            previousX, dataArea, domainEdge
    );
    double previousTransY = rangeAxis.valueToJava2D(
            previousY, dataArea, rangeEdge
    );

    if (Double.isNaN(previousTransX) || Double.isNaN(previousTransY)
            || Double.isNaN(transX) || Double.isNaN(transY)) {
        return false;
    }

    setWorkingLine(state.workingLine, orientation,
            previousTransX, previousTransY, transX, transY);

    if (state.workingLine.intersects(dataArea)) {
        g2.draw(state.workingLine);
    }
    return true;
}

private boolean isLineWithinGapThreshold(XYDataset dataset,
                                         int series,
                                         double previousX,
                                         double x) {

    if (!getPlotDiscontinuous()) {
        return true;
    }

    if (this.gapThresholdType == UnitType.ABSOLUTE) {
        return Math.abs(x - previousX) <= this.gapThreshold;
    }

    int itemCount = dataset.getItemCount(series);
    double minimumX = dataset.getXValue(series, 0);
    double maximumX = dataset.getXValue(series, itemCount - 1);
    double threshold = (maximumX - minimumX)
            / itemCount * getGapThreshold();

    return Math.abs(x - previousX) <= threshold;
}

private void setWorkingLine(Line2D line,
                            PlotOrientation orientation,
                            double x0,
                            double y0,
                            double x1,
                            double y1) {

    if (orientation == PlotOrientation.HORIZONTAL) {
        line.setLine(y0, x0, y1, x1);
    }
    else if (orientation == PlotOrientation.VERTICAL) {
        line.setLine(x0, y0, x1, y1);
    }
}

private Shape drawItemShape(Graphics2D g2,
                            Rectangle2D dataArea,
                            PlotOrientation orientation,
                            int series,
                            int item,
                            double transX,
                            double transY) {

    if (!getBaseShapesVisible()) {
        return null;
    }

    Shape shape = getItemShape(series, item);
    if (orientation == PlotOrientation.HORIZONTAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, transY, transX);
    }
    else if (orientation == PlotOrientation.VERTICAL) {
        shape = ShapeUtilities.createTranslatedShape(shape, transX, transY);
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
                            double transX,
                            double transY) {

    if (!getPlotImages()) {
        return null;
    }

    Image image = getImage(plot, series, item, transX, transY);
    if (image == null) {
        return null;
    }

    Point hotspot = getImageHotspot(
            plot, series, item, transX, transY, image
    );
    double imageX = transX - hotspot.getX();
    double imageY = transY - hotspot.getY();

    g2.drawImage(image, (int) imageX, (int) imageY, null);

    return new Rectangle2D.Double(
            imageX, imageY, image.getWidth(null), image.getHeight(null)
    );
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    if (info == null) {
        return null;
    }
    return info.getOwner().getEntityCollection();
}