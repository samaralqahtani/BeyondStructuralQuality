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

    if (!isDrawable(state, dataset, row, column)) {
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

    double barL0 = Math.min(transL0, transL1);
    double barLength = Math.abs(transL1 - transL0);
    double barLengthAdj = Math.max(0, getMinimumBarLength() - barLength);
    double barL0Adj = (barLength > 0.0 && barLength < getMinimumBarLength()) ? barLengthAdj : 0.0;

    RectangleEdge barBase = calculateBarBase(plot, rangeAxis, value, barL0, barL0Adj);
    Rectangle2D bar = calculateBar(plot.getOrientation(), barL0, barL0Adj, barW0, barLength, barLengthAdj, state);

    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, row, column, bar, barBase, true);
    }

    this.barPainter.paintBar(g2, this, row, column, bar, barBase);

    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }

    updateCrosshairValues(state.getCrosshairState(), dataset.getRowKey(row), dataset.getColumnKey(column), value, plot.indexOf(dataset), barW0, barL0, plot.getOrientation());

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private boolean isDrawable(CategoryItemRendererState state, CategoryDataset dataset, int row, int column) {
    return state.getVisibleSeriesIndex(row) >= 0 && dataset.getValue(row, column) != null;
}

private RectangleEdge calculateBarBase(CategoryPlot plot, ValueAxis rangeAxis, double value, double barL0, double barL0Adj) {
    boolean positive = (value >= this.base);
    boolean inverted = rangeAxis.isInverted();
    PlotOrientation orientation = plot.getOrientation();

    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted || !positive && !inverted) ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (positive && !inverted || !positive && inverted) ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private Rectangle2D calculateBar(PlotOrientation orientation, double barL0, double barL0Adj, double barW0, double barLength, double barLengthAdj, CategoryItemRendererState state) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0 - barL0Adj, barW0, barLength + barLengthAdj, state.getBarWidth());
    } else {
        return new Rectangle2D.Double(barW0, barL0 - barL0Adj, state.getBarWidth(), barLength + barLengthAdj);
    }
}