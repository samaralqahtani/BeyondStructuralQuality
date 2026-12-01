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
    double[] yValues = getYValues(intervalDataset, series, item);

    if (Double.isNaN(yValues[0]) || Double.isNaN(yValues[1])) {
        return;
    }

    PlotOrientation orientation = plot.getOrientation();
    Rectangle2D bar = createBar(intervalDataset, series, item,
            dataset.getSeriesCount(), dataArea, plot, domainAxis, rangeAxis,
            yValues[0], yValues[1], orientation);

    RectangleEdge barBase = getBarBase(
            orientation, yValues[1] > 0.0, rangeAxis.isInverted());

    if (pass == 0 && getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, series, item, bar, barBase,
                !getUseYInterval());
    }
    else if (pass == 1) {
        drawBarAndEntity(g2, info, plot, dataset, series, item, bar, barBase,
                yValues[1]);
    }
}

private double[] getYValues(IntervalXYDataset dataset, int series, int item) {
    double[] values = new double[2];

    if (getUseYInterval()) {
        values[0] = dataset.getStartYValue(series, item);
        values[1] = dataset.getEndYValue(series, item);
    }
    else {
        values[0] = getBase();
        values[1] = dataset.getYValue(series, item);
    }

    return values;
}

private Rectangle2D createBar(IntervalXYDataset dataset,
                              int series,
                              int item,
                              int seriesCount,
                              Rectangle2D dataArea,
                              XYPlot plot,
                              ValueAxis domainAxis,
                              ValueAxis rangeAxis,
                              double y0,
                              double y1,
                              PlotOrientation orientation) {

    double yy0 = rangeAxis.valueToJava2D(
            y0, dataArea, plot.getRangeAxisEdge());
    double yy1 = rangeAxis.valueToJava2D(
            y1, dataArea, plot.getRangeAxisEdge());

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    double xx0 = domainAxis.valueToJava2D(
            dataset.getStartXValue(series, item), dataArea, domainEdge);
    double xx1 = domainAxis.valueToJava2D(
            dataset.getEndXValue(series, item), dataArea, domainEdge);

    double intervalWidth = xx1 - xx0;
    double base = calculateBarBase(xx0, intervalWidth);
    intervalWidth = calculateBarWidth(intervalWidth);

    double seriesWidth = intervalWidth / seriesCount;
    double seriesStart = base + seriesWidth * series;
    double seriesEnd = seriesStart + seriesWidth;

    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                Math.min(yy0, yy1),
                Math.min(seriesStart, seriesEnd),
                Math.abs(yy1 - yy0),
                Math.abs(seriesEnd - seriesStart));
    }

    return new Rectangle2D.Double(
            Math.min(seriesStart, seriesEnd),
            Math.min(yy0, yy1),
            Math.abs(seriesEnd - seriesStart),
            Math.abs(yy1 - yy0));
}

private double calculateBarBase(double start, double intervalWidth) {
    double base = start;

    if (this.centerBarAtStartValue) {
        base -= intervalWidth / 2.0;
    }

    double margin = getMargin();
    if (margin > 0.0) {
        base += intervalWidth * margin / 2.0;
    }

    return base;
}

private double calculateBarWidth(double intervalWidth) {
    double margin = getMargin();

    if (margin > 0.0) {
        return intervalWidth - intervalWidth * margin;
    }

    return intervalWidth;
}

private RectangleEdge getBarBase(PlotOrientation orientation,
                                 boolean positive,
                                 boolean inverted) {

    if (orientation == PlotOrientation.HORIZONTAL) {
        return positive == inverted
                ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    }

    return positive == inverted
            ? RectangleEdge.TOP : RectangleEdge.BOTTOM;
}

private void drawBarAndEntity(Graphics2D g2,
                              PlotRenderingInfo info,
                              XYPlot plot,
                              XYDataset dataset,
                              int series,
                              int item,
                              Rectangle2D bar,
                              RectangleEdge barBase,
                              double value) {

    getBarPainter().paintBar(g2, this, series, item, bar, barBase);

    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator =
                getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar,
                value < 0.0);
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
        addEntity(entities, bar, dataset, series, item,
                bar.getCenterX(), bar.getCenterY());
    }
}