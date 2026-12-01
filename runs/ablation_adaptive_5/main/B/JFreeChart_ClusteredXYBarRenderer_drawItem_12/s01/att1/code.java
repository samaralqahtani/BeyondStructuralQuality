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
    Rectangle2D bar = createBar(
            intervalDataset, series, item, dataset.getSeriesCount(),
            dataArea, plot, domainAxis, rangeAxis, orientation,
            yValues[0], yValues[1]);

    RectangleEdge barBase = determineBarBase(
            orientation, yValues[1], rangeAxis.isInverted());

    if (pass == 0) {
        drawShadow(g2, series, item, bar, barBase);
    }
    else if (pass == 1) {
        drawBarAndItemDetails(g2, info, plot, dataset, series, item,
                bar, barBase, yValues[1]);
    }
}

private double[] getYValues(IntervalXYDataset dataset,
                            int series,
                            int item) {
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
    double base = adjustIntervalBase(xx0, intervalWidth);
    intervalWidth = adjustIntervalWidth(intervalWidth);

    double seriesWidth = intervalWidth / seriesCount;
    double seriesStart = base + seriesWidth * series;
    double seriesEnd = seriesStart + seriesWidth;

    return createOrientedBar(
            orientation, yy0, yy1, seriesStart, seriesEnd);
}

private double adjustIntervalBase(double intervalStart,
                                  double intervalWidth) {
    double base = intervalStart;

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

private Rectangle2D createOrientedBar(PlotOrientation orientation,
                                      double yy0,
                                      double yy1,
                                      double seriesStart,
                                      double seriesEnd) {
    double valueStart = Math.min(yy0, yy1);
    double valueLength = Math.abs(yy1 - yy0);
    double categoryStart = Math.min(seriesStart, seriesEnd);
    double categoryLength = Math.abs(seriesEnd - seriesStart);

    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                valueStart, categoryStart, valueLength, categoryLength);
    }

    return new Rectangle2D.Double(
            categoryStart, valueStart, categoryLength, valueLength);
}

private RectangleEdge determineBarBase(PlotOrientation orientation,
                                       double value,
                                       boolean inverted) {
    boolean positive = value > 0.0;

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

private void drawShadow(Graphics2D g2,
                        int series,
                        int item,
                        Rectangle2D bar,
                        RectangleEdge barBase) {
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(
                g2, this, series, item, bar, barBase, !getUseYInterval());
    }
}

private void drawBarAndItemDetails(Graphics2D g2,
                                   PlotRenderingInfo info,
                                   XYPlot plot,
                                   XYDataset dataset,
                                   int series,
                                   int item,
                                   Rectangle2D bar,
                                   RectangleEdge barBase,
                                   double value) {
    getBarPainter().paintBar(g2, this, series, item, bar, barBase);
    drawLabel(g2, plot, dataset, series, item, bar, value);
    addItemEntity(info, dataset, series, item, bar);
}

private void drawLabel(Graphics2D g2,
                       XYPlot plot,
                       XYDataset dataset,
                       int series,
                       int item,
                       Rectangle2D bar,
                       double value) {
    if (!isItemLabelVisible(series, item)) {
        return;
    }

    XYItemLabelGenerator generator =
            getItemLabelGenerator(series, item);
    drawItemLabel(g2, dataset, series, item, plot, generator, bar,
            value < 0.0);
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