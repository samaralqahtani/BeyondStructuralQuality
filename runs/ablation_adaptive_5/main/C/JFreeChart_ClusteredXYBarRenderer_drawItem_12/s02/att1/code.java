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

    IntervalXYDataset intervalDataset = (IntervalXYDataset) dataset;
    boolean useYInterval = getUseYInterval();

    double y0 = useYInterval
            ? intervalDataset.getStartYValue(series, item) : getBase();
    double y1 = useYInterval
            ? intervalDataset.getEndYValue(series, item)
            : intervalDataset.getYValue(series, item);

    if (Double.isNaN(y0) || Double.isNaN(y1)) {
        return;
    }

    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    double yy0 = rangeAxis.valueToJava2D(y0, dataArea, rangeAxisEdge);
    double yy1 = rangeAxis.valueToJava2D(y1, dataArea, rangeAxisEdge);

    PlotOrientation orientation = plot.getOrientation();
    Rectangle2D bar = createBar(intervalDataset, dataset.getSeriesCount(),
            series, item, domainAxis, dataArea, plot.getDomainAxisEdge(),
            orientation, yy0, yy1);

    RectangleEdge barBase = determineBarBase(
            orientation, y1 > 0.0, rangeAxis.isInverted());

    if (pass == 0) {
        paintShadow(g2, series, item, bar, barBase, useYInterval);
    }
    else if (pass == 1) {
        paintBarAndItem(g2, info, plot, dataset, series, item, y1,
                bar, barBase);
    }
}

private Rectangle2D createBar(IntervalXYDataset dataset,
                              int seriesCount,
                              int series,
                              int item,
                              ValueAxis domainAxis,
                              Rectangle2D dataArea,
                              RectangleEdge domainAxisEdge,
                              PlotOrientation orientation,
                              double yy0,
                              double yy1) {

    double startX = dataset.getStartXValue(series, item);
    double endX = dataset.getEndXValue(series, item);
    double xx0 = domainAxis.valueToJava2D(
            startX, dataArea, domainAxisEdge);
    double xx1 = domainAxis.valueToJava2D(
            endX, dataArea, domainAxisEdge);

    double intervalWidth = xx1 - xx0;
    double baseX = xx0;

    if (this.centerBarAtStartValue) {
        baseX -= intervalWidth / 2.0;
    }

    double margin = getMargin();
    if (margin > 0.0) {
        double cut = intervalWidth * margin;
        intervalWidth -= cut;
        baseX += cut / 2.0;
    }

    double seriesBarWidth = intervalWidth / seriesCount;
    double seriesStart = baseX + seriesBarWidth * series;
    double seriesEnd = seriesStart + seriesBarWidth;
    double valueStart = Math.min(yy0, yy1);
    double valueLength = Math.abs(yy0 - yy1);
    double seriesPosition = Math.min(seriesStart, seriesEnd);
    double seriesLength = Math.abs(seriesEnd - seriesStart);

    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(valueStart, seriesPosition,
                valueLength, seriesLength);
    }
    if (orientation == PlotOrientation.VERTICAL) {
        return new Rectangle2D.Double(seriesPosition, valueStart,
                seriesLength, valueLength);
    }
    return null;
}

private RectangleEdge determineBarBase(PlotOrientation orientation,
                                       boolean positive,
                                       boolean inverted) {

    if (orientation == PlotOrientation.HORIZONTAL) {
        return positive == inverted
                ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    }

    return positive != inverted
            ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
}

private void paintShadow(Graphics2D g2,
                         int series,
                         int item,
                         Rectangle2D bar,
                         RectangleEdge barBase,
                         boolean useYInterval) {

    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, series, item, bar,
                barBase, !useYInterval);
    }
}

private void paintBarAndItem(Graphics2D g2,
                             PlotRenderingInfo info,
                             XYPlot plot,
                             XYDataset dataset,
                             int series,
                             int item,
                             double y,
                             Rectangle2D bar,
                             RectangleEdge barBase) {

    getBarPainter().paintBar(g2, this, series, item, bar, barBase);
    drawItemLabelIfVisible(g2, plot, dataset, series, item, y, bar);
    addItemEntity(info, dataset, series, item, bar);
}

private void drawItemLabelIfVisible(Graphics2D g2,
                                    XYPlot plot,
                                    XYDataset dataset,
                                    int series,
                                    int item,
                                    double y,
                                    Rectangle2D bar) {

    if (!isItemLabelVisible(series, item)) {
        return;
    }

    XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
    drawItemLabel(g2, dataset, series, item, plot, generator, bar, y < 0.0);
}

private void addItemEntity(PlotRenderingInfo info,
                           XYDataset dataset,
                           int series,
                           int item,
                           Rectangle2D bar) {

    if (info == null) {
        return;
    }

    EntityCollection entities = info.getOwner().getEntityCollection();
    if (entities != null) {
        addEntity(entities, bar, dataset, series, item,
                bar.getCenterX(), bar.getCenterY());
    }
}