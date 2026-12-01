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

    double value0 = this.base;
    double value1;
    if (this.useYInterval) {
        value0 = intervalDataset.getStartYValue(series, item);
        value1 = intervalDataset.getEndYValue(series, item);
    }
    else {
        value1 = intervalDataset.getYValue(series, item);
    }

    if (!isIntervalVisible(rangeAxis, value0, value1)) {
        return;
    }

    double startX = intervalDataset.getStartXValue(series, item);
    if (Double.isNaN(startX)) {
        return;
    }

    double endX = intervalDataset.getEndXValue(series, item);
    if (Double.isNaN(endX)
            || !domainAxis.getRange().intersects(
                    Math.min(startX, endX), Math.max(startX, endX))) {
        return;
    }

    if (isBarAlignmentEnabled()) {
        double interval = endX - startX;
        startX = intervalDataset.getXValue(series, item)
                - interval * this.barAlignmentFactor;
        endX = startX + interval;
    }

    Rectangle2D bar = createBar(dataArea, plot, domainAxis, rangeAxis,
            startX, endX, value0, value1);
    RectangleEdge barBase = calculateBarBase(
            plot.getOrientation(), rangeAxis, value1);

    paintBar(g2, series, item, bar, barBase);

    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar,
                value1 < 0.0);
    }

    updateItemCrosshair(crosshairState, dataArea, plot, domainAxis,
            rangeAxis, dataset, series, item, startX, endX);

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addEntity(entities, bar, dataset, series, item, 0.0, 0.0);
    }
}

private boolean isIntervalVisible(ValueAxis axis,
                                  double value0,
                                  double value1) {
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
                              double value1) {

    double translatedValue0 = rangeAxis.valueToJava2D(
            value0, dataArea, plot.getRangeAxisEdge());
    double translatedValue1 = rangeAxis.valueToJava2D(
            value1, dataArea, plot.getRangeAxisEdge());

    double bottom = Math.min(translatedValue0, translatedValue1);
    double top = Math.max(translatedValue0, translatedValue1);

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    double translatedStartX = domainAxis.valueToJava2D(
            startX, dataArea, domainEdge);
    double translatedEndX = domainAxis.valueToJava2D(
            endX, dataArea, domainEdge);

    double width = Math.max(
            1.0, Math.abs(translatedEndX - translatedStartX));
    double left = Math.min(translatedStartX, translatedEndX);

    double currentMargin = getMargin();
    if (currentMargin > 0.0) {
        double cut = width * currentMargin;
        width -= cut;
        left += cut / 2.0;
    }

    PlotOrientation orientation = plot.getOrientation();
    if (orientation == PlotOrientation.HORIZONTAL) {
        bottom = Math.max(bottom, dataArea.getMinX());
        top = Math.min(top, dataArea.getMaxX());
        return new Rectangle2D.Double(
                bottom, left, top - bottom, width);
    }
    if (orientation == PlotOrientation.VERTICAL) {
        bottom = Math.max(bottom, dataArea.getMinY());
        top = Math.min(top, dataArea.getMaxY());
        return new Rectangle2D.Double(
                left, bottom, width, top - bottom);
    }
    return null;
}

private RectangleEdge calculateBarBase(PlotOrientation orientation,
                                       ValueAxis rangeAxis,
                                       double value) {
    boolean positive = value > 0.0;
    boolean inverted = rangeAxis.isInverted();

    if (orientation == PlotOrientation.HORIZONTAL) {
        if ((positive && inverted) || (!positive && !inverted)) {
            return RectangleEdge.RIGHT;
        }
        return RectangleEdge.LEFT;
    }

    if ((positive && !inverted) || (!positive && inverted)) {
        return RectangleEdge.BOTTOM;
    }
    return RectangleEdge.TOP;
}

private void paintBar(Graphics2D g2,
                      int series,
                      int item,
                      Rectangle2D bar,
                      RectangleEdge barBase) {
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, series, item, bar,
                barBase, !this.useYInterval);
    }
    this.barPainter.paintBar(g2, this, series, item, bar, barBase);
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

    updateCrosshairValues(crosshairState, x, y,
            plot.getDomainAxisIndex(domainAxis),
            plot.getRangeAxisIndex(rangeAxis),
            translatedX, translatedY, plot.getOrientation());
}