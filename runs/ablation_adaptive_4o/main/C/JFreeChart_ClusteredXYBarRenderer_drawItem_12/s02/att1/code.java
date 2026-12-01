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

    double[] yValues = calculateYValues(intervalDataset, series, item);
    if (yValues == null) {
        return;
    }

    double yy0 = rangeAxis.valueToJava2D(yValues[0], dataArea, plot.getRangeAxisEdge());
    double yy1 = rangeAxis.valueToJava2D(yValues[1], dataArea, plot.getRangeAxisEdge());

    RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
    double[] xValues = calculateXValues(intervalDataset, series, item, domainAxis, dataArea, xAxisLocation);

    double intervalW = xValues[1] - xValues[0];
    double baseX = adjustBaseX(xValues[0], intervalW);

    double intervalH = Math.abs(yy0 - yy1);

    PlotOrientation orientation = plot.getOrientation();
    int numSeries = dataset.getSeriesCount();
    double seriesBarWidth = intervalW / numSeries;

    Rectangle2D bar = createBarRectangle(orientation, baseX, seriesBarWidth, series, yy0, yy1, intervalH);

    RectangleEdge barBase = determineBarBase(orientation, yValues[1], rangeAxis.isInverted());

    if (pass == 0 && getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, series, item, bar, barBase, !getUseYInterval());
    }

    if (pass == 1) {
        getBarPainter().paintBar(g2, this, series, item, bar, barBase);
        drawItemLabelIfVisible(g2, dataset, series, item, plot, bar, yValues[1] < 0.0);
        addEntityIfRequired(info, bar, dataset, series, item);
    }
}

private double[] calculateYValues(IntervalXYDataset dataset, int series, int item) {
    double y0, y1;
    if (getUseYInterval()) {
        y0 = dataset.getStartYValue(series, item);
        y1 = dataset.getEndYValue(series, item);
    } else {
        y0 = getBase();
        y1 = dataset.getYValue(series, item);
    }
    if (Double.isNaN(y0) || Double.isNaN(y1)) {
        return null;
    }
    return new double[]{y0, y1};
}

private double[] calculateXValues(IntervalXYDataset dataset, int series, int item, ValueAxis domainAxis, Rectangle2D dataArea, RectangleEdge xAxisLocation) {
    double x0 = dataset.getStartXValue(series, item);
    double xx0 = domainAxis.valueToJava2D(x0, dataArea, xAxisLocation);

    double x1 = dataset.getEndXValue(series, item);
    double xx1 = domainAxis.valueToJava2D(x1, dataArea, xAxisLocation);

    return new double[]{xx0, xx1};
}

private double adjustBaseX(double baseX, double intervalW) {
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

private Rectangle2D createBarRectangle(PlotOrientation orientation, double baseX, double seriesBarWidth, int series, double yy0, double yy1, double intervalH) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        double barY0 = baseX + (seriesBarWidth * series);
        double barY1 = barY0 + seriesBarWidth;
        double rx = Math.min(yy0, yy1);
        double rw = intervalH;
        double ry = Math.min(barY0, barY1);
        double rh = Math.abs(barY1 - barY0);
        return new Rectangle2D.Double(rx, ry, rw, rh);
    } else {
        double barX0 = baseX + (seriesBarWidth * series);
        double barX1 = barX0 + seriesBarWidth;
        double rx = Math.min(barX0, barX1);
        double rw = Math.abs(barX1 - barX0);
        double ry = Math.min(yy0, yy1);
        double rh = intervalH;
        return new Rectangle2D.Double(rx, ry, rw, rh);
    }
}

private RectangleEdge determineBarBase(PlotOrientation orientation, double y1, boolean inverted) {
    boolean positive = (y1 > 0.0);
    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted || !positive && !inverted) ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (positive && !inverted || !positive && inverted) ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private void drawItemLabelIfVisible(Graphics2D g2, XYDataset dataset, int series, int item, XYPlot plot, Rectangle2D bar, boolean negative) {
    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar, negative);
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