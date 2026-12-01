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

    double y0 = getY0(intervalDataset, series, item);
    double y1 = getY1(intervalDataset, series, item, y0);
    if (Double.isNaN(y0) || Double.isNaN(y1)) {
        return;
    }

    double yy0 = rangeAxis.valueToJava2D(y0, dataArea, plot.getRangeAxisEdge());
    double yy1 = rangeAxis.valueToJava2D(y1, dataArea, plot.getRangeAxisEdge());

    double baseX = calculateBaseX(intervalDataset, domainAxis, dataArea, plot, series, item);
    double intervalW = calculateIntervalWidth(intervalDataset, domainAxis, dataArea, plot, series, item);
    baseX = adjustForMargin(baseX, intervalW);

    double intervalH = Math.abs(yy0 - yy1);

    Rectangle2D bar = createBar(plot.getOrientation(), baseX, intervalW, intervalH, yy0, yy1, series, dataset.getSeriesCount());
    RectangleEdge barBase = determineBarBase(plot.getOrientation(), y1, rangeAxis.isInverted());

    if (pass == 0 && getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, series, item, bar, barBase, !getUseYInterval());
    }

    if (pass == 1) {
        getBarPainter().paintBar(g2, this, series, item, bar, barBase);
        drawItemLabelIfVisible(g2, dataset, series, item, plot, bar, y1);
        addEntityIfRequired(info, bar, dataset, series, item);
    }
}

private double getY0(IntervalXYDataset dataset, int series, int item) {
    return getUseYInterval() ? dataset.getStartYValue(series, item) : getBase();
}

private double getY1(IntervalXYDataset dataset, int series, int item, double y0) {
    return getUseYInterval() ? dataset.getEndYValue(series, item) : dataset.getYValue(series, item);
}

private double calculateBaseX(IntervalXYDataset dataset, ValueAxis domainAxis, Rectangle2D dataArea, XYPlot plot, int series, int item) {
    double x0 = dataset.getStartXValue(series, item);
    double xx0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
    if (centerBarAtStartValue) {
        double x1 = dataset.getEndXValue(series, item);
        double xx1 = domainAxis.valueToJava2D(x1, dataArea, plot.getDomainAxisEdge());
        return xx0 - (xx1 - xx0) / 2.0;
    }
    return xx0;
}

private double calculateIntervalWidth(IntervalXYDataset dataset, ValueAxis domainAxis, Rectangle2D dataArea, XYPlot plot, int series, int item) {
    double x0 = dataset.getStartXValue(series, item);
    double x1 = dataset.getEndXValue(series, item);
    double xx0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
    double xx1 = domainAxis.valueToJava2D(x1, dataArea, plot.getDomainAxisEdge());
    return xx1 - xx0;
}

private double adjustForMargin(double baseX, double intervalW) {
    double margin = getMargin();
    if (margin > 0.0) {
        double cut = intervalW * margin;
        intervalW -= cut;
        baseX += cut / 2.0;
    }
    return baseX;
}

private Rectangle2D createBar(PlotOrientation orientation, double baseX, double intervalW, double intervalH, double yy0, double yy1, int series, int numSeries) {
    double seriesBarWidth = intervalW / numSeries;
    if (orientation == PlotOrientation.HORIZONTAL) {
        double barY0 = baseX + (seriesBarWidth * series);
        return new Rectangle2D.Double(Math.min(yy0, yy1), Math.min(barY0, barY0 + seriesBarWidth), intervalH, Math.abs(seriesBarWidth));
    } else {
        double barX0 = baseX + (seriesBarWidth * series);
        return new Rectangle2D.Double(Math.min(barX0, barX0 + seriesBarWidth), Math.min(yy0, yy1), Math.abs(seriesBarWidth), intervalH);
    }
}

private RectangleEdge determineBarBase(PlotOrientation orientation, double y1, boolean inverted) {
    boolean positive = y1 > 0.0;
    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted) || (!positive && !inverted) ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (positive && !inverted) || (!positive && inverted) ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private void drawItemLabelIfVisible(Graphics2D g2, XYDataset dataset, int series, int item, XYPlot plot, Rectangle2D bar, double y1) {
    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar, y1 < 0.0);
    }
}

private void addEntityIfRequired(PlotRenderingInfo info, Rectangle2D bar, XYDataset dataset, int series, int item) {
    if (info != null) {
        EntityCollection entities = info.getOwner().getEntityCollection();
        if (entities != null) {
            addEntity(entities, bar, dataset, series, item, bar.getCenterX(), bar.getCenterY());
        }
    }
}