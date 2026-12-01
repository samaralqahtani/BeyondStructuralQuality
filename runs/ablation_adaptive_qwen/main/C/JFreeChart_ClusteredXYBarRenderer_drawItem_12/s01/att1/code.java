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

    double y0, y1;
    getYValues(intervalDataset, series, item, y0, y1);
    
    if (Double.isNaN(y0) || Double.isNaN(y1)) {
        return;
    }

    double yy0 = rangeAxis.valueToJava2D(y0, dataArea, plot.getRangeAxisEdge());
    double yy1 = rangeAxis.valueToJava2D(y1, dataArea, plot.getRangeAxisEdge());

    double xx0 = domainAxis.valueToJava2D(
        intervalDataset.getStartXValue(series, item), 
        dataArea, 
        plot.getDomainAxisEdge()
    );

    double xx1 = domainAxis.valueToJava2D(
        intervalDataset.getEndXValue(series, item), 
        dataArea, 
        plot.getDomainAxisEdge()
    );

    BarDimensions barDims = calculateBarDimensions(xx0, xx1, yy0, yy1, series, dataset.getSeriesCount());
    Rectangle2D bar = createBar(plot.getOrientation(), barDims);
    
    RectangleEdge barBase = determineBarBase(plot.getOrientation(), y1, rangeAxis.isInverted());
    
    renderBar(g2, series, item, bar, barBase, pass, info, dataset, plot);
}

private void getYValues(IntervalXYDataset dataset, int series, int item, double y0, double y1) {
    if (getUseYInterval()) {
        y0 = dataset.getStartYValue(series, item);
        y1 = dataset.getEndYValue(series, item);
    } else {
        y0 = getBase();
        y1 = dataset.getYValue(series, item);
    }
}

private BarDimensions calculateBarDimensions(double xx0, double xx1, double yy0, double yy1, int series, int numSeries) {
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
    
    double intervalH = Math.abs(yy0 - yy1);
    double seriesBarWidth = intervalW / numSeries;
    
    return new BarDimensions(baseX, seriesBarWidth, intervalH, yy0, yy1, series);
}

private Rectangle2D createBar(PlotOrientation orientation, BarDimensions dims) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return createHorizontalBar(dims);
    } else {
        return createVerticalBar(dims);
    }
}

private Rectangle2D createHorizontalBar(BarDimensions dims) {
    double barY0 = dims.baseX + (dims.seriesBarWidth * dims.series);
    double barY1 = barY0 + dims.seriesBarWidth;
    double rx = Math.min(dims.yy0, dims.yy1);
    double rw = dims.intervalH;
    double ry = Math.min(barY0, barY1);
    double rh = Math.abs(barY1 - barY0);
    return new Rectangle2D.Double(rx, ry, rw, rh);
}

private Rectangle2D createVerticalBar(BarDimensions dims) {
    double barX0 = dims.baseX + (dims.seriesBarWidth * dims.series);
    double barX1 = barX0 + dims.seriesBarWidth;
    double rx = Math.min(barX0, barX1);
    double rw = Math.abs(barX1 - barX0);
    double ry = Math.min(dims.yy0, dims.yy1);
    double rh = dims.intervalH;
    return new Rectangle2D.Double(rx, ry, rw, rh);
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
                      RectangleEdge barBase, int pass, PlotRenderingInfo info, 
                      XYDataset dataset, XYPlot plot) {
    if (pass == 0 && getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, series, item, bar, barBase, !getUseYInterval());
    }
    
    if (pass == 1) {
        getBarPainter().paintBar(g2, this, series, item, bar, barBase);
        renderItemLabel(g2, series, item, bar, dataset, plot, y1 < 0.0);
        addBarEntity(info, bar, dataset, series, item);
    }
}

private void renderItemLabel(Graphics2D g2, int series, int item, Rectangle2D bar, 
                           XYDataset dataset, XYPlot plot, boolean negative) {
    if (isItemLabelVisible(series, item)) {
        XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
        drawItemLabel(g2, dataset, series, item, plot, generator, bar, negative);
    }
}

private void addBarEntity(PlotRenderingInfo info, Rectangle2D bar, 
                         XYDataset dataset, int series, int item) {
    if (info != null) {
        EntityCollection entities = info.getOwner().getEntityCollection();
        if (entities != null) {
            addEntity(entities, bar, dataset, series, item, 
                     bar.getCenterX(), bar.getCenterY());
        }
    }
}

private static class BarDimensions {
    final double baseX;
    final double seriesBarWidth;
    final double intervalH;
    final double yy0;
    final double yy1;
    final int series;
    
    BarDimensions(double baseX, double seriesBarWidth, double intervalH, 
                  double yy0, double yy1, int series) {
        this.baseX = baseX;
        this.seriesBarWidth = seriesBarWidth;
        this.intervalH = intervalH;
        this.yy0 = yy0;
        this.yy1 = yy1;
        this.series = series;
    }
}