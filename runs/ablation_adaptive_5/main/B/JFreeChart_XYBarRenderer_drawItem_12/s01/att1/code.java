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
    BarInfo barInfo = createBarInfo(intervalDataset, series, item, dataArea,
            plot, domainAxis, rangeAxis);
    if (barInfo == null) {
        return;
    }

    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, series, item,
                barInfo.bar, barInfo.baseEdge, !this.useYInterval);
    }
    this.barPainter.paintBar(g2, this, series, item, barInfo.bar,
            barInfo.baseEdge);

    drawLabelIfVisible(g2, dataset, series, item, plot, barInfo);
    updateCrosshair(crosshairState, dataset, series, item, dataArea, plot,
            domainAxis, rangeAxis, barInfo);
    addEntityIfRequired(state, barInfo.bar, dataset, series, item);
}

private BarInfo createBarInfo(IntervalXYDataset dataset,
                              int series,
                              int item,
                              Rectangle2D dataArea,
                              XYPlot plot,
                              ValueAxis domainAxis,
                              ValueAxis rangeAxis) {

    double value0 = this.useYInterval
            ? dataset.getStartYValue(series, item) : this.base;
    double value1 = this.useYInterval
            ? dataset.getEndYValue(series, item)
            : dataset.getYValue(series, item);

    if (!isValidInterval(value0, value1, rangeAxis)) {
        return null;
    }

    double startX = dataset.getStartXValue(series, item);
    double endX = dataset.getEndXValue(series, item);
    if (!isValidInterval(startX, endX, domainAxis)) {
        return null;
    }

    if (isBarAlignmentEnabled()) {
        double interval = endX - startX;
        startX = dataset.getXValue(series, item)
                - interval * this.barAlignmentFactor;
        endX = startX + interval;
    }

    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    Rectangle2D bar = createBar(dataArea, plot, domainAxis, rangeAxis,
            startX, endX, value0, value1, orientation, domainEdge);
    RectangleEdge baseEdge = calculateBarBase(
            orientation, value1 > 0.0, rangeAxis.isInverted());

    return new BarInfo(bar, baseEdge, domainEdge, startX, endX, value1);
}

private boolean isValidInterval(double value0,
                                double value1,
                                ValueAxis axis) {
    if (Double.isNaN(value0) || Double.isNaN(value1)) {
        return false;
    }
    return axis.getRange().intersects(
            Math.min(value0, value1), Math.max(value0, value1));
}

private boolean isBarAlignmentEnabled() {
    return this.barAlignmentFactor >= 0.0
            && this.barAlignmentFactor <= 1.0;
}

private Rectangle2D createBar(Rectangle2D dataArea,
                              XYPlot plot,
                              ValueAxis domainAxis,
                              ValueAxis rangeAxis,
                              double startX,
                              double endX,
                              double value0,
                              double value1,
                              PlotOrientation orientation,
                              RectangleEdge domainEdge) {

    double translatedValue0 = rangeAxis.valueToJava2D(
            value0, dataArea, plot.getRangeAxisEdge());
    double translatedValue1 = rangeAxis.valueToJava2D(
            value1, dataArea, plot.getRangeAxisEdge());
    double valueStart = Math.min(translatedValue0, translatedValue1);
    double valueEnd = Math.max(translatedValue0, translatedValue1);

    double translatedStartX = domainAxis.valueToJava2D(
            startX, dataArea, domainEdge);
    double translatedEndX = domainAxis.valueToJava2D(
            endX, dataArea, domainEdge);
    double width = Math.max(
            1.0, Math.abs(translatedEndX - translatedStartX));
    double left = Math.min(translatedStartX, translatedEndX);

    double margin = getMargin();
    if (margin > 0.0) {
        double cut = width * margin;
        width -= cut;
        left += cut / 2.0;
    }

    if (orientation == PlotOrientation.HORIZONTAL) {
        valueStart = Math.max(valueStart, dataArea.getMinX());
        valueEnd = Math.min(valueEnd, dataArea.getMaxX());
        return new Rectangle2D.Double(
                valueStart, left, valueEnd - valueStart, width);
    }

    if (orientation == PlotOrientation.VERTICAL) {
        valueStart = Math.max(valueStart, dataArea.getMinY());
        valueEnd = Math.min(valueEnd, dataArea.getMaxY());
        return new Rectangle2D.Double(
                left, valueStart, width, valueEnd - valueStart);
    }

    return null;
}

private RectangleEdge calculateBarBase(PlotOrientation orientation,
                                       boolean positive,
                                       boolean inverted) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted) || (!positive && !inverted)
                ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    }

    return (positive && !inverted) || (!positive && inverted)
            ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
}

private void drawLabelIfVisible(Graphics2D g2,
                                XYDataset dataset,
                                int series,
                                int item,
                                XYPlot plot,
                                BarInfo barInfo) {
    if (!isItemLabelVisible(series, item)) {
        return;
    }

    XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
    drawItemLabel(g2, dataset, series, item, plot, generator, barInfo.bar,
            barInfo.value1 < 0.0);
}

private void updateCrosshair(CrosshairState crosshairState,
                             XYDataset dataset,
                             int series,
                             int item,
                             Rectangle2D dataArea,
                             XYPlot plot,
                             ValueAxis domainAxis,
                             ValueAxis rangeAxis,
                             BarInfo barInfo) {

    double x = (barInfo.startX + barInfo.endX) / 2.0;
    double y = dataset.getYValue(series, item);
    double translatedX = domainAxis.valueToJava2D(
            x, dataArea, barInfo.domainEdge);
    double translatedY = rangeAxis.valueToJava2D(
            y, dataArea, plot.getRangeAxisEdge());

    updateCrosshairValues(crosshairState, x, y,
            plot.getDomainAxisIndex(domainAxis),
            plot.getRangeAxisIndex(rangeAxis),
            translatedX, translatedY, plot.getOrientation());
}

private void addEntityIfRequired(XYItemRendererState state,
                                 Rectangle2D bar,
                                 XYDataset dataset,
                                 int series,
                                 int item) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, bar, dataset, series, item, 0.0, 0.0);
    }
}

private static class BarInfo {

    private final Rectangle2D bar;
    private final RectangleEdge baseEdge;
    private final RectangleEdge domainEdge;
    private final double startX;
    private final double endX;
    private final double value1;

    private BarInfo(Rectangle2D bar,
                    RectangleEdge baseEdge,
                    RectangleEdge domainEdge,
                    double startX,
                    double endX,
                    double value1) {
        this.bar = bar;
        this.baseEdge = baseEdge;
        this.domainEdge = domainEdge;
        this.startX = startX;
        this.endX = endX;
        this.value1 = value1;
    }
}