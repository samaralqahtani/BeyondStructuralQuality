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
    double[] yValues = getYValues(intervalDataset, series, item);
    if (Double.isNaN(yValues[0]) || Double.isNaN(yValues[1])) {
        return;
    }

    double[] yyValues = getYYValues(rangeAxis, dataArea, plot, yValues);
    double[] xxValues = getXXValues(intervalDataset, series, item, domainAxis, dataArea, plot);
    double intervalW = xxValues[1] - xxValues[0];  // this may be negative
    double baseX = getBaseX(xxValues[0], intervalW);
    double m = getMargin();
    if (m > 0.0) {
        double cut = intervalW * getMargin();
        intervalW = intervalW - cut;
        baseX = baseX + (cut / 2);
    }

    double intervalH = Math.abs(yyValues[0] - yyValues[1]);  // we don't need the sign
    PlotOrientation orientation = plot.getOrientation();
    int numSeries = dataset.getSeriesCount();
    double seriesBarWidth = intervalW / numSeries;  // may be negative

    Rectangle2D bar = getBar(orientation, baseX, seriesBarWidth, series, yyValues, intervalH);
    boolean positive = (yValues[1] > 0.0);
    boolean inverted = rangeAxis.isInverted();
    RectangleEdge barBase = getBarBase(orientation, positive, inverted);

    if (pass == 0 && getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, series, item, bar, barBase,
                !getUseYInterval());
    }
    if (pass == 1) {
        getBarPainter().paintBar(g2, this, series, item, bar, barBase);
        if (isItemLabelVisible(series, item)) {
            XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
            drawItemLabel(g2, dataset, series, item, plot, generator, bar, yValues[1] < 0.0);
        }
        addEntityIfRequired(info, dataset, series, item, bar);
    }
}

private double[] getYValues(IntervalXYDataset intervalDataset, int series, int item) {
    double y0;
    double y1;
    if (getUseYInterval()) {
        y0 = intervalDataset.getStartYValue(series, item);
        y1 = intervalDataset.getEndYValue(series, item);
    } else {
        y0 = getBase();
        y1 = intervalDataset.getYValue(series, item);
    }
    return new double[]{y0, y1};
}

private double[] getYYValues(ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot, double[] yValues) {
    double yy0 = rangeAxis.valueToJava2D(yValues[0], dataArea, plot.getRangeAxisEdge());
    double yy1 = rangeAxis.valueToJava2D(yValues[1], dataArea, plot.getRangeAxisEdge());
    return new double[]{yy0, yy1};
}

private double[] getXXValues(IntervalXYDataset intervalDataset, int series, int item, ValueAxis domainAxis, Rectangle2D dataArea, XYPlot plot) {
    RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
    double x0 = intervalDataset.getStartXValue(series, item);
    double xx0 = domainAxis.valueToJava2D(x0, dataArea, xAxisLocation);
    double x1 = intervalDataset.getEndXValue(series, item);
    double xx1 = domainAxis.valueToJava2D(x1, dataArea, xAxisLocation);
    return new double[]{xx0, xx1};
}

private double getBaseX(double xx0, double intervalW) {
    double baseX = xx0;
    if (this.centerBarAtStartValue) {
        baseX = baseX - intervalW / 2.0;
    }
    return baseX;
}

private Rectangle2D getBar(PlotOrientation orientation, double baseX, double seriesBarWidth, int series, double[] yyValues, double intervalH) {
    Rectangle2D bar = null;
    if (orientation == PlotOrientation.HORIZONTAL) {
        bar = getHorizontalBar(baseX, seriesBarWidth, series, yyValues, intervalH);
    } else if (orientation == PlotOrientation.VERTICAL) {
        bar = getVerticalBar(baseX, seriesBarWidth, series, yyValues, intervalH);
    }
    return bar;
}

private Rectangle2D getHorizontalBar(double baseX, double seriesBarWidth, int series, double[] yyValues, double intervalH) {
    double barY0 = baseX + (seriesBarWidth * series);
    double barY1 = barY0 + seriesBarWidth;
    double rx = Math.min(yyValues[0], yyValues[1]);
    double rw = intervalH;
    double ry = Math.min(barY0, barY1);
    double rh = Math.abs(barY1 - barY0);
    return new Rectangle2D.Double(rx, ry, rw, rh);
}

private Rectangle2D getVerticalBar(double baseX, double seriesBarWidth, int series, double[] yyValues, double intervalH) {
    double barX0 = baseX + (seriesBarWidth * series);
    double barX1 = barX0 + seriesBarWidth;
    double rx = Math.min(barX0, barX1);
    double rw = Math.abs(barX1 - barX0);
    double ry = Math.min(yyValues[0], yyValues[1]);
    double rh = intervalH;
    return new Rectangle2D.Double(rx, ry, rw, rh);
}

private RectangleEdge getBarBase(PlotOrientation orientation, boolean positive, boolean inverted) {
    RectangleEdge barBase;
    if (orientation == PlotOrientation.HORIZONTAL) {
        barBase = getHorizontalBarBase(positive, inverted);
    } else {
        barBase = getVerticalBarBase(positive, inverted);
    }
    return barBase;
}

private RectangleEdge getHorizontalBarBase(boolean positive, boolean inverted) {
    if (positive && inverted || !positive && !inverted) {
        return RectangleEdge.RIGHT;
    } else {
        return RectangleEdge.LEFT;
    }
}

private RectangleEdge getVerticalBarBase(boolean positive, boolean inverted) {
    if (positive && !inverted || !positive && inverted) {
        return RectangleEdge.BOTTOM;
    } else {
        return RectangleEdge.TOP;
    }
}

private void addEntityIfRequired(PlotRenderingInfo info, XYDataset dataset, int series, int item, Rectangle2D bar) {
    if (info != null) {
        EntityCollection entities = info.getOwner().getEntityCollection();
        if (entities != null) {
            addEntity(entities, bar, dataset, series, item, bar.getCenterX(), bar.getCenterY());
        }
    }
}