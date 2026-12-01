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
    Rectangle2D bar = createIntervalBar(
            dataArea,
            plot,
            domainAxis,
            rangeAxis,
            intervalDataset,
            series,
            item,
            dataset.getSeriesCount(),
            y0,
            y1,
            orientation);

    RectangleEdge barBase = determineBarBase(
            orientation, y1 > 0.0, rangeAxis.isInverted());

    if (pass == 0) {
        paintBarShadow(g2, series, item, bar, barBase);
    } else if (pass == 1) {
        paintBarAndDetails(
                g2, info, plot, dataset, series, item, bar, barBase, y1);
    }
}

private Rectangle2D createIntervalBar(Rectangle2D dataArea,
                                      XYPlot plot,
                                      ValueAxis domainAxis,
                                      ValueAxis rangeAxis,
                                      IntervalXYDataset dataset,
                                      int series,
                                      int item,
                                      int seriesCount,
                                      double y0,
                                      double y1,
                                      PlotOrientation orientation) {

    double yy0 = rangeAxis.valueToJava2D(
            y0, dataArea, plot.getRangeAxisEdge());
    double yy1 = rangeAxis.valueToJava2D(
            y1, dataArea, plot.getRangeAxisEdge());

    RectangleEdge domainAxisEdge = plot.getDomainAxisEdge();
    double xx0 = domainAxis.valueToJava2D(
            dataset.getStartXValue(series, item), dataArea, domainAxisEdge);
    double xx1 = domainAxis.valueToJava2D(
            dataset.getEndXValue(series, item), dataArea, domainAxisEdge);

    double intervalWidth = xx1 - xx0;
    double base = centerBarAtStartValue
            ? xx0 - intervalWidth / 2.0
            : xx0;

    double margin = getMargin();
    if (margin > 0.0) {
        double cut = intervalWidth * margin;
        intervalWidth -= cut;
        base += cut / 2.0;
    }

    double seriesBarWidth = intervalWidth / seriesCount;
    double barStart = base + seriesBarWidth * series;
    double barEnd = barStart + seriesBarWidth;

    if (orientation == PlotOrientation.HORIZONTAL) {
        return createRectangle(yy0, yy1, barStart, barEnd);
    }
    return createRectangle(barStart, barEnd, yy0, yy1);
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

private void paintBarShadow(Graphics2D g2,
                            int series,
                            int item,
                            Rectangle2D bar,
                            RectangleEdge barBase) {
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(
                g2, this, series, item, bar, barBase, !getUseYInterval());
    }
}

private void paintBarAndDetails(Graphics2D g2,
                                PlotRenderingInfo info,
                                XYPlot plot,
                                XYDataset dataset,
                                int series,
                                int item,
                                Rectangle2D bar,
                                RectangleEdge barBase,
                                double y1) {
    getBarPainter().paintBar(g2, this, series, item, bar, barBase);
    drawLabelIfVisible(g2, plot, dataset, series, item, bar, y1);
    addEntityIfRequired(info, dataset, series, item, bar);
}

private void drawLabelIfVisible(Graphics2D g2,
                                XYPlot plot,
                                XYDataset dataset,
                                int series,
                                int item,
                                Rectangle2D bar,
                                double y1) {
    if (!isItemLabelVisible(series, item)) {
        return;
    }

    XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
    drawItemLabel(
            g2, dataset, series, item, plot, generator, bar, y1 < 0.0);
}

private void addEntityIfRequired(PlotRenderingInfo info,
                                 XYDataset dataset,
                                 int series,
                                 int item,
                                 Rectangle2D bar) {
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