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

    if (!isDrawable(state, row, dataset)) {
        return;
    }

    final double value = dataset.getValue(row, column).doubleValue();
    PlotOrientation orientation = plot.getOrientation();
    double barW0 = calculateBarW0(plot, orientation, dataArea, domainAxis, state, state.getVisibleSeriesIndex(row), column);
    double[] barL0L1 = calculateBarL0L1(value);
    if (barL0L1 == null) {
        return;
    }

    RectangleEdge edge = plot.getRangeAxisEdge();
    double transL0 = rangeAxis.valueToJava2D(barL0L1[0], dataArea, edge);
    double transL1 = rangeAxis.valueToJava2D(barL0L1[1], dataArea, edge);

    double barL0 = Math.min(transL0, transL1);
    double barLength = Math.abs(transL1 - transL0);
    double barLengthAdj = calculateBarLengthAdjustment(barLength);
    double barL0Adj = calculateBarL0Adjustment(value, rangeAxis.isInverted(), barLengthAdj, orientation);

    RectangleEdge barBase = calculateBarBase(value, rangeAxis.isInverted(), orientation);
    Rectangle2D bar = createBarRectangle(orientation, barL0, barL0Adj, barW0, barLength, barLengthAdj, state);

    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, row, column, bar, barBase, true);
    }
    this.barPainter.paintBar(g2, this, row, column, bar, barBase);

    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }

    int datasetIndex = plot.indexOf(dataset);
    updateCrosshairValues(state.getCrosshairState(), dataset.getRowKey(row), dataset.getColumnKey(column), value, datasetIndex, barW0, barL0, orientation);

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private boolean isDrawable(CategoryItemRendererState state, int row, CategoryDataset dataset) {
    return state.getVisibleSeriesIndex(row) >= 0 && dataset.getValue(row, column) != null;
}

private double calculateBarLengthAdjustment(double barLength) {
    return barLength > 0.0 && barLength < getMinimumBarLength() ? getMinimumBarLength() - barLength : 0.0;
}

private double calculateBarL0Adjustment(double value, boolean inverted, double barLengthAdj, PlotOrientation orientation) {
    return (value >= this.base) == inverted && orientation == PlotOrientation.HORIZONTAL ? barLengthAdj : 0.0;
}

private RectangleEdge calculateBarBase(double value, boolean inverted, PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return (value >= this.base) == inverted ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (value >= this.base) != inverted ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private Rectangle2D createBarRectangle(PlotOrientation orientation, double barL0, double barL0Adj, double barW0, double barLength, double barLengthAdj, CategoryItemRendererState state) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0 - barL0Adj, barW0, barLength + barLengthAdj, state.getBarWidth());
    } else {
        return new Rectangle2D.Double(barW0, barL0 - barL0Adj, state.getBarWidth(), barLength + barLengthAdj);
    }
}