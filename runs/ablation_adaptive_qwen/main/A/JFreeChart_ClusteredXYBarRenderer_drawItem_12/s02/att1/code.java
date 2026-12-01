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

    YValues yValues = getYValues(intervalDataset, series, item);
    if (Double.isNaN(yValues.y0) || Double.isNaN(yValues.y1)) {
        return;
    }

    double yy0 = rangeAxis.valueToJava2D(yValues.y0, dataArea, plot.getRangeAxisEdge());
    double yy1 = rangeAxis.valueToJava2D(yValues.y1, dataArea, plot.getRangeAxisEdge());

    XValues xValues = getXValues(intervalDataset, series, item, domainAxis, dataArea, plot);
    BarDimensions barDimensions = calculateBarDimensions(xValues, yy0, yy1, dataset, series, plot);

    Rectangle2D bar = createBarRectangle(barDimensions, plot.getOrientation());
    RectangleEdge barBase = determineBarBase(plot.getOrientation(), yValues.y1, rangeAxis.isInverted());

    renderBar(g2, series, item, bar, barBase, pass, !getUseYInterval());

    if (pass == 1) {
        handleItemLabelsAndEntities(g2, dataset, series, item, plot, bar, yValues.y1, info);
    }
}

private YValues getYValues(IntervalXYDataset dataset, int series, int item) {
    double y0, y1;
    if (getUseYInterval()) {
        y0 = dataset.getStartYValue(series, item);
        y1 = dataset.getEndYValue(series, item);
    } else {
        y0 = getBase();
        y1 = dataset.getYValue(series, item);
    }
    return new YValues(y0, y1);
}

private XValues getXValues(IntervalXYDataset dataset, int series, int item,
                          ValueAxis domainAxis, Rectangle2D dataArea, XYPlot plot) {
    double x0 = dataset.getStartXValue(series, item);
    double xx0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());
    double x1 = dataset.getEndXValue(series, item);
    double xx1 = domainAxis.valueToJava2D(x1, dataArea, plot.getDomainAxisEdge());
    
    double intervalW = xx1 - xx0;
    double baseX = xx0;
    if (this.centerBarAtStartValue) {
        baseX = baseX - intervalW / 2.0;
    }
    double m = getMargin();
    if (m > 0.0) {
        double cut = intervalW * getMargin();
        intervalW = intervalW - cut;
        baseX = baseX + (cut / 2);
    }
    
    return new XValues(xx0, xx1, intervalW, baseX);
}

private BarDimensions calculateBarDimensions(XValues xValues, double yy0, double yy1,
                                           XYDataset dataset, int series, XYPlot plot) {
    double intervalH = Math.abs(yy0 - yy1);
    int numSeries = dataset.getSeriesCount();
    double seriesBarWidth = xValues.intervalW / numSeries;
    
    return new BarDimensions(xValues.baseX, seriesBarWidth, yy0, yy1, intervalH, series);
}

private Rectangle2D createBarRectangle(BarDimensions dimensions, PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        double barY0 = dimensions.baseX + (dimensions.seriesBarWidth * dimensions.series);
        double barY1 = barY0 + dimensions.seriesBarWidth;
        double rx = Math.min(dimensions.yy0, dimensions.yy1);
        double rw = dimensions.intervalH;
        double ry = Math.min(barY0, barY1);
        double rh = Math.abs(barY1 - barY0);
        return new Rectangle2D.Double(rx, ry, rw, rh);
    } else {
        double barX0 = dimensions.baseX + (dimensions.seriesBarWidth * dimensions.series);
        double barX1 = barX0 + dimensions.seriesBarWidth;
        double rx = Math.min(barX0, barX1);
        double rw = Math.abs(barX1 - barX0);
        double ry = Math.min(dimensions.yy0, dimensions.yy1);
        double rh = dimensions.intervalH;
        return new Rectangle2D.Double(rx, ry, rw, rh);
    }
}

private RectangleEdge determineBarBase(PlotOrientation orientation, double y1, boolean inverted) {
    boolean positive = (y1 > 0.0);
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        if (positive && inverted || !positive && !inverted) {
            return RectangleEdge.RIGHT;
        } else {
            return RectangleEdge.LEFT;
        }
    } else {
        if (positive && !inverted || !positive && inverted) {
            return RectangleEdge.BOTTOM;
        } else {
            return RectangleEdge.TOP;
        }
    }
}

private void renderBar(Graphics2D g2, int series, int item, Rectangle2D bar, 
                      RectangleEdge barBase, int pass, boolean useYIntervalFlag) {
    if (pass == 0 && getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, series, item, bar, barBase, useYIntervalFlag);
    }
    if (pass == 1) {
        getBarPainter().paintBar(g2, this, series, item, bar, barBase);
    }
}

private void handleItemLabelsAndEntities(Graphics2D g2, XYDataset dataset, int series, int item,
                                        XYPlot plot, Rectangle2D bar, double y1, 
                                        PlotRenderingInfo info) {
    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar, y1 < 0.0);
    }

    if (info != null) {
        EntityCollection entities = info.getOwner().getEntityCollection();
        if (entities != null) {
            addEntity(entities, bar, dataset, series, item, bar.getCenterX(), bar.getCenterY());
        }
    }
}

private static class YValues {
    final double y0;
    final double y1;
    
    YValues(double y0, double y1) {
        this.y0 = y0;
        this.y1 = y1;
    }
}

private static class XValues {
    final double xx0;
    final double xx1;
    final double intervalW;
    final double baseX;
    
    XValues(double xx0, double xx1, double intervalW, double baseX) {
        this.xx0 = xx0;
        this.xx1 = xx1;
        this.intervalW = intervalW;
        this.baseX = baseX;
    }
}

private static class BarDimensions {
    final double baseX;
    final double seriesBarWidth;
    final double yy0;
    final double yy1;
    final double intervalH;
    final int series;
    
    BarDimensions(double baseX, double seriesBarWidth, double yy0, double yy1, 
                 double intervalH, int series) {
        this.baseX = baseX;
        this.seriesBarWidth = seriesBarWidth;
        this.yy0 = yy0;
        this.yy1 = yy1;
        this.intervalH = intervalH;
        this.series = series;
    }
}