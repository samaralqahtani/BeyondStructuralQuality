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

    // Get Y values
    double[] yValues = getYValues(intervalDataset, series, item);
    if (Double.isNaN(yValues[0]) || Double.isNaN(yValues[1])) {
        return;
    }

    // Convert to Java2D coordinates
    double yy0 = rangeAxis.valueToJava2D(yValues[0], dataArea, plot.getRangeAxisEdge());
    double yy1 = rangeAxis.valueToJava2D(yValues[1], dataArea, plot.getRangeAxisEdge());

    // Get X coordinates
    double[] xCoordinates = getXCoordinates(intervalDataset, series, item, domainAxis, dataArea, plot);
    double baseX = xCoordinates[0];
    double intervalW = xCoordinates[1];

    // Apply margin adjustments
    double[] adjustedCoords = applyMargin(baseX, intervalW);
    baseX = adjustedCoords[0];
    intervalW = adjustedCoords[1];

    // Calculate bar dimensions
    double intervalH = Math.abs(yy0 - yy1);
    double seriesBarWidth = intervalW / dataset.getSeriesCount();
    
    Rectangle2D bar = createBarRectangle(plot, baseX, seriesBarWidth, series, yy0, yy1, intervalH);
    
    // Determine bar base edge
    RectangleEdge barBase = determineBarBase(plot, yValues[1], rangeAxis);

    // Draw based on pass
    drawBasedOnPass(g2, series, item, bar, barBase, dataset, plot, info, pass, yValues[1]);
}

private double[] getYValues(IntervalXYDataset dataset, int series, int item) {
    double y0, y1;
    if (getUseYInterval()) {
        y0 = dataset.getStartYValue(series, item);
        y1 = dataset.getEndYValue(series, item);
    } else {
        y0 = getBase();
        y1 = dataset.getYValue(series, item);
    }
    return new double[]{y0, y1};
}

private double[] getXCoordinates(IntervalXYDataset dataset, int series, int item,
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
    
    return new double[]{baseX, intervalW};
}

private double[] applyMargin(double baseX, double intervalW) {
    double adjustedBaseX = baseX;
    double adjustedIntervalW = intervalW;
    
    double margin = getMargin();
    if (margin > 0.0) {
        double cut = intervalW * margin;
        adjustedIntervalW = intervalW - cut;
        adjustedBaseX = baseX + (cut / 2);
    }
    
    return new double[]{adjustedBaseX, adjustedIntervalW};
}

private Rectangle2D createBarRectangle(XYPlot plot, double baseX, double seriesBarWidth,
                                      int series, double yy0, double yy1, double intervalH) {
    if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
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

private RectangleEdge determineBarBase(XYPlot plot, double y1, ValueAxis rangeAxis) {
    boolean positive = (y1 > 0.0);
    boolean inverted = rangeAxis.isInverted();
    
    if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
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

private void drawBasedOnPass(Graphics2D g2, int series, int item, Rectangle2D bar,
                             RectangleEdge barBase, XYDataset dataset, XYPlot plot,
                             PlotRenderingInfo info, int pass, double y1) {
    if (pass == 0 && getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, series, item, bar, barBase, !getUseYInterval());
    }
    
    if (pass == 1) {
        getBarPainter().paintBar(g2, this, series, item, bar, barBase);

        if (isItemLabelVisible(series, item)) {
            XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
            drawItemLabel(g2, dataset, series, item, plot, generator, bar, y1 < 0.0);
        }

        // Add entity for the item
        if (info != null) {
            EntityCollection entities = info.getOwner().getEntityCollection();
            if (entities != null) {
                addEntity(entities, bar, dataset, series, item, bar.getCenterX(), bar.getCenterY());
            }
        }
    }
}