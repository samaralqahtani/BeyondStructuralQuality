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

    drawItemLabelIfVisible(g2, dataset, row, column, plot, bar, value);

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
    double barLengthAdj = (barLength > 0.0 && barLength < getMinimumBarLength()) ? getMinimumBarLength() - barLength : 0.0;
    double barL0Adj = 0.0;
    RectangleEdge barBase;

    if (orientation == PlotOrientation.HORIZONTAL) {
        if (positive == inverted) {
            barL0Adj = barLengthAdj;
            barBase = RectangleEdge.RIGHT;
        } else {
            barBase = RectangleEdge.LEFT;
        }
    } else {
        if (positive != inverted) {
            barL0Adj = barLengthAdj;
            barBase = RectangleEdge.BOTTOM;
        } else {
            barBase = RectangleEdge.TOP;
        }
    }

    return new BarAttributes(barL0, barLength, barL0Adj, barLengthAdj, barBase);
}

private Rectangle2D createBarRectangle(BarAttributes attributes, double barW0, double barWidth, PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(attributes.barL0 - attributes.barL0Adj, barW0, attributes.barLength + attributes.barLengthAdj, barWidth);
    } else {
        return new Rectangle2D.Double(barW0, attributes.barL0 - attributes.barL0Adj, barWidth, attributes.barLength + attributes.barLengthAdj);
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

private void drawItemLabelIfVisible(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar, double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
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
    final double barL0Adj;
    final double barLengthAdj;
    final RectangleEdge barBase;

    BarAttributes(double barL0, double barLength, double barL0Adj, double barLengthAdj, RectangleEdge barBase) {
        this.barL0 = barL0;
        this.barLength = barLength;
        this.barL0Adj = barL0Adj;
        this.barLengthAdj = barLengthAdj;
        this.barBase = barBase;
    }
}