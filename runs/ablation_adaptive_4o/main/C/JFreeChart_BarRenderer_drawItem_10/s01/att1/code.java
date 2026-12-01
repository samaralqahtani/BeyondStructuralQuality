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
    PlotOrientation orientation = plot.getOrientation();
    double barW0 = calculateBarW0(plot, orientation, dataArea, domainAxis, state, state.getVisibleSeriesIndex(row), column);
    double[] barL0L1 = calculateBarL0L1(value);

    if (barL0L1 == null) {
        return;
    }

    RectangleEdge edge = plot.getRangeAxisEdge();
    double transL0 = rangeAxis.valueToJava2D(barL0L1[0], dataArea, edge);
    double transL1 = rangeAxis.valueToJava2D(barL0L1[1], dataArea, edge);

    BarAttributes barAttributes = calculateBarAttributes(value, transL0, transL1, rangeAxis, orientation);
    Rectangle2D bar = createBarRectangle(barAttributes, barW0, state.getBarWidth(), orientation);

    drawBarShadow(g2, row, column, bar, barAttributes.barBase);
    drawBar(g2, row, column, bar, barAttributes.barBase);

    drawItemLabelIfVisible(g2, dataset, row, column, plot, bar, value < 0.0);
    updateCrosshair(state, dataset, row, column, value, plot, barW0, barAttributes.barL0, orientation);
    addEntityIfRequired(state, dataset, row, column, bar);
}

private boolean isRowVisible(CategoryItemRendererState state, int row) {
    return state.getVisibleSeriesIndex(row) >= 0;
}

private boolean isDataValueNull(CategoryDataset dataset, int row, int column) {
    return dataset.getValue(row, column) == null;
}

private BarAttributes calculateBarAttributes(double value, double transL0, double transL1, ValueAxis rangeAxis, PlotOrientation orientation) {
    boolean positive = (value >= this.base);
    boolean inverted = rangeAxis.isInverted();
    double barL0 = Math.min(transL0, transL1);
    double barLength = Math.abs(transL1 - transL0);
    double barLengthAdj = calculateBarLengthAdjustment(barLength);
    double barL0Adj = 0.0;
    RectangleEdge barBase;

    if (orientation == PlotOrientation.HORIZONTAL) {
        barBase = determineHorizontalBarBase(positive, inverted, barLengthAdj);
        if (barBase == RectangleEdge.RIGHT) {
            barL0Adj = barLengthAdj;
        }
    } else {
        barBase = determineVerticalBarBase(positive, inverted, barLengthAdj);
        if (barBase == RectangleEdge.BOTTOM) {
            barL0Adj = barLengthAdj;
        }
    }

    return new BarAttributes(barL0 - barL0Adj, barLength + barLengthAdj, barBase);
}

private double calculateBarLengthAdjustment(double barLength) {
    return (barLength > 0.0 && barLength < getMinimumBarLength()) ? getMinimumBarLength() - barLength : 0.0;
}

private RectangleEdge determineHorizontalBarBase(boolean positive, boolean inverted, double barLengthAdj) {
    return (positive && inverted) || (!positive && !inverted) ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
}

private RectangleEdge determineVerticalBarBase(boolean positive, boolean inverted, double barLengthAdj) {
    return (positive && !inverted) || (!positive && inverted) ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
}

private Rectangle2D createBarRectangle(BarAttributes barAttributes, double barW0, double barWidth, PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barAttributes.barL0, barW0, barAttributes.barLength, barWidth);
    } else {
        return new Rectangle2D.Double(barW0, barAttributes.barL0, barWidth, barAttributes.barLength);
    }
}

private void drawBarShadow(Graphics2D g2, int row, int column, Rectangle2D bar, RectangleEdge barBase) {
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, row, column, bar, barBase, true);
    }
}

private void drawBar(Graphics2D g2, int row, int column, Rectangle2D bar, RectangleEdge barBase) {
    this.barPainter.paintBar(g2, this, row, column, bar, barBase);
}

private void drawItemLabelIfVisible(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar, boolean negative) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, negative);
    }
}

private void updateCrosshair(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, double value, CategoryPlot plot, double barW0, double barL0, PlotOrientation orientation) {
    int datasetIndex = plot.indexOf(dataset);
    updateCrosshairValues(state.getCrosshairState(), dataset.getRowKey(row), dataset.getColumnKey(column), value, datasetIndex, barW0, barL0, orientation);
}

private void addEntityIfRequired(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private static class BarAttributes {
    final double barL0;
    final double barLength;
    final RectangleEdge barBase;

    BarAttributes(double barL0, double barLength, RectangleEdge barBase) {
        this.barL0 = barL0;
        this.barLength = barLength;
        this.barBase = barBase;
    }
}