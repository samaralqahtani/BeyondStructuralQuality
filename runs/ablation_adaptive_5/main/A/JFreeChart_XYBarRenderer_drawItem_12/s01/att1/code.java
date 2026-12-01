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
    Bounds yBounds = getYBounds(intervalDataset, series, item);
    if (!isValidAndVisible(yBounds, rangeAxis)) {
        return;
    }

    Bounds xBounds = getXBounds(intervalDataset, series, item);
    if (!isValidAndVisible(xBounds, domainAxis)) {
        return;
    }

    xBounds = alignXBounds(intervalDataset, series, item, xBounds);

    RectangleEdge domainAxisEdge = plot.getDomainAxisEdge();
    Rectangle2D bar = createBar(
            dataArea, plot, domainAxis, rangeAxis, domainAxisEdge,
            xBounds, yBounds);

    RectangleEdge barBase = determineBarBase(
            plot.getOrientation(), yBounds.end, rangeAxis.isInverted());

    paintBar(g2, series, item, bar, barBase);
    drawLabel(g2, dataset, plot, series, item, bar, yBounds.end);
    updateCrosshair(crosshairState, dataset, series, item, dataArea, plot,
            domainAxis, rangeAxis, domainAxisEdge, xBounds);
    addItemEntity(state, bar, dataset, series, item);
}

private Bounds getYBounds(IntervalXYDataset dataset, int series, int item) {
    if (this.useYInterval) {
        return new Bounds(
                dataset.getStartYValue(series, item),
                dataset.getEndYValue(series, item));
    }
    return new Bounds(this.base, dataset.getYValue(series, item));
}

private Bounds getXBounds(IntervalXYDataset dataset, int series, int item) {
    return new Bounds(
            dataset.getStartXValue(series, item),
            dataset.getEndXValue(series, item));
}

private boolean isValidAndVisible(Bounds bounds, ValueAxis axis) {
    return !bounds.containsNaN()
            && axis.getRange().intersects(bounds.minimum(), bounds.maximum());
}

private Bounds alignXBounds(IntervalXYDataset dataset,
                            int series,
                            int item,
                            Bounds bounds) {
    if (this.barAlignmentFactor < 0.0
            || this.barAlignmentFactor > 1.0) {
        return bounds;
    }

    double interval = bounds.end - bounds.start;
    double x = dataset.getXValue(series, item);
    double alignedStart = x - interval * this.barAlignmentFactor;
    return new Bounds(alignedStart, alignedStart + interval);
}

private Rectangle2D createBar(Rectangle2D dataArea,
                              XYPlot plot,
                              ValueAxis domainAxis,
                              ValueAxis rangeAxis,
                              RectangleEdge domainAxisEdge,
                              Bounds xBounds,
                              Bounds yBounds) {

    Bounds translatedY = translateBounds(
            rangeAxis, yBounds, dataArea, plot.getRangeAxisEdge());
    Bounds translatedX = translateBounds(
            domainAxis, xBounds, dataArea, domainAxisEdge);

    double width = Math.max(1.0,
            Math.abs(translatedX.end - translatedX.start));
    double left = translatedX.minimum();

    if (getMargin() > 0.0) {
        double cut = width * getMargin();
        width -= cut;
        left += cut / 2.0;
    }

    if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        double bottom = Math.max(translatedY.minimum(), dataArea.getMinX());
        double top = Math.min(translatedY.maximum(), dataArea.getMaxX());
        return new Rectangle2D.Double(bottom, left, top - bottom, width);
    }

    double bottom = Math.max(translatedY.minimum(), dataArea.getMinY());
    double top = Math.min(translatedY.maximum(), dataArea.getMaxY());
    return new Rectangle2D.Double(left, bottom, width, top - bottom);
}

private Bounds translateBounds(ValueAxis axis,
                               Bounds bounds,
                               Rectangle2D dataArea,
                               RectangleEdge edge) {
    return new Bounds(
            axis.valueToJava2D(bounds.start, dataArea, edge),
            axis.valueToJava2D(bounds.end, dataArea, edge));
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

    return positive != inverted
            ? RectangleEdge.BOTTOM
            : RectangleEdge.TOP;
}

private void paintBar(Graphics2D g2,
                      int series,
                      int item,
                      Rectangle2D bar,
                      RectangleEdge barBase) {
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(
                g2, this, series, item, bar, barBase, !this.useYInterval);
    }
    this.barPainter.paintBar(g2, this, series, item, bar, barBase);
}

private void drawLabel(Graphics2D g2,
                       XYDataset dataset,
                       XYPlot plot,
                       int series,
                       int item,
                       Rectangle2D bar,
                       double value) {
    if (!isItemLabelVisible(series, item)) {
        return;
    }

    XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
    drawItemLabel(g2, dataset, series, item, plot, generator, bar, value < 0.0);
}

private void updateCrosshair(CrosshairState crosshairState,
                             XYDataset dataset,
                             int series,
                             int item,
                             Rectangle2D dataArea,
                             XYPlot plot,
                             ValueAxis domainAxis,
                             ValueAxis rangeAxis,
                             RectangleEdge domainAxisEdge,
                             Bounds xBounds) {
    double x = (xBounds.start + xBounds.end) / 2.0;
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

private void addItemEntity(XYItemRendererState state,
                           Rectangle2D bar,
                           XYDataset dataset,
                           int series,
                           int item) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, bar, dataset, series, item, 0.0, 0.0);
    }
}

private static final class Bounds {

    private final double start;
    private final double end;

    private Bounds(double start, double end) {
        this.start = start;
        this.end = end;
    }

    private double minimum() {
        return Math.min(this.start, this.end);
    }

    private double maximum() {
        return Math.max(this.start, this.end);
    }

    private boolean containsNaN() {
        return Double.isNaN(this.start) || Double.isNaN(this.end);
    }
}