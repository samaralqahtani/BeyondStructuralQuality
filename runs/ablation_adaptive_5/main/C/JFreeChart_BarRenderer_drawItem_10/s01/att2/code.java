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
    double barW0 = calculateBarW0(plot, orientation, dataArea, domainAxis,
            state, visibleRow, column);
    double[] barLimits = calculateBarL0L1(value);
    if (barLimits == null) {
        return;
    }

    RectangleEdge axisEdge = plot.getRangeAxisEdge();
    double translatedL0 = rangeAxis.valueToJava2D(
            barLimits[0], dataArea, axisEdge);
    double translatedL1 = rangeAxis.valueToJava2D(
            barLimits[1], dataArea, axisEdge);
    double barL0 = Math.min(translatedL0, translatedL1);
    double barLength = Math.abs(translatedL1 - translatedL0);
    double lengthAdjustment = calculateLengthAdjustment(barLength);

    RectangleEdge barBase = determineBarBase(
            orientation, value >= this.base, rangeAxis.isInverted());
    double positionAdjustment = isAdjustedAtStart(barBase)
            ? lengthAdjustment : 0.0;

    Rectangle2D bar = createBar(
            orientation, state, barW0, barL0 - positionAdjustment,
            barLength + lengthAdjustment);

    paintBar(g2, row, column, bar, barBase);
    drawLabel(g2, dataset, row, column, plot, bar, value);
    updateBarCrosshair(
            state, plot, dataset, row, column, value, barW0, barL0,
            orientation);
    addBarEntity(state, dataset, row, column, bar);
}

private double calculateLengthAdjustment(double barLength) {
    double minimumLength = getMinimumBarLength();
    if (barLength > 0.0 && barLength < minimumLength) {
        return minimumLength - barLength;
    }
    return 0.0;
}

private RectangleEdge determineBarBase(PlotOrientation orientation,
                                       boolean positive,
                                       boolean inverted) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        if ((positive && inverted) || (!positive && !inverted)) {
            return RectangleEdge.RIGHT;
        }
        return RectangleEdge.LEFT;
    }

    if ((positive && !inverted) || (!positive && inverted)) {
        return RectangleEdge.BOTTOM;
    }
    return RectangleEdge.TOP;
}

private boolean isAdjustedAtStart(RectangleEdge barBase) {
    return barBase == RectangleEdge.RIGHT
            || barBase == RectangleEdge.BOTTOM;
}

private Rectangle2D createBar(PlotOrientation orientation,
                              CategoryItemRendererState state,
                              double barW0,
                              double barL0,
                              double barLength) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                barL0, barW0, barLength, state.getBarWidth());
    }
    return new Rectangle2D.Double(
            barW0, barL0, state.getBarWidth(), barLength);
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
    this.barPainter.paintBar(g2, this, row, column, bar, barBase);
}

private void drawLabel(Graphics2D g2,
                       CategoryDataset dataset,
                       int row,
                       int column,
                       CategoryPlot plot,
                       Rectangle2D bar,
                       double value) {
    CategoryItemLabelGenerator generator =
            getItemLabelGenerator(row, column);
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