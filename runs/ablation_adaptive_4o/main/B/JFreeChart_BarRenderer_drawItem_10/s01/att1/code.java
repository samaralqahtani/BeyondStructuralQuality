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

    if (!isRowVisible(state, row) || !isDataValueValid(dataset, row, column)) {
        return;
    }

    double value = dataset.getValue(row, column).doubleValue();
    PlotOrientation orientation = plot.getOrientation();
    double barW0 = calculateBarW0(plot, orientation, dataArea, domainAxis, state, state.getVisibleSeriesIndex(row), column);
    double[] barL0L1 = calculateBarL0L1(value);

    if (barL0L1 == null) {
        return;
    }

    double barL0 = calculateBarStart(rangeAxis, dataArea, plot, barL0L1);
    double barLength = calculateBarLength(rangeAxis, dataArea, barL0L1);
    double barLengthAdj = adjustBarLength(barLength);
    double barL0Adj = calculateBarStartAdjustment(rangeAxis, value, barLengthAdj, plot.getOrientation());
    RectangleEdge barBase = determineBarBase(rangeAxis, value, plot.getOrientation());

    Rectangle2D bar = createBarRectangle(orientation, barW0, barL0, barLength, barLengthAdj, barL0Adj, state.getBarWidth());
    drawBar(g2, row, column, bar, barBase);

    if (isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, getItemLabelGenerator(row, column), bar, value < 0.0);
    }

    updateCrosshair(state, dataset, row, column, value, barW0, barL0, orientation);
    addEntity(state, dataset, row, column, bar);
}

private boolean isRowVisible(CategoryItemRendererState state, int row) {
    return state.getVisibleSeriesIndex(row) >= 0;
}

private boolean isDataValueValid(CategoryDataset dataset, int row, int column) {
    return dataset.getValue(row, column) != null;
}

private double calculateBarStart(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, double[] barL0L1) {
    double transL0 = rangeAxis.valueToJava2D(barL0L1[0], dataArea, plot.getRangeAxisEdge());
    double transL1 = rangeAxis.valueToJava2D(barL0L1[1], dataArea, plot.getRangeAxisEdge());
    return Math.min(transL0, transL1);
}

private double calculateBarLength(ValueAxis rangeAxis, Rectangle2D dataArea, double[] barL0L1) {
    double transL0 = rangeAxis.valueToJava2D(barL0L1[0], dataArea, RectangleEdge.BOTTOM);
    double transL1 = rangeAxis.valueToJava2D(barL0L1[1], dataArea, RectangleEdge.BOTTOM);
    return Math.abs(transL1 - transL0);
}

private double adjustBarLength(double barLength) {
    return (barLength > 0.0 && barLength < getMinimumBarLength()) ? getMinimumBarLength() - barLength : 0.0;
}

private double calculateBarStartAdjustment(ValueAxis rangeAxis, double value, double barLengthAdj, PlotOrientation orientation) {
    boolean positive = (value >= this.base);
    boolean inverted = rangeAxis.isInverted();
    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted || !positive && !inverted) ? barLengthAdj : 0.0;
    } else {
        return (positive && !inverted || !positive && inverted) ? barLengthAdj : 0.0;
    }
}

private RectangleEdge determineBarBase(ValueAxis rangeAxis, double value, PlotOrientation orientation) {
    boolean positive = (value >= this.base);
    boolean inverted = rangeAxis.isInverted();
    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted || !positive && !inverted) ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (positive && !inverted || !positive && inverted) ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private Rectangle2D createBarRectangle(PlotOrientation orientation, double barW0, double barL0, double barLength, double barLengthAdj, double barL0Adj, double barWidth) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0 - barL0Adj, barW0, barLength + barLengthAdj, barWidth);
    } else {
        return new Rectangle2D.Double(barW0, barL0 - barL0Adj, barWidth, barLength + barLengthAdj);
    }
}

private void drawBar(Graphics2D g2, int row, int column, Rectangle2D bar, RectangleEdge barBase) {
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, row, column, bar, barBase, true);
    }
    this.barPainter.paintBar(g2, this, row, column, bar, barBase);
}

private void updateCrosshair(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, double value, double barW0, double barL0, PlotOrientation orientation) {
    int datasetIndex = getPlot().indexOf(dataset);
    updateCrosshairValues(state.getCrosshairState(), dataset.getRowKey(row), dataset.getColumnKey(column), value, datasetIndex, barW0, barL0, orientation);
}

private void addEntity(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}