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

    double y0;
    double y1;
    if (getUseYInterval()) {
        y0 = intervalDataset.getStartYValue(series, item);
        y1 = intervalDataset.getEndYValue(series, item);
    }
    else {
        y0 = getBase();
        y1 = intervalDataset.getYValue(series, item);
    }
    if (Double.isNaN(y0) || Double.isNaN(y1)) {
        return;
    }

    double yy0 = rangeAxis.valueToJava2D(y0, dataArea,
            plot.getRangeAxisEdge());
    double yy1 = rangeAxis.valueToJava2D(y1, dataArea,
            plot.getRangeAxisEdge());

    RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
    double x0 = intervalDataset.getStartXValue(series, item);
    double xx0 = domainAxis.valueToJava2D(x0, dataArea, xAxisLocation);

    double x1 = intervalDataset.getEndXValue(series, item);
    double xx1 = domainAxis.valueToJava2D(x1, dataArea, xAxisLocation);

    BarDimensions barDimensions = calculateBarDimensions(xx0, xx1, yy0, yy1, dataset, series);
    
    PlotOrientation orientation = plot.getOrientation();
    Rectangle2D bar = createBarRectangle(barDimensions, orientation);
    
    RectangleEdge barBase = determineBarBase(orientation, y1, rangeAxis.isInverted());
    
    renderBar(g2, series, item, bar, barBase, pass, info, dataset, plot, y1);
}

private BarDimensions calculateBarDimensions(double xx0, double xx1, double yy0, double yy1, 
                                           XYDataset dataset, int series) {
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
    int numSeries = dataset.getSeriesCount();
    double seriesBarWidth = intervalW / numSeries;

    return new BarDimensions(baseX, seriesBarWidth, yy0, yy1, intervalH, series);
}

private Rectangle2D createBarRectangle(BarDimensions dims, PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        double barY0 = dims.baseX + (dims.seriesBarWidth * dims.seriesIndex);
        double barY1 = barY0 + dims.seriesBarWidth;
        double rx = Math.min(dims.yy0, dims.yy1);
        double rw = dims.intervalH;
        double ry = Math.min(barY0, barY1);
        double rh = Math.abs(barY1 - barY0);
        return new Rectangle2D.Double(rx, ry, rw, rh);
    }
    else { // VERTICAL
        double barX0 = dims.baseX + (dims.seriesBarWidth * dims.seriesIndex);
        double barX1 = barX0 + dims.seriesBarWidth;
        double rx = Math.min(barX0, barX1);
        double rw = Math.abs(barX1 - barX0);
        double ry = Math.min(dims.yy0, dims.yy1);
        double rh = dims.intervalH;
        return new Rectangle2D.Double(rx, ry, rw, rh);
    }
}

private RectangleEdge determineBarBase(PlotOrientation orientation, double y1, boolean inverted) {
    boolean positive = (y1 > 0.0);
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        if (positive && inverted || !positive && !inverted) {
            return RectangleEdge.RIGHT;
        }
        else {
            return RectangleEdge.LEFT;
        }
    }
    else { // VERTICAL
        if (positive && !inverted || !positive && inverted) {
            return RectangleEdge.BOTTOM;
        }
        else {
            return RectangleEdge.TOP;
        }
    }
}

private void renderBar(Graphics2D g2, int series, int item, Rectangle2D bar, 
                      RectangleEdge barBase, int pass, PlotRenderingInfo info, 
                      XYDataset dataset, XYPlot plot, double y1) {
    if (pass == 0 && getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, series, item, bar, barBase,
            !getUseYInterval());
    }
    if (pass == 1) {
        getBarPainter().paintBar(g2, this, series, item, bar, barBase);

        if (isItemLabelVisible(series, item)) {
            XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
            drawItemLabel(g2, dataset, series, item, plot, generator, bar, y1 < 0.0);
        }

        // add an entity for the item...
        if (info != null) {
            EntityCollection entities = info.getOwner().getEntityCollection();
            if (entities != null) {
                addEntity(entities, bar, dataset, series, item,
                        bar.getCenterX(), bar.getCenterY());
            }
        }
    }
}

private static class BarDimensions {
    final double baseX;
    final double seriesBarWidth;
    final double yy0;
    final double yy1;
    final double intervalH;
    final int seriesIndex;
    
    BarDimensions(double baseX, double seriesBarWidth, double yy0, double yy1, 
                  double intervalH, int seriesIndex) {
        this.baseX = baseX;
        this.seriesBarWidth = seriesBarWidth;
        this.yy0 = yy0;
        this.yy1 = yy1;
        this.intervalH = intervalH;
        this.seriesIndex = seriesIndex;
    }
}