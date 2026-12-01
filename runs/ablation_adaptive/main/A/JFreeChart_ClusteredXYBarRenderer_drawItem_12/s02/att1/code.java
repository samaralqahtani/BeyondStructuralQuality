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

    RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
    double[] xValues = getXValues(intervalDataset, series, item);
    double[] xxValues = getXXValues(domainAxis, dataArea, xAxisLocation, xValues);

    double[] intervalAndBase = getIntervalAndBase(xxValues);

    double intervalH = Math.abs(yyValues[0] - yyValues[1]);

    PlotOrientation orientation = plot.getOrientation();

    int numSeries = dataset.getSeriesCount();
    double seriesBarWidth = intervalAndBase[0] / numSeries;

    Rectangle2D bar = getBar(orientation, intervalH, seriesBarWidth, series, intervalAndBase[1], yyValues);

    RectangleEdge barBase = getBarBase(orientation, yValues[1], rangeAxis);

    if (pass == 0 && getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, series, item, bar, barBase,
                !getUseYInterval());
    }

    if (pass == 1) {
        drawBarAndLabel(g2, series, item, bar, barBase, plot, dataset, info);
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
    return new double[]{
            rangeAxis.valueToJava2D(yValues[0], dataArea, plot.getRangeAxisEdge()),
            rangeAxis.valueToJava2D(yValues[1], dataArea, plot.getRangeAxisEdge())
    };
}

private double[] getXValues(IntervalXYDataset intervalDataset, int series, int item) {
    return new double[]{
            intervalDataset.getStartXValue(series, item),
            intervalDataset.getEndXValue(series, item)
    };
}

private double[] getXXValues(ValueAxis domainAxis, Rectangle2D dataArea, RectangleEdge xAxisLocation, double[] xValues) {
    return new double[]{
            domainAxis.valueToJava2D(xValues[0], dataArea, xAxisLocation),
            domainAxis.valueToJava2D(xValues[1], dataArea, xAxisLocation)
    };
}

private double[] getIntervalAndBase(double[] xxValues) {
    double intervalW = xxValues[1] - xxValues[0];
    double baseX = xxValues[0];
    if (this.centerBarAtStartValue) {
        baseX = baseX - intervalW / 2.0;
    }
    double m = getMargin();
    if (m > 0.0) {
        double cut = intervalW * getMargin();
        intervalW = intervalW - cut;
        baseX = baseX + (cut / 2);
    }
    return new double[]{intervalW, baseX};
}

private Rectangle2D getBar(PlotOrientation orientation, double intervalH, double seriesBarWidth, int series, double baseX, double[] yyValues) {
    Rectangle2D bar = null;
    if (orientation == PlotOrientation.HORIZONTAL) {
        bar = getHorizontalBar(intervalH, seriesBarWidth, series, baseX, yyValues);
    } else if (orientation == PlotOrientation.VERTICAL) {
        bar = getVerticalBar(intervalH, seriesBarWidth, series, baseX, yyValues);
    }
    return bar;
}

private Rectangle2D getHorizontalBar(double intervalH, double seriesBarWidth, int series, double baseX, double[] yyValues) {
    double barY0 = baseX + (seriesBarWidth * series);
    double barY1 = barY0 + seriesBarWidth;
    double rx = Math.min(yyValues[0], yyValues[1]);
    double rw = intervalH;
    double ry = Math.min(barY0, barY1);
    double rh = Math.abs(barY1 - barY0);
    return new Rectangle2D.Double(rx, ry, rw, rh);
}

private Rectangle2D getVerticalBar(double intervalH, double seriesBarWidth, int series, double baseX, double[] yyValues) {
    double barX0 = baseX + (seriesBarWidth * series);
    double barX1 = barX0 + seriesBarWidth;
    double rx = Math.min(barX0, barX1);
    double rw = Math.abs(barX1 - barX0);
    double ry = Math.min(yyValues[0], yyValues[1]);
    double rh = intervalH;
    return new Rectangle2D.Double(rx, ry, rw, rh);
}

private RectangleEdge getBarBase(PlotOrientation orientation, double y1, ValueAxis rangeAxis) {
    boolean positive = (y1 > 0.0);
    boolean inverted = rangeAxis.isInverted();
    RectangleEdge barBase;
    if (orientation == PlotOrientation.HORIZONTAL) {
        barBase = positive && inverted || !positive && !inverted ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        barBase = positive && !inverted || !positive && inverted ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
    return barBase;
}

private void drawBarAndLabel(Graphics2D g2, int series, int item, Rectangle2D bar, RectangleEdge barBase, XYPlot plot, XYDataset dataset, PlotRenderingInfo info) {
    getBarPainter().paintBar(g2, this, series, item, bar, barBase);

    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar, dataset.getYValue(series, item) < 0.0);
    }

    if (info != null) {
        EntityCollection entities = info.getOwner().getEntityCollection();
        if (entities != null) {
            addEntity(entities, bar, dataset, series, item, bar.getCenterX(), bar.getCenterY());
        }
    }
}