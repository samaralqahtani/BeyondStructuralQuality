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
    double y0 = getUseYInterval()
            ? intervalDataset.getStartYValue(series, item)
            : getBase();
    double y1 = getUseYInterval()
            ? intervalDataset.getEndYValue(series, item)
            : intervalDataset.getYValue(series, item);

    if (Double.isNaN(y0) || Double.isNaN(y1)) {
        return;
    }

    PlotOrientation orientation = plot.getOrientation();
    Rectangle2D bar = createBar(
            dataArea,
            plot,
            domainAxis,
            rangeAxis,
            intervalDataset,
            series,
            item,
            y0,
            y1,
            orientation);

    RectangleEdge barBase = determineBarBase(
            orientation,
            y1 > 0.0,
            rangeAxis.isInverted());

    if (pass == 0 && getShadowsVisible()) {
        getBarPainter().paintBarShadow(
                g2,
                this,
                series,
                item,
                bar,
                barBase,
                !getUseYInterval());
    } else if (pass == 1) {
        drawBarAndMetadata(
                g2,
                info,
                plot,
                dataset,
                series,
                item,
                y1,
                bar,
                barBase);
    }
}

private Rectangle2D createBar(Rectangle2D dataArea,
                              XYPlot plot,
                              ValueAxis domainAxis,
                              ValueAxis rangeAxis,
                              IntervalXYDataset dataset,
                              int series,
                              int item,
                              double y0,
                              double y1,
                              PlotOrientation orientation) {

    double java2DY0 = rangeAxis.valueToJava2D(
            y0, dataArea, plot.getRangeAxisEdge());
    double java2DY1 = rangeAxis.valueToJava2D(
            y1, dataArea, plot.getRangeAxisEdge());

    RectangleEdge domainAxisEdge = plot.getDomainAxisEdge();
    double java2DX0 = domainAxis.valueToJava2D(
            dataset.getStartXValue(series, item),
            dataArea,
            domainAxisEdge);
    double java2DX1 = domainAxis.valueToJava2D(
            dataset.getEndXValue(series, item),
            dataArea,
            domainAxisEdge);

    double intervalWidth = java2DX1 - java2DX0;
    double base = centerBarAtStartValue
            ? java2DX0 - intervalWidth / 2.0
            : java2DX0;

    double margin = getMargin();
    if (margin > 0.0) {
        double cut = intervalWidth * margin;
        intervalWidth -= cut;
        base += cut / 2.0;
    }

    double seriesWidth = intervalWidth / dataset.getSeriesCount();
    double seriesStart = base + seriesWidth * series;
    double seriesEnd = seriesStart + seriesWidth;

    if (orientation == PlotOrientation.HORIZONTAL) {
        return createRectangle(java2DY0, java2DY1, seriesStart, seriesEnd);
    }
    if (orientation == PlotOrientation.VERTICAL) {
        return createRectangle(seriesStart, seriesEnd, java2DY0, java2DY1);
    }

    throw new IllegalArgumentException(
            "Unsupported plot orientation: " + orientation);
}

private Rectangle2D createRectangle(double x0,
                                    double x1,
                                    double y0,
                                    double y1) {
    return new Rectangle2D.Double(
            Math.min(x0, x1),
            Math.min(y0, y1),
            Math.abs(x1 - x0),
            Math.abs(y1 - y0));
}

private RectangleEdge determineBarBase(PlotOrientation orientation,
                                       boolean positive,
                                       boolean inverted) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return positive == inverted
                ? RectangleEdge.RIGHT
                : RectangleEdge.LEFT;
    }

    return positive != inverted
            ? RectangleEdge.BOTTOM
            : RectangleEdge.TOP;
}

private void drawBarAndMetadata(Graphics2D g2,
                                PlotRenderingInfo info,
                                XYPlot plot,
                                XYDataset dataset,
                                int series,
                                int item,
                                double yValue,
                                Rectangle2D bar,
                                RectangleEdge barBase) {

    getBarPainter().paintBar(g2, this, series, item, bar, barBase);

    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator =
                getItemLabelGenerator(series, item);
        drawItemLabel(
                g2,
                dataset,
                series,
                item,
                plot,
                generator,
                bar,
                yValue < 0.0);
    }

    addItemEntity(info, bar, dataset, series, item);
}

private void addItemEntity(PlotRenderingInfo info,
                           Rectangle2D bar,
                           XYDataset dataset,
                           int series,
                           int item) {
    if (info == null) {
        return;
    }

    EntityCollection entities = info.getOwner().getEntityCollection();
    if (entities != null) {
        addEntity(
                entities,
                bar,
                dataset,
                series,
                item,
                bar.getCenterX(),
                bar.getCenterY());
    }
}