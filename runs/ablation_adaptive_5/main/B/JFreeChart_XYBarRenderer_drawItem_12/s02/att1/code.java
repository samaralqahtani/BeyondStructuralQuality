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
    double value0 = this.useYInterval
            ? intervalDataset.getStartYValue(series, item) : this.base;
    double value1 = this.useYInterval
            ? intervalDataset.getEndYValue(series, item)
            : intervalDataset.getYValue(series, item);

    if (!isVisibleInterval(rangeAxis, value0, value1)) {
        return;
    }

    double startX = intervalDataset.getStartXValue(series, item);
    double endX = intervalDataset.getEndXValue(series, item);
    if (!isVisibleInterval(domainAxis, startX, endX)) {
        return;
    }

    if (isBarAlignmentEnabled()) {
        double interval = endX - startX;
        startX = intervalDataset.getXValue(series, item)
                - interval * this.barAlignmentFactor;
        endX = startX + interval;
    }

    Rectangle2D bar = createBar(
            dataArea, plot, domainAxis, rangeAxis,
            startX, endX, value0, value1);
    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge barBase = calculateBarBase(
            orientation, value1 > 0.0, rangeAxis.isInverted());

    paintBar(g2, dataset, plot, series, item, bar, barBase, value1);
    updateItemCrosshair(crosshairState, dataArea, plot, domainAxis, rangeAxis,
            dataset, series, item, startX, endX);
    addItemEntity(state, bar, dataset, series, item);
}

private boolean isVisibleInterval(ValueAxis axis, double start, double end) {
    if (Double.isNaN(start) || Double.isNaN(end)) {
        return false;
    }
    return axis.getRange().intersects(
            Math.min(start, end), Math.max(start, end));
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
                              double value1) {

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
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

    RectangleEdge rangeEdge = plot.getRangeAxisEdge();
    double translatedValue0 = rangeAxis.valueToJava2D(
            value0, dataArea, rangeEdge);
    double translatedValue1 = rangeAxis.valueToJava2D(
            value1, dataArea, rangeEdge);
    double bottom = Math.min(translatedValue0, translatedValue1);
    double top = Math.max(translatedValue0, translatedValue1);

    if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        bottom = Math.max(bottom, dataArea.getMinX());
        top = Math.min(top, dataArea.getMaxX());
        return new Rectangle2D.Double(
                bottom, left, top - bottom, width);
    }

    bottom = Math.max(bottom, dataArea.getMinY());
    top = Math.min(top, dataArea.getMaxY());
    return new Rectangle2D.Double(
            left, bottom, width, top - bottom);
}

private RectangleEdge calculateBarBase(PlotOrientation orientation,
                                       boolean positive,
                                       boolean inverted) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return positive == inverted
                ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    }
    return positive != inverted
            ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
}

private void paintBar(Graphics2D g2,
                      XYDataset dataset,
                      XYPlot plot,
                      int series,
                      int item,
                      Rectangle2D bar,
                      RectangleEdge barBase,
                      double value) {

    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(
                g2, this, series, item, bar, barBase, !this.useYInterval);
    }
    this.barPainter.paintBar(g2, this, series, item, bar, barBase);

    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar,
                value < 0.0);
    }
}

private void updateItemCrosshair(CrosshairState crosshairState,
                                 Rectangle2D dataArea,
                                 XYPlot plot,
                                 ValueAxis domainAxis,
                                 ValueAxis rangeAxis,
                                 XYDataset dataset,
                                 int series,
                                 int item,
                                 double startX,
                                 double endX) {

    double x = (startX + endX) / 2.0;
    double y = dataset.getYValue(series, item);
    double translatedX = domainAxis.valueToJava2D(
            x, dataArea, plot.getDomainAxisEdge());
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