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
    BarGeometry geometry = createBarGeometry(
            state, dataArea, plot, domainAxis, rangeAxis,
            visibleRow, column, value, orientation);

    if (geometry == null) {
        return;
    }

    paintBar(g2, row, column, geometry);
    drawLabel(g2, dataset, plot, row, column, value, geometry.bar);
    updateCrosshair(
            state, plot, dataset, row, column, value, orientation, geometry);
    addEntity(state, dataset, row, column, geometry.bar);
}

private BarGeometry createBarGeometry(CategoryItemRendererState state,
                                      Rectangle2D dataArea,
                                      CategoryPlot plot,
                                      CategoryAxis domainAxis,
                                      ValueAxis rangeAxis,
                                      int visibleRow,
                                      int column,
                                      double value,
                                      PlotOrientation orientation) {

    double[] limits = calculateBarL0L1(value);
    if (limits == null) {
        return null;
    }

    double barW0 = calculateBarW0(
            plot, orientation, dataArea, domainAxis,
            state, visibleRow, column);

    RectangleEdge rangeEdge = plot.getRangeAxisEdge();
    double translatedStart =
            rangeAxis.valueToJava2D(limits[0], dataArea, rangeEdge);
    double translatedEnd =
            rangeAxis.valueToJava2D(limits[1], dataArea, rangeEdge);

    double barL0 = Math.min(translatedStart, translatedEnd);
    double barLength = Math.abs(translatedEnd - translatedStart);
    double lengthAdjustment = calculateLengthAdjustment(barLength);
    RectangleEdge barBase = determineBarBase(
            orientation, value >= this.base, rangeAxis.isInverted());

    double positionAdjustment =
            isAdjustedAtStart(barBase) ? lengthAdjustment : 0.0;

    Rectangle2D bar = createBar(
            orientation,
            barW0,
            barL0 - positionAdjustment,
            barLength + lengthAdjustment,
            state.getBarWidth());

    return new BarGeometry(bar, barBase, barW0, barL0);
}

private double calculateLengthAdjustment(double barLength) {
    double minimumLength = getMinimumBarLength();
    return barLength > 0.0 && barLength < minimumLength
            ? minimumLength - barLength
            : 0.0;
}

private RectangleEdge determineBarBase(PlotOrientation orientation,
                                       boolean positive,
                                       boolean inverted) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return positive == inverted
                ? RectangleEdge.RIGHT
                : RectangleEdge.LEFT;
    }

    return positive != inverted
            ? RectangleEdge.BOTTOM
            : RectangleEdge.TOP;
}

private boolean isAdjustedAtStart(RectangleEdge barBase) {
    return barBase == RectangleEdge.RIGHT
            || barBase == RectangleEdge.BOTTOM;
}

private Rectangle2D createBar(PlotOrientation orientation,
                              double barW0,
                              double barL0,
                              double barLength,
                              double barWidth) {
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
                g2, this, row, column,
                geometry.bar, geometry.base, true);
    }

    this.barPainter.paintBar(
            g2, this, row, column, geometry.bar, geometry.base);
}

private void drawLabel(Graphics2D g2,
                       CategoryDataset dataset,
                       CategoryPlot plot,
                       int row,
                       int column,
                       double value,
                       Rectangle2D bar) {
    CategoryItemLabelGenerator generator =
            getItemLabelGenerator(row, column);

    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(
                g2, dataset, row, column, plot,
                generator, bar, value < 0.0);
    }
}

private void updateCrosshair(CategoryItemRendererState state,
                             CategoryPlot plot,
                             CategoryDataset dataset,
                             int row,
                             int column,
                             double value,
                             PlotOrientation orientation,
                             BarGeometry geometry) {
    updateCrosshairValues(
            state.getCrosshairState(),
            dataset.getRowKey(row),
            dataset.getColumnKey(column),
            value,
            plot.indexOf(dataset),
            geometry.barW0,
            geometry.barL0,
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
    private final double barW0;
    private final double barL0;

    private BarGeometry(Rectangle2D bar,
                        RectangleEdge base,
                        double barW0,
                        double barL0) {
        this.bar = bar;
        this.base = base;
        this.barW0 = barW0;
        this.barL0 = barL0;
    }
}