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
    if (getUseYInterval()) {
        y0 = intervalDataset.getStartYValue(series, item);
        y1 = intervalDataset.getEndYValue(series, item);
    } else {
        y0 = getBase();
        y1 = intervalDataset.getYValue(series, item);
    }
    
    if (Double.isNaN(y0) || Double.isNaN(y1)) {
        return;
    }

    double yy0 = rangeAxis.valueToJava2D(y0, dataArea, plot.getRangeAxisEdge());
    double yy1 = rangeAxis.valueToJava2D(y1, dataArea, plot.getRangeAxisEdge());

    double x0 = intervalDataset.getStartXValue(series, item);
    double xx0 = domainAxis.valueToJava2D(x0, dataArea, plot.getDomainAxisEdge());

    double x1 = intervalDataset.getEndXValue(series, item);
    double xx1 = domainAxis.valueToJava2D(x1, dataArea, plot.getDomainAxisEdge());

    double intervalW = xx1 - xx0;
    double baseX = calculateBaseX(xx0, intervalW);
    
    double m = getMargin();
    if (m > 0.0) {
        double cut = intervalW * m;
        intervalW = intervalW - cut;
        baseX = baseX + (cut / 2);
    }

    double intervalH = Math.abs(yy0 - yy1);
    PlotOrientation orientation = plot.getOrientation();
    double seriesBarWidth = intervalW / dataset.getSeriesCount();

    Rectangle2D bar = createBarRectangle(orientation, baseX, seriesBarWidth, 
                                       series, yy0, yy1, intervalH);
    
    RectangleEdge barBase = determineBarBase(orientation, y1, rangeAxis.isInverted());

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

        if (info != null) {
            EntityCollection entities = info.getOwner().getEntityCollection();
            if (entities != null) {
                addEntity(entities, bar, dataset, series, item,
                        bar.getCenterX(), bar.getCenterY());
            }
        }
    }
}

private double calculateBaseX(double xx0, double intervalW) {
    double baseX = xx0;
    if (this.centerBarAtStartValue) {
        baseX = baseX - intervalW / 2.0;
    }
    return baseX;
}

private Rectangle2D createBarRectangle(PlotOrientation orientation, 
                                     double baseX, double seriesBarWidth, int series,
                                     double yy0, double yy1, double intervalH) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return createHorizontalBar(baseX, seriesBarWidth, series, yy0, yy1, intervalH);
    } else {
        return createVerticalBar(baseX, seriesBarWidth, series, yy0, yy1, intervalH);
    }
}

private Rectangle2D createHorizontalBar(double baseX, double seriesBarWidth, int series,
                                       double yy0, double yy1, double intervalH) {
    double barY0 = baseX + (seriesBarWidth * series);
    double barY1 = barY0 + seriesBarWidth;
    double rx = Math.min(yy0, yy1);
    double rw = intervalH;
    double ry = Math.min(barY0, barY1);
    double rh = Math.abs(barY1 - barY0);
    return new Rectangle2D.Double(rx, ry, rw, rh);
}

private Rectangle2D createVerticalBar(double baseX, double seriesBarWidth, int series,
                                     double yy0, double yy1, double intervalH) {
    double barX0 = baseX + (seriesBarWidth * series);
    double barX1 = barX0 + seriesBarWidth;
    double rx = Math.min(barX0, barX1);
    double rw = Math.abs(barX1 - barX0);
    double ry = Math.min(yy0, yy1);
    double rh = intervalH;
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