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

    if (!getItemVisible(series, item)) {
        return;
    }

    IntervalXYDataset intervalDataset = (IntervalXYDataset) dataset;
    ValueInterval yInterval = getVisibleYInterval(
            intervalDataset, rangeAxis, series, item);
    if (yInterval == null) {
        return;
    }

    ValueInterval xInterval = getVisibleXInterval(
            intervalDataset, domainAxis, series, item);
    if (xInterval == null) {
        return;
    }

    xInterval = alignInterval(intervalDataset, xInterval, series, item);

    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge domainAxisEdge = plot.getDomainAxisEdge();
    Rectangle2D bar = createBar(
            dataArea,
            plot,
            domainAxis,
            rangeAxis,
            domainAxisEdge,
            orientation,
            xInterval,
            yInterval);

    RectangleEdge barBase = determineBarBase(
            orientation, yInterval.end, rangeAxis.isInverted());

    paintBar(g2, bar, barBase, series, item);
    drawLabelIfVisible(
            g2, dataset, plot, bar, yInterval.end, series, item);
    updateCrosshair(
            crosshairState,
            dataArea,
            plot,
            domainAxis,
            rangeAxis,
            domainAxisEdge,
            dataset,
            xInterval,
            series,
            item);
    addEntityIfAvailable(state, bar, dataset, series, item);
}

private ValueInterval getVisibleYInterval(IntervalXYDataset dataset,
                                          ValueAxis rangeAxis,
                                          int series,
                                          int item) {
    double start = this.useYInterval
            ? dataset.getStartYValue(series, item)
            : this.base;
    double end = this.useYInterval
            ? dataset.getEndYValue(series, item)
            : dataset.getYValue(series, item);

    return createVisibleInterval(start, end, rangeAxis);
}

private ValueInterval getVisibleXInterval(IntervalXYDataset dataset,
                                          ValueAxis domainAxis,
                                          int series,
                                          int item) {
    double start = dataset.getStartXValue(series, item);
    double end = dataset.getEndXValue(series, item);
    return createVisibleInterval(start, end, domainAxis);
}

private ValueInterval createVisibleInterval(double start,
                                            double end,
                                            ValueAxis axis) {
    if (Double.isNaN(start) || Double.isNaN(end)) {
        return null;
    }

    double lower = Math.min(start, end);
    double upper = Math.max(start, end);
    return axis.getRange().intersects(lower, upper)
            ? new ValueInterval(start, end)
            : null;
}

private ValueInterval alignInterval(IntervalXYDataset dataset,
                                    ValueInterval interval,
                                    int series,
                                    int item) {
    if (this.barAlignmentFactor < 0.0
            || this.barAlignmentFactor > 1.0) {
        return interval;
    }

    double width = interval.end - interval.start;
    double x = dataset.getXValue(series, item);
    double start = x - width * this.barAlignmentFactor;
    return new ValueInterval(start, start + width);
}

private Rectangle2D createBar(Rectangle2D dataArea,
                              XYPlot plot,
                              ValueAxis domainAxis,
                              ValueAxis rangeAxis,
                              RectangleEdge domainAxisEdge,
                              PlotOrientation orientation,
                              ValueInterval xInterval,
                              ValueInterval yInterval) {

    double translatedStartY = rangeAxis.valueToJava2D(
            yInterval.start, dataArea, plot.getRangeAxisEdge());
    double translatedEndY = rangeAxis.valueToJava2D(
            yInterval.end, dataArea, plot.getRangeAxisEdge());

    double translatedStartX = domainAxis.valueToJava2D(
            xInterval.start, dataArea, domainAxisEdge);
    double translatedEndX = domainAxis.valueToJava2D(
            xInterval.end, dataArea, domainAxisEdge);

    double lowerY = Math.min(translatedStartY, translatedEndY);
    double upperY = Math.max(translatedStartY, translatedEndY);
    double left = Math.min(translatedStartX, translatedEndX);
    double width = Math.max(
            1.0, Math.abs(translatedEndX - translatedStartX));

    double margin = getMargin();
    if (margin > 0.0) {
        double cut = width * margin;
        width -= cut;
        left += cut / 2.0;
    }

    if (orientation == PlotOrientation.HORIZONTAL) {
        lowerY = Math.max(lowerY, dataArea.getMinX());
        upperY = Math.min(upperY, dataArea.getMaxX());
        return new Rectangle2D.Double(
                lowerY, left, upperY - lowerY, width);
    }

    lowerY = Math.max(lowerY, dataArea.getMinY());
    upperY = Math.min(upperY, dataArea.getMaxY());
    return new Rectangle2D.Double(
            left, lowerY, width, upperY - lowerY);
}

private RectangleEdge determineBarBase(PlotOrientation orientation,
                                       double value,
                                       boolean inverted) {
    boolean positive = value > 0.0;

    if (orientation == PlotOrientation.HORIZONTAL) {
        return positive == inverted
                ? RectangleEdge.RIGHT
                : RectangleEdge.LEFT;
    }

    return positive == inverted
            ? RectangleEdge.TOP
            : RectangleEdge.BOTTOM;
}

private void paintBar(Graphics2D g2,
                      Rectangle2D bar,
                      RectangleEdge barBase,
                      int series,
                      int item) {
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(
                g2, this, series, item, bar, barBase, !this.useYInterval);
    }
    this.barPainter.paintBar(
            g2, this, series, item, bar, barBase);
}

private void drawLabelIfVisible(Graphics2D g2,
                                XYDataset dataset,
                                XYPlot plot,
                                Rectangle2D bar,
                                double value,
                                int series,
                                int item) {
    if (!isItemLabelVisible(series, item)) {
        return;
    }

    XYItemLabelGenerator generator =
            getItemLabelGenerator(series, item);
    drawItemLabel(
            g2, dataset, series, item, plot, generator, bar, value < 0.0);
}

private void updateCrosshair(CrosshairState crosshairState,
                             Rectangle2D dataArea,
                             XYPlot plot,
                             ValueAxis domainAxis,
                             ValueAxis rangeAxis,
                             RectangleEdge domainAxisEdge,
                             XYDataset dataset,
                             ValueInterval xInterval,
                             int series,
                             int item) {
    double x = (xInterval.start + xInterval.end) / 2.0;
    double y = dataset.getYValue(series, item);
    double translatedX = domainAxis.valueToJava2D(
            x, dataArea, domainAxisEdge);
    double translatedY = rangeAxis.valueToJava2D(
            y, dataArea, plot.getRangeAxisEdge());

    updateCrosshairValues(
            crosshairState,
            x,
            y,
            plot.getDomainAxisIndex(domainAxis),
            plot.getRangeAxisIndex(rangeAxis),
            translatedX,
            translatedY,
            plot.getOrientation());
}

private void addEntityIfAvailable(XYItemRendererState state,
                                  Rectangle2D bar,
                                  XYDataset dataset,
                                  int series,
                                  int item) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, bar, dataset, series, item, 0.0, 0.0);
    }
}

private static final class ValueInterval {

    private final double start;
    private final double end;

    private ValueInterval(double start, double end) {
        this.start = start;
        this.end = end;
    }
}