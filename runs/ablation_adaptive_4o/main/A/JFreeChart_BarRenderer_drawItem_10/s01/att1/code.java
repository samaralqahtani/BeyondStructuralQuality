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

    if (!isRowVisible(state, row) || !isValueValid(dataset, row, column)) {
        return;
    }

    double value = dataset.getValue(row, column).doubleValue();
    PlotOrientation orientation = plot.getOrientation();
    double barW0 = calculateBarW0(plot, orientation, dataArea, domainAxis, state, state.getVisibleSeriesIndex(row), column);
    double[] barL0L1 = calculateBarL0L1(value);

    if (barL0L1 == null) {
        return;
    }

    double barL0 = calculateBarL0(rangeAxis, dataArea, plot.getRangeAxisEdge(), barL0L1);
    double barLength = calculateBarLength(rangeAxis, dataArea, plot.getRangeAxisEdge(), barL0L1);
    double barLengthAdj = adjustBarLength(barLength);
    BarAdjustment barAdjustment = calculateBarAdjustment(orientation, value, rangeAxis, barLengthAdj);

    Rectangle2D bar = createBarRectangle(orientation, barW0, barL0, barAdjustment, state.getBarWidth(), barLength);
    drawBar(g2, row, column, bar, barAdjustment.baseEdge);

    if (isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, getItemLabelGenerator(row, column), bar, value < 0.0);
    }

    updateCrosshair(state, dataset, row, column, value, plot, barW0, barL0, orientation);
    addEntity(state, dataset, row, column, bar);
}

private boolean isRowVisible(CategoryItemRendererState state, int row) {
    return state.getVisibleSeriesIndex(row) >= 0;
}

private boolean isValueValid(CategoryDataset dataset, int row, int column) {
    return dataset.getValue(row, column) != null;
}

private double calculateBarL0(ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge, double[] barL0L1) {
    return Math.min(rangeAxis.valueToJava2D(barL0L1[0], dataArea, edge),
                    rangeAxis.valueToJava2D(barL0L1[1], dataArea, edge));
}

private double calculateBarLength(ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge, double[] barL0L1) {
    return Math.abs(rangeAxis.valueToJava2D(barL0L1[1], dataArea, edge) -
                    rangeAxis.valueToJava2D(barL0L1[0], dataArea, edge));
}

private double adjustBarLength(double barLength) {
    return (barLength > 0.0 && barLength < getMinimumBarLength()) ? getMinimumBarLength() - barLength : 0.0;
}

private BarAdjustment calculateBarAdjustment(PlotOrientation orientation, double value, ValueAxis rangeAxis, double barLengthAdj) {
    boolean positive = value >= this.base;
    boolean inverted = rangeAxis.isInverted();
    double barL0Adj = 0.0;
    RectangleEdge baseEdge;

    if (orientation == PlotOrientation.HORIZONTAL) {
        if ((positive && inverted) || (!positive && !inverted)) {
            barL0Adj = barLengthAdj;
            baseEdge = RectangleEdge.RIGHT;
        } else {
            baseEdge = RectangleEdge.LEFT;
        }
    } else {
        if ((positive && !inverted) || (!positive && inverted)) {
            barL0Adj = barLengthAdj;
            baseEdge = RectangleEdge.BOTTOM;
        } else {
            baseEdge = RectangleEdge.TOP;
        }
    }

    return new BarAdjustment(barL0Adj, baseEdge);
}

private Rectangle2D createBarRectangle(PlotOrientation orientation, double barW0, double barL0, BarAdjustment adjustment, double barWidth, double barLength) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0 - adjustment.barL0Adj, barW0, barLength + adjustment.barL0Adj, barWidth);
    } else {
        return new Rectangle2D.Double(barW0, barL0 - adjustment.barL0Adj, barWidth, barLength + adjustment.barL0Adj);
    }
}

private void drawBar(Graphics2D g2, int row, int column, Rectangle2D bar, RectangleEdge baseEdge) {
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, row, column, bar, baseEdge, true);
    }
    this.barPainter.paintBar(g2, this, row, column, bar, baseEdge);
}

private void updateCrosshair(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, double value, CategoryPlot plot, double barW0, double barL0, PlotOrientation orientation) {
    int datasetIndex = plot.indexOf(dataset);
    state.getCrosshairState().updateCrosshair(dataset.getRowKey(row), dataset.getColumnKey(column), value, datasetIndex, barW0, barL0, orientation);
}

private void addEntity(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private static class BarAdjustment {
    final double barL0Adj;
    final RectangleEdge baseEdge;

    BarAdjustment(double barL0Adj, RectangleEdge baseEdge) {
        this.barL0Adj = barL0Adj;
        this.baseEdge = baseEdge;
    }
}