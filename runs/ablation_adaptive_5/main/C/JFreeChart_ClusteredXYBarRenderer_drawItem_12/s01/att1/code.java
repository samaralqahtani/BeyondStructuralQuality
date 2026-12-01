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
    Rectangle2D bar = createBar(intervalDataset, series, item, dataArea,
            plot, domainAxis, rangeAxis, orientation, yValues[0], yValues[1]);

    RectangleEdge barBase = getBarBase(
            orientation, yValues[1] > 0.0, rangeAxis.isInverted());

    if (pass == 0) {
        drawShadow(g2, series, item, bar, barBase);
    }
    else if (pass == 1) {
        drawBarAndItem(g2, info, plot, dataset, series, item, bar, barBase,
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
                              Rectangle2D dataArea,
                              XYPlot plot,
                              ValueAxis domainAxis,
                              ValueAxis rangeAxis,
                              PlotOrientation orientation,
                              double y0,
                              double y1) {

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
    double base = adjustBase(xx0, intervalWidth);
    intervalWidth = adjustIntervalWidth(intervalWidth);

    double seriesWidth = intervalWidth / dataset.getSeriesCount();
    double seriesStart = base + seriesWidth * series;
    double seriesEnd = seriesStart + seriesWidth;

    return createBarRectangle(
            orientation, yy0, yy1, seriesStart, seriesEnd);
}

private double adjustBase(double start, double intervalWidth) {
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

private double adjustIntervalWidth(double intervalWidth) {
    double margin = getMargin();

    if (margin > 0.0) {
        return intervalWidth - intervalWidth * margin;
    }

    return intervalWidth;
}

private Rectangle2D createBarRectangle(PlotOrientation orientation,
                                       double yy0,
                                       double yy1,
                                       double seriesStart,
                                       double seriesEnd) {

    double valueStart = Math.min(yy0, yy1);
    double valueSize = Math.abs(yy1 - yy0);
    double categoryStart = Math.min(seriesStart, seriesEnd);
    double categorySize = Math.abs(seriesEnd - seriesStart);

    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                valueStart, categoryStart, valueSize, categorySize);
    }

    return new Rectangle2D.Double(
            categoryStart, valueStart, categorySize, valueSize);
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

private void drawShadow(Graphics2D g2,
                        int series,
                        int item,
                        Rectangle2D bar,
                        RectangleEdge barBase) {

    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, series, item, bar, barBase,
                !getUseYInterval());
    }
}

private void drawBarAndItem(Graphics2D g2,
                            PlotRenderingInfo info,
                            XYPlot plot,
                            XYDataset dataset,
                            int series,
                            int item,
                            Rectangle2D bar,
                            RectangleEdge barBase,
                            double yValue) {

    getBarPainter().paintBar(g2, this, series, item, bar, barBase);
    drawLabel(g2, plot, dataset, series, item, bar, yValue);
    addItemEntity(info, dataset, series, item, bar);
}

private void drawLabel(Graphics2D g2,
                       XYPlot plot,
                       XYDataset dataset,
                       int series,
                       int item,
                       Rectangle2D bar,
                       double yValue) {

    if (!isItemLabelVisible(series, item)) {
        return;
    }

    XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
    drawItemLabel(g2, dataset, series, item, plot, generator, bar,
            yValue < 0.0);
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