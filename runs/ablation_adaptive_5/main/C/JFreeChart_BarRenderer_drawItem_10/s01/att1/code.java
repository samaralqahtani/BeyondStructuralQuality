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
    if (visibleRow < 0) {
        return;
    }

    Number dataValue = dataset.getValue(row, column);
    if (dataValue == null) {
        return;
    }

    double value = dataValue.doubleValue();
    PlotOrientation orientation = plot.getOrientation();
    BarGeometry geometry = createBarGeometry(state, dataArea, plot,
            domainAxis, rangeAxis, visibleRow, column, value, orientation);

    if (geometry == null) {
        return;
    }

    paintBar(g2, row, column, geometry);
    drawBarItemLabel(g2, dataset, row, column, plot, geometry.bar, value);
    updateBarCrosshair(state, plot, dataset, row, column, value,
            geometry, orientation);
    addBarEntity(state, dataset, row, column, geometry.bar);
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

    double barW0 = calculateBarW0(plot, orientation, dataArea, domainAxis,
            state, visibleRow, column);
    double[] barLimits = calculateBarL0L1(value);
    if (barLimits == null) {
        return null;
    }

    RectangleEdge axisEdge = plot.getRangeAxisEdge();
    double translatedL0 = rangeAxis.valueToJava2D(
            barLimits[0], dataArea, axisEdge);
    double translatedL1 = rangeAxis.valueToJava2D(
            barLimits[1], dataArea, axisEdge);

    double barL0 = Math.min(translatedL0, translatedL1);
    double barLength = Math.abs(translatedL1 - translatedL0);
    double lengthAdjustment = calculateBarLengthAdjustment(barLength);

    boolean positive = value >= this.base;
    boolean inverted = rangeAxis.isInverted();
    RectangleEdge baseEdge = calculateBarBase(
            orientation, positive, inverted);

    double positionAdjustment = isTrailingBase(baseEdge)
            ? lengthAdjustment : 0.0;
    Rectangle2D bar = createBarRectangle(orientation, state, barW0,
            barL0 - positionAdjustment, barLength + lengthAdjustment);

    return new BarGeometry(bar, baseEdge, barW0, barL0);
}

private double calculateBarLengthAdjustment(double barLength) {
    double minimumLength = getMinimumBarLength();
    if (barLength > 0.0 && barLength < minimumLength) {
        return minimumLength - barLength;
    }
    return 0.0;
}

private RectangleEdge calculateBarBase(PlotOrientation orientation,
                                       boolean positive,
                                       boolean inverted) {

    if (orientation == PlotOrientation.HORIZONTAL) {
        return positive == inverted
                ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    }
    return positive != inverted
            ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
}

private boolean isTrailingBase(RectangleEdge baseEdge) {
    return baseEdge == RectangleEdge.RIGHT
            || baseEdge == RectangleEdge.BOTTOM;
}

private Rectangle2D createBarRectangle(PlotOrientation orientation,
                                       CategoryItemRendererState state,
                                       double barW0,
                                       double barL0,
                                       double barLength) {

    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0, barW0, barLength,
                state.getBarWidth());
    }
    return new Rectangle2D.Double(barW0, barL0, state.getBarWidth(),
            barLength);
}

private void paintBar(Graphics2D g2,
                      int row,
                      int column,
                      BarGeometry geometry) {

    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, row, column,
                geometry.bar, geometry.baseEdge, true);
    }
    this.barPainter.paintBar(g2, this, row, column,
            geometry.bar, geometry.baseEdge);
}

private void drawBarItemLabel(Graphics2D g2,
                              CategoryDataset dataset,
                              int row,
                              int column,
                              CategoryPlot plot,
                              Rectangle2D bar,
                              double value) {

    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                value < 0.0);
    }
}

private void updateBarCrosshair(CategoryItemRendererState state,
                                CategoryPlot plot,
                                CategoryDataset dataset,
                                int row,
                                int column,
                                double value,
                                BarGeometry geometry,
                                PlotOrientation orientation) {

    int datasetIndex = plot.indexOf(dataset);
    updateCrosshairValues(state.getCrosshairState(),
            dataset.getRowKey(row), dataset.getColumnKey(column), value,
            datasetIndex, geometry.barW0, geometry.barL0, orientation);
}

private void addBarEntity(CategoryItemRendererState state,
                          CategoryDataset dataset,
                          int row,
                          int column,
                          Rectangle2D bar) {

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private static class BarGeometry {

    private final Rectangle2D bar;
    private final RectangleEdge baseEdge;
    private final double barW0;
    private final double barL0;

    private BarGeometry(Rectangle2D bar,
                        RectangleEdge baseEdge,
                        double barW0,
                        double barL0) {
        this.bar = bar;
        this.baseEdge = baseEdge;
        this.barW0 = barW0;
        this.barL0 = barL0;
    }
}