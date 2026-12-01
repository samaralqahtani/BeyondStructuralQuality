public void drawItem(Graphics2D g2,
                     CategoryItemRendererState state,
                     Rectangle2D dataArea,
                     CategoryPlot plot,
                     CategoryAxis domainAxis,
                     ValueAxis rangeAxis,
                     CategoryDataset dataset,
                     int row,
                     int column,
                     int pass) {

    int visibleRow = state.getVisibleSeriesIndex(row);
    Number dataValue = dataset.getValue(row, column);
    if (visibleRow < 0 || dataValue == null) {
        return;
    }

    double value = dataValue.doubleValue();
    PlotOrientation orientation = plot.getOrientation();
    double barW0 = calculateBarW0(
            plot, orientation, dataArea, domainAxis, state, visibleRow, column);

    double[] barRange = calculateBarL0L1(value);
    if (barRange == null) {
        return;
    }

    BarGeometry geometry = createBarGeometry(
            value, barRange, barW0, state.getBarWidth(),
            orientation, rangeAxis, dataArea, plot.getRangeAxisEdge());

    paintBar(g2, row, column, geometry);
    drawLabel(g2, dataset, row, column, plot, value, geometry.bar);
    updateCrosshair(state, plot, dataset, row, column, value,
            barW0, geometry.barL0, orientation);
    addEntity(state, dataset, row, column, geometry.bar);
}

private BarGeometry createBarGeometry(double value,
                                      double[] barRange,
                                      double barW0,
                                      double barWidth,
                                      PlotOrientation orientation,
                                      ValueAxis rangeAxis,
                                      Rectangle2D dataArea,
                                      RectangleEdge rangeAxisEdge) {

    double translatedStart =
            rangeAxis.valueToJava2D(barRange[0], dataArea, rangeAxisEdge);
    double translatedEnd =
            rangeAxis.valueToJava2D(barRange[1], dataArea, rangeAxisEdge);

    double barL0 = Math.min(translatedStart, translatedEnd);
    double barLength = Math.abs(translatedEnd - translatedStart);
    double lengthAdjustment = calculateLengthAdjustment(barLength);
    boolean adjustStart = isStartAdjusted(
            value >= this.base, rangeAxis.isInverted(), orientation);

    double startAdjustment = adjustStart ? lengthAdjustment : 0.0;
    RectangleEdge barBase = determineBarBase(
            value >= this.base, rangeAxis.isInverted(), orientation);

    Rectangle2D bar = createBar(
            orientation, barW0, barL0 - startAdjustment,
            barWidth, barLength + lengthAdjustment);

    return new BarGeometry(bar, barBase, barL0);
}

private double calculateLengthAdjustment(double barLength) {
    double minimumLength = getMinimumBarLength();
    return barLength > 0.0 && barLength < minimumLength
            ? minimumLength - barLength
            : 0.0;
}

private boolean isStartAdjusted(boolean positive,
                                boolean inverted,
                                PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return positive == inverted;
    }
    return positive != inverted;
}

private RectangleEdge determineBarBase(boolean positive,
                                       boolean inverted,
                                       PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return positive == inverted
                ? RectangleEdge.RIGHT
                : RectangleEdge.LEFT;
    }
    return positive != inverted
            ? RectangleEdge.BOTTOM
            : RectangleEdge.TOP;
}

private Rectangle2D createBar(PlotOrientation orientation,
                              double barW0,
                              double barL0,
                              double barWidth,
                              double barLength) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                barL0, barW0, barLength, barWidth);
    }
    return new Rectangle2D.Double(
            barW0, barL0, barWidth, barLength);
}

private void paintBar(Graphics2D g2,
                      int row,
                      int column,
                      BarGeometry geometry) {
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(
                g2, this, row, column, geometry.bar, geometry.base, true);
    }
    this.barPainter.paintBar(
            g2, this, row, column, geometry.bar, geometry.base);
}

private void drawLabel(Graphics2D g2,
                       CategoryDataset dataset,
                       int row,
                       int column,
                       CategoryPlot plot,
                       double value,
                       Rectangle2D bar) {
    CategoryItemLabelGenerator generator =
            getItemLabelGenerator(row, column);

    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(
                g2, dataset, row, column, plot, generator, bar, value < 0.0);
    }
}

private void updateCrosshair(CategoryItemRendererState state,
                             CategoryPlot plot,
                             CategoryDataset dataset,
                             int row,
                             int column,
                             double value,
                             double barW0,
                             double barL0,
                             PlotOrientation orientation) {
    updateCrosshairValues(
            state.getCrosshairState(),
            dataset.getRowKey(row),
            dataset.getColumnKey(column),
            value,
            plot.indexOf(dataset),
            barW0,
            barL0,
            orientation);
}

private void addEntity(CategoryItemRendererState state,
                       CategoryDataset dataset,
                       int row,
                       int column,
                       Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private static final class BarGeometry {
    private final Rectangle2D bar;
    private final RectangleEdge base;
    private final double barL0;

    private BarGeometry(Rectangle2D bar,
                        RectangleEdge base,
                        double barL0) {
        this.bar = bar;
        this.base = base;
        this.barL0 = barL0;
    }
}