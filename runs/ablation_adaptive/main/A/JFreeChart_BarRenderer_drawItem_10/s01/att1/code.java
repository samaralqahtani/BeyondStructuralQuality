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

    if (!isRowVisible(state, row) || isDataValueNull(dataset, row, column)) {
        return;
    }

    double value = dataset.getValue(row, column).doubleValue();
    double barW0 = calculateBarW0(plot, plot.getOrientation(), dataArea, domainAxis, state, state.getVisibleSeriesIndex(row), column);
    double[] barL0L1 = calculateBarL0L1(value);

    if (barL0L1 == null) {
        return;
    }

    drawBar(g2, state, dataArea, plot, rangeAxis, dataset, row, column, value, barW0, barL0L1);
}

private boolean isRowVisible(CategoryItemRendererState state, int row) {
    return state.getVisibleSeriesIndex(row) >= 0;
}

private boolean isDataValueNull(CategoryDataset dataset, int row, int column) {
    return dataset.getValue(row, column) == null;
}

private void drawBar(Graphics2D g2,
                     CategoryItemRendererState state,
                     Rectangle2D dataArea,
                     CategoryPlot plot,
                     ValueAxis rangeAxis,
                     CategoryDataset dataset,
                     int row,
                     int column,
                     double value,
                     double barW0,
                     double[] barL0L1) {

    RectangleEdge edge = plot.getRangeAxisEdge();
    double transL0 = rangeAxis.valueToJava2D(barL0L1[0], dataArea, edge);
    double transL1 = rangeAxis.valueToJava2D(barL0L1[1], dataArea, edge);

    boolean positive = (value >= this.base);
    boolean inverted = rangeAxis.isInverted();
    double barL0 = Math.min(transL0, transL1);
    double barLength = Math.abs(transL1 - transL0);
    double barLengthAdj = calculateBarLengthAdjustment(barLength);
    double barL0Adj = calculateBarL0Adjustment(plot.getOrientation(), positive, inverted, barLengthAdj);
    RectangleEdge barBase = calculateBarBase(plot.getOrientation(), positive, inverted);

    Rectangle2D bar = createBar(plot.getOrientation(), barL0, barL0Adj, barW0, barLength, barLengthAdj, state.getBarWidth());

    paintBar(g2, row, column, bar, barBase);
    drawItemLabelIfVisible(g2, dataset, row, column, plot, bar, value);
    updateCrosshairValues(state.getCrosshairState(), dataset, value, plot.indexOf(dataset), barW0, barL0, plot.getOrientation());
    addItemEntityIfCollected(state, dataset, row, column, bar);
}

private double calculateBarLengthAdjustment(double barLength) {
    return barLength > 0.0 && barLength < getMinimumBarLength() ? getMinimumBarLength() - barLength : 0.0;
}

private double calculateBarL0Adjustment(PlotOrientation orientation, boolean positive, boolean inverted, double barLengthAdj) {
    return (orientation == PlotOrientation.HORIZONTAL && positive && inverted || !positive && !inverted) ||
            (orientation == PlotOrientation.VERTICAL && positive && !inverted || !positive && inverted) ? barLengthAdj : 0.0;
}

private RectangleEdge calculateBarBase(PlotOrientation orientation, boolean positive, boolean inverted) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return positive && inverted || !positive && !inverted ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return positive && !inverted || !positive && inverted ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private Rectangle2D createBar(PlotOrientation orientation, double barL0, double barL0Adj, double barW0, double barLength, double barLengthAdj, double barWidth) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0 - barL0Adj, barW0, barLength + barLengthAdj, barWidth);
    } else {
        return new Rectangle2D.Double(barW0, barL0 - barL0Adj, barWidth, barLength + barLengthAdj);
    }
}

private void paintBar(Graphics2D g2, int row, int column, Rectangle2D bar, RectangleEdge barBase) {
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, row, column, bar, barBase, true);
    }
    this.barPainter.paintBar(g2, this, row, column, bar, barBase);
}

private void drawItemLabelIfVisible(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar, double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }
}

private void addItemEntityIfCollected(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}