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

    if (!isRowVisible(state, row) || !isDataValid(dataset, row, column)) {
        return;
    }

    double value = dataset.getValue(row, column).doubleValue();
    PlotOrientation orientation = plot.getOrientation();
    double barW0 = calculateBarW0(plot, orientation, dataArea, domainAxis, state, state.getVisibleSeriesIndex(row), column);
    double[] barL0L1 = calculateBarL0L1(value);

    if (barL0L1 == null) {
        return;
    }

    RectangleEdge edge = plot.getRangeAxisEdge();
    double transL0 = rangeAxis.valueToJava2D(barL0L1[0], dataArea, edge);
    double transL1 = rangeAxis.valueToJava2D(barL0L1[1], dataArea, edge);

    BarGeometry barGeometry = computeBarGeometry(value, transL0, transL1, rangeAxis, orientation);
    Rectangle2D bar = createBarRectangle(barGeometry, barW0, state.getBarWidth(), orientation);

    renderBar(g2, row, column, bar, barGeometry.barBase);
    renderItemLabel(g2, dataset, row, column, plot, bar, value);
    updateCrosshairState(state, dataset, row, column, value, plot, barW0, barGeometry.barL0, orientation);
    addEntity(state, dataset, row, column, bar);
}

private boolean isRowVisible(CategoryItemRendererState state, int row) {
    return state.getVisibleSeriesIndex(row) >= 0;
}

private boolean isDataValid(CategoryDataset dataset, int row, int column) {
    return dataset.getValue(row, column) != null;
}

private BarGeometry computeBarGeometry(double value, double transL0, double transL1, ValueAxis rangeAxis, PlotOrientation orientation) {
    boolean positive = value >= this.base;
    boolean inverted = rangeAxis.isInverted();
    double barL0 = Math.min(transL0, transL1);
    double barLength = Math.abs(transL1 - transL0);
    double barLengthAdj = (barLength > 0.0 && barLength < getMinimumBarLength()) ? getMinimumBarLength() - barLength : 0.0;
    double barL0Adj = 0.0;
    RectangleEdge barBase;

    if (orientation == PlotOrientation.HORIZONTAL) {
        barBase = (positive && inverted || !positive && !inverted) ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
        if (barBase == RectangleEdge.RIGHT) {
            barL0Adj = barLengthAdj;
        }
    } else {
        barBase = (positive && !inverted || !positive && inverted) ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
        if (barBase == RectangleEdge.BOTTOM) {
            barL0Adj = barLengthAdj;
        }
    }

    return new BarGeometry(barL0 - barL0Adj, barLength + barLengthAdj, barBase);
}

private Rectangle2D createBarRectangle(BarGeometry barGeometry, double barW0, double barWidth, PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barGeometry.barL0, barW0, barGeometry.barLength, barWidth);
    } else {
        return new Rectangle2D.Double(barW0, barGeometry.barL0, barWidth, barGeometry.barLength);
    }
}

private void renderBar(Graphics2D g2, int row, int column, Rectangle2D bar, RectangleEdge barBase) {
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, row, column, bar, barBase, true);
    }
    this.barPainter.paintBar(g2, this, row, column, bar, barBase);
}

private void renderItemLabel(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar, double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, value < 0.0);
    }
}

private void updateCrosshairState(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, double value, CategoryPlot plot, double barW0, double barL0, PlotOrientation orientation) {
    int datasetIndex = plot.indexOf(dataset);
    updateCrosshairValues(state.getCrosshairState(), dataset.getRowKey(row), dataset.getColumnKey(column), value, datasetIndex, barW0, barL0, orientation);
}

private void addEntity(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private static class BarGeometry {
    final double barL0;
    final double barLength;
    final RectangleEdge barBase;

    BarGeometry(double barL0, double barLength, RectangleEdge barBase) {
        this.barL0 = barL0;
        this.barLength = barLength;
        this.barBase = barBase;
    }
}