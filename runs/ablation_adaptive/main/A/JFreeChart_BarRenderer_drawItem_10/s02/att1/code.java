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

    if (!isRowVisible(state, row) || !isDataValueNotNull(dataset, row, column)) {
        return;
    }

    double value = dataset.getValue(row, column).doubleValue();
    double barW0 = calculateBarW0(plot, plot.getOrientation(), dataArea, domainAxis, state, state.getVisibleSeriesIndex(row), column);
    double[] barL0L1 = calculateBarL0L1(value);

    if (barL0L1 == null) {
        return;
    }

    RectangleEdge edge = plot.getRangeAxisEdge();
    double transL0 = rangeAxis.valueToJava2D(barL0L1[0], dataArea, edge);
    double transL1 = rangeAxis.valueToJava2D(barL0L1[1], dataArea, edge);
    RectangleEdge barBase = calculateBarBase(plot.getOrientation(), value, rangeAxis.isInverted());

    double barL0 = Math.min(transL0, transL1);
    double barLength = Math.abs(transL1 - transL0);
    double barLengthAdj = calculateBarLengthAdjustment(barLength);
    double barL0Adj = calculateBarL0Adjustment(plot.getOrientation(), value, rangeAxis.isInverted(), barLengthAdj);

    Rectangle2D bar = drawBar(plot.getOrientation(), barL0, barL0Adj, barW0, barLength, barLengthAdj, state.getBarWidth());

    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, row, column, bar, barBase, true);
    }

    this.barPainter.paintBar(g2, this, row, column, bar, barBase);
    drawItemLabelIfVisible(g2, dataset, row, column, plot, bar, value);
    updateCrosshairValues(state, dataset, row, column, value, barW0, barL0, plot.getOrientation());
    addItemEntityIfCollectionExists(state, dataset, row, column, bar);
}

private boolean isRowVisible(CategoryItemRendererState state, int row) {
    return state.getVisibleSeriesIndex(row) >= 0;
}

private boolean isDataValueNotNull(CategoryDataset dataset, int row, int column) {
    return dataset.getValue(row, column) != null;
}

private RectangleEdge calculateBarBase(PlotOrientation orientation, double value, boolean inverted) {
    boolean positive = (value >= this.base);
    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted || !positive && !inverted) ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (positive && !inverted || !positive && inverted) ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private double calculateBarLengthAdjustment(double barLength) {
    return (barLength > 0.0 && barLength < getMinimumBarLength()) ? getMinimumBarLength() - barLength : 0.0;
}

private double calculateBarL0Adjustment(PlotOrientation orientation, double value, boolean inverted, double barLengthAdj) {
    boolean positive = (value >= this.base);
    return (orientation == PlotOrientation.HORIZONTAL && positive && inverted || !positive && !inverted)
            || (orientation != PlotOrientation.HORIZONTAL && positive && !inverted || !positive && inverted) ? barLengthAdj : 0.0;
}

private Rectangle2D drawBar(PlotOrientation orientation, double barL0, double barL0Adj, double barW0, double barLength, double barLengthAdj, double barWidth) {
    return orientation == PlotOrientation.HORIZONTAL
            ? new Rectangle2D.Double(barL0 - barL0Adj, barW0, barLength + barLengthAdj, barWidth)
            : new Rectangle2D.Double(barW0, barL0 - barL0Adj, barWidth, barLength + barLengthAdj);
}

private void drawItemLabelIfVisible(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar, double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }
}

private void addItemEntityIfCollectionExists(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}