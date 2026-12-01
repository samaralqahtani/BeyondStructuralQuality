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

    double barL0 = calculateBarL0(rangeAxis, dataArea, plot, barL0L1);
    double barLength = calculateBarLength(rangeAxis, dataArea, barL0L1);
    double barLengthAdj = adjustBarLength(barLength);
    RectangleEdge barBase = determineBarBase(orientation, value, rangeAxis.isInverted());
    double barL0Adj = adjustBarL0(orientation, value, rangeAxis.isInverted(), barLengthAdj);

    Rectangle2D bar = createBar(orientation, barW0, barL0, barL0Adj, barLength, barLengthAdj, state.getBarWidth());
    drawBar(g2, row, column, bar, barBase);

    if (isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, getItemLabelGenerator(row, column), bar, value < 0.0);
    }

    updateCrosshair(state, dataset, row, column, value, plot, barW0, barL0, orientation);
    addEntity(state, dataset, row, column, bar);
}

private boolean isRowVisible(CategoryItemRendererState state, int row) {
    return state.getVisibleSeriesIndex(row) >= 0;
}

private boolean isDataValueNull(CategoryDataset dataset, int row, int column) {
    return dataset.getValue(row, column) == null;
}

private double calculateBarL0(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, double[] barL0L1) {
    RectangleEdge edge = plot.getRangeAxisEdge();
    return Math.min(rangeAxis.valueToJava2D(barL0L1[0], dataArea, edge),
                    rangeAxis.valueToJava2D(barL0L1[1], dataArea, edge));
}

private double calculateBarLength(ValueAxis rangeAxis, Rectangle2D dataArea, double[] barL0L1) {
    RectangleEdge edge = plot.getRangeAxisEdge();
    return Math.abs(rangeAxis.valueToJava2D(barL0L1[1], dataArea, edge) -
                    rangeAxis.valueToJava2D(barL0L1[0], dataArea, edge));
}

private double adjustBarLength(double barLength) {
    return (barLength > 0.0 && barLength < getMinimumBarLength()) ? getMinimumBarLength() - barLength : 0.0;
}

private RectangleEdge determineBarBase(PlotOrientation orientation, double value, boolean inverted) {
    boolean positive = value >= this.base;
    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted) || (!positive && !inverted) ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (positive && !inverted) || (!positive && inverted) ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private double adjustBarL0(PlotOrientation orientation, double value, boolean inverted, double barLengthAdj) {
    boolean positive = value >= this.base;
    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted) || (!positive && !inverted) ? barLengthAdj : 0.0;
    } else {
        return (positive && !inverted) || (!positive && inverted) ? barLengthAdj : 0.0;
    }
}

private Rectangle2D createBar(PlotOrientation orientation, double barW0, double barL0, double barL0Adj, double barLength, double barLengthAdj, double barWidth) {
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

private void updateCrosshair(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, double value, CategoryPlot plot, double barW0, double barL0, PlotOrientation orientation) {
    int datasetIndex = plot.indexOf(dataset);
    updateCrosshairValues(state.getCrosshairState(), dataset.getRowKey(row), dataset.getColumnKey(column), value, datasetIndex, barW0, barL0, orientation);
}

private void addEntity(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}