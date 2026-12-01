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
    if (yValues.areInvalid()) {
        return;
    }

    CoordinateConverter converter = new CoordinateConverter(dataArea, plot, domainAxis, rangeAxis);
    BarCoordinates coordinates = converter.convertToCoordinates(intervalDataset, series, item, yValues);
    
    BarDimensions dimensions = calculateBarDimensions(coordinates, dataset, series, plot);
    Rectangle2D bar = createBarRectangle(dimensions, plot.getOrientation());
    
    RectangleEdge barBase = determineBarBase(plot, yValues.y1, rangeAxis);
    
    renderBar(g2, bar, series, item, barBase, pass, dataset, plot, info);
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

private BarDimensions calculateBarDimensions(BarCoordinates coords, XYDataset dataset, int series, XYPlot plot) {
    double intervalW = coords.xx1 - coords.xx0;
    double baseX = coords.xx0;
    
    if (this.centerBarAtStartValue) {
        baseX = baseX - intervalW / 2.0;
    }
    
    double margin = getMargin();
    if (margin > 0.0) {
        double cut = intervalW * margin;
        intervalW = intervalW - cut;
        baseX = baseX + (cut / 2);
    }
    
    double intervalH = Math.abs(coords.yy0 - coords.yy1);
    double seriesBarWidth = intervalW / dataset.getSeriesCount();
    
    return new BarDimensions(baseX, seriesBarWidth, intervalH, coords);
}

private Rectangle2D createBarRectangle(BarDimensions dims, PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return createHorizontalBar(dims);
    } else {
        return createVerticalBar(dims);
    }
}

private Rectangle2D createHorizontalBar(BarDimensions dims) {
    double barY0 = dims.baseX + (dims.seriesBarWidth * dims.series);
    double barY1 = barY0 + dims.seriesBarWidth;
    double rx = Math.min(dims.coords.yy0, dims.coords.yy1);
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
    double ry = Math.min(dims.coords.yy0, dims.coords.yy1);
    double rh = dims.intervalH;
    return new Rectangle2D.Double(rx, ry, rw, rh);
}

private RectangleEdge determineBarBase(XYPlot plot, double y1, ValueAxis rangeAxis) {
    boolean positive = (y1 > 0.0);
    boolean inverted = rangeAxis.isInverted();
    PlotOrientation orientation = plot.getOrientation();
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted || !positive && !inverted) ? 
               RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (positive && !inverted || !positive && inverted) ? 
               RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private void renderBar(Graphics2D g2, Rectangle2D bar, int series, int item, 
                      RectangleEdge barBase, int pass, XYDataset dataset, 
                      XYPlot plot, PlotRenderingInfo info) {
    if (pass == 0 && getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, series, item, bar, barBase,
            !getUseYInterval());
    }
    
    if (pass == 1) {
        getBarPainter().paintBar(g2, this, series, item, bar, barBase);

        if (isItemLabelVisible(series, item)) {
            XYItemLabelGenerator generator = getItemLabelGenerator(series, item);
            drawItemLabel(g2, dataset, series, item, plot, generator, bar, 
                         getYValueForLabelCheck(dataset, series, item) < 0.0);
        }

        addBarEntity(info, bar, dataset, series, item);
    }
}

private double getYValueForLabelCheck(XYDataset dataset, int series, int item) {
    if (dataset instanceof IntervalXYDataset) {
        IntervalXYDataset intervalDataset = (IntervalXYDataset) dataset;
        return intervalDataset.getYValue(series, item);
    }
    return 0.0;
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

// Helper classes to encapsulate related data
private static class YValues {
    final double y0;
    final double y1;
    
    YValues(double y0, double y1) {
        this.y0 = y0;
        this.y1 = y1;
    }
    
    boolean areInvalid() {
        return Double.isNaN(y0) || Double.isNaN(y1);
    }
}

private static class BarCoordinates {
    final double yy0;
    final double yy1;
    final double xx0;
    final double xx1;
    
    BarCoordinates(double yy0, double yy1, double xx0, double xx1) {
        this.yy0 = yy0;
        this.yy1 = yy1;
        this.xx0 = xx0;
        this.xx1 = xx1;
    }
}

private static class BarDimensions {
    final double baseX;
    final double seriesBarWidth;
    final double intervalH;
    final BarCoordinates coords;
    final int series;
    
    BarDimensions(double baseX, double seriesBarWidth, double intervalH, 
                  BarCoordinates coords) {
        this.baseX = baseX;
        this.seriesBarWidth = seriesBarWidth;
        this.intervalH = intervalH;
        this.coords = coords;
        this.series = coords.series; // Assuming series is stored in coords or passed separately
    }
}

private static class CoordinateConverter {
    private final Rectangle2D dataArea;
    private final XYPlot plot;
    private final ValueAxis domainAxis;
    private final ValueAxis rangeAxis;
    
    CoordinateConverter(Rectangle2D dataArea, XYPlot plot, 
                       ValueAxis domainAxis, ValueAxis rangeAxis) {
        this.dataArea = dataArea;
        this.plot = plot;
        this.domainAxis = domainAxis;
        this.rangeAxis = rangeAxis;
    }
    
    BarCoordinates convertToCoordinates(IntervalXYDataset dataset, int series, 
                                      int item, YValues yValues) {
        double yy0 = rangeAxis.valueToJava2D(yValues.y0, dataArea, plot.getRangeAxisEdge());
        double yy1 = rangeAxis.valueToJava2D(yValues.y1, dataArea, plot.getRangeAxisEdge());
        
        RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
        double x0 = dataset.getStartXValue(series, item);
        double xx0 = domainAxis.valueToJava2D(x0, dataArea, xAxisLocation);
        double x1 = dataset.getEndXValue(series, item);
        double xx1 = domainAxis.valueToJava2D(x1, dataArea, xAxisLocation);
        
        return new BarCoordinates(yy0, yy1, xx0, xx1);
    }
}