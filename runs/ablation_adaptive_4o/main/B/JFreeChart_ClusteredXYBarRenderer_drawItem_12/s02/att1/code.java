public void drawItem(Graphics2D g2,
                     XYItemRendererState state,
                     Rectangle2D dataArea,
                     PlotRenderingInfo info,
                     XYPlot plot,
                     ValueAxis domainAxis,
                     ValueAxis rangeAxis,
                     XYDataset dataset, int series, int item,
                     CrosshairState crosshairState,
                     int pass) {

    IntervalXYDataset intervalDataset = (IntervalXYDataset) dataset;

    double y0 = getYStartValue(intervalDataset, series, item);
    double y1 = getYEndValue(intervalDataset, series, item);
    if (Double.isNaN(y0) || Double.isNaN(y1)) {
        return;
    }

    double yy0 = rangeAxis.valueToJava2D(y0, dataArea, plot.getRangeAxisEdge());
    double yy1 = rangeAxis.valueToJava2D(y1, dataArea, plot.getRangeAxisEdge());

    RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
    double x0 = intervalDataset.getStartXValue(series, item);
    double xx0 = domainAxis.valueToJava2D(x0, dataArea, xAxisLocation);

    double x1 = intervalDataset.getEndXValue(series, item);
    double xx1 = domainAxis.valueToJava2D(x1, dataArea, xAxisLocation);

    double intervalW = xx1 - xx0;
    double baseX = calculateBaseX(xx0, intervalW);

    double intervalH = Math.abs(yy0 - yy1);

    PlotOrientation orientation = plot.getOrientation();
    int numSeries = dataset.getSeriesCount();
    double seriesBarWidth = intervalW / numSeries;

    Rectangle2D bar = createBar(orientation, baseX, seriesBarWidth, series, yy0, yy1, intervalH);

    RectangleEdge barBase = calculateBarBase(orientation, y1, rangeAxis);

    if (pass == 0 && getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, series, item, bar, barBase, !getUseYInterval());
    }

    if (pass == 1) {
        getBarPainter().paintBar(g2, this, series, item, bar, barBase);
        drawItemLabelIfVisible(g2, dataset, series, item, plot, bar, y1);
        addEntityIfRequired(info, bar, dataset, series, item);
    }
}

private double getYStartValue(IntervalXYDataset dataset, int series, int item) {
    return getUseYInterval() ? dataset.getStartYValue(series, item) : getBase();
}

private double getYEndValue(IntervalXYDataset dataset, int series, int item) {
    return getUseYInterval() ? dataset.getEndYValue(series, item) : dataset.getYValue(series, item);
}

private double calculateBaseX(double xx0, double intervalW) {
    double baseX = xx0;
    if (this.centerBarAtStartValue) {
        baseX -= intervalW / 2.0;
    }
    double margin = getMargin();
    if (margin > 0.0) {
        double cut = intervalW * margin;
        intervalW -= cut;
        baseX += cut / 2.0;
    }
    return baseX;
}

private Rectangle2D createBar(PlotOrientation orientation, double baseX, double seriesBarWidth, int series,
                              double yy0, double yy1, double intervalH) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        double barY0 = baseX + (seriesBarWidth * series);
        double barY1 = barY0 + seriesBarWidth;
        return new Rectangle2D.Double(Math.min(yy0, yy1), Math.min(barY0, barY1),
                intervalH, Math.abs(barY1 - barY0));
    } else {
        double barX0 = baseX + (seriesBarWidth * series);
        double barX1 = barX0 + seriesBarWidth;
        return new Rectangle2D.Double(Math.min(barX0, barX1), Math.min(yy0, yy1),
                Math.abs(barX1 - barX0), intervalH);
    }
}

private RectangleEdge calculateBarBase(PlotOrientation orientation, double y1, ValueAxis rangeAxis) {
    boolean positive = (y1 > 0.0);
    boolean inverted = rangeAxis.isInverted();
    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted) || (!positive && !inverted) ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (positive && !inverted) || (!positive && inverted) ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private void drawItemLabelIfVisible(Graphics2D g2, XYDataset dataset, int series, int item,
                                    XYPlot plot, Rectangle2D bar, double y1) {
    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar, y1 < 0.0);
    }
}

private void addEntityIfRequired(PlotRenderingInfo info, Rectangle2D bar, XYDataset dataset,
                                 int series, int item) {
    if (info != null) {
        EntityCollection entities = info.getOwner().getEntityCollection();
        if (entities != null) {
            addEntity(entities, bar, dataset, series, item, bar.getCenterX(), bar.getCenterY());
        }
    }
}