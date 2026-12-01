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
    double barW0 = calculateBarW0(plot, orientation, dataArea, domainAxis,
            state, visibleRow, column);

    double[] barLimits = calculateBarL0L1(value);
    if (barLimits == null) {
        return;
    }

    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    double translatedLower = rangeAxis.valueToJava2D(
            barLimits[0], dataArea, rangeAxisEdge);
    double translatedUpper = rangeAxis.valueToJava2D(
            barLimits[1], dataArea, rangeAxisEdge);

    double barL0 = Math.min(translatedLower, translatedUpper);
    double barLength = Math.abs(translatedUpper - translatedLower);
    double lengthAdjustment = calculateBarLengthAdjustment(barLength);
    RectangleEdge barBase = calculateBarBase(
            orientation, value >= this.base, rangeAxis.isInverted());

    double startAdjustment = isAdjustedAtStart(barBase)
            ? lengthAdjustment : 0.0;

    Rectangle2D bar = createBar(
            orientation, barW0, barL0 - startAdjustment,
            barLength + lengthAdjustment, state.getBarWidth());

    paintBar(g2, row, column, bar, barBase);
    drawBarItemLabel(g2, dataset, row, column, plot, bar, value);
    updateBarCrosshair(state, plot, dataset, row, column, value,
            barW0, barL0, orientation);
    addBarEntity(state, dataset, row, column, bar);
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
                      Rectangle2D bar,
                      RectangleEdge barBase) {
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(
                g2, this, row, column, bar, barBase, true);
    }
    this.barPainter.paintBar(
            g2, this, row, column, bar, barBase);
}

private void drawBarItemLabel(Graphics2D g2,
                              CategoryDataset dataset,
                              int row,
                              int column,
                              CategoryPlot plot,
                              Rectangle2D bar,
                              double value) {
    CategoryItemLabelGenerator generator =
            getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator,
                bar, value < 0.0);
    }
}

private void updateBarCrosshair(CategoryItemRendererState state,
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