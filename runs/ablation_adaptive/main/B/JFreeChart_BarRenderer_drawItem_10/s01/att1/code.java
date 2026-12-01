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
        return;  // the bar is not visible
    }

    double[] barBounds = calculateBarBounds(plot, dataArea, rangeAxis, value, orientation, barL0L1);
    Rectangle2D bar = createBarRectangle(orientation, barBounds, state.getBarWidth(), barW0);

    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, row, column, bar, getBarBase(positive, inverted, orientation), true);
    }
    this.barPainter.paintBar(g2, this, row, column, bar, getBarBase(positive, inverted, orientation));

    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }

    updateCrosshairValues(state, dataset, row, column, value, barW0, barBounds[0], orientation);
    addEntityCollection(state, dataset, row, column, bar);
}

private boolean isDrawable(CategoryItemRendererState state, int row, CategoryDataset dataset) {
    return state.getVisibleSeriesIndex(row) >= 0 && dataset.getValue(row, column) != null;
}

private double[] calculateBarBounds(CategoryPlot plot, Rectangle2D dataArea, ValueAxis rangeAxis, double value, PlotOrientation orientation, double[] barL0L1) {
    RectangleEdge edge = plot.getRangeAxisEdge();
    double transL0 = rangeAxis.valueToJava2D(barL0L1[0], dataArea, edge);
    double transL1 = rangeAxis.valueToJava2D(barL0L1[1], dataArea, edge);
    boolean positive = (value >= this.base);
    boolean inverted = rangeAxis.isInverted();
    double barL0 = Math.min(transL0, transL1);
    double barLength = Math.abs(transL1 - transL0);
    double barLengthAdj = 0.0;
    if (barLength > 0.0 && barLength < getMinimumBarLength()) {
        barLengthAdj = getMinimumBarLength() - barLength;
    }
    double barL0Adj = 0.0;
    if (orientation == PlotOrientation.HORIZONTAL) {
        if (positive && inverted || !positive && !inverted) {
            barL0Adj = barLengthAdj;
        }
    } else {
        if (positive && !inverted || !positive && inverted) {
            barL0Adj = barLengthAdj;
        }
    }
    return new double[]{barL0, barLength, barL0Adj, barLengthAdj};
}

private Rectangle2D createBarRectangle(PlotOrientation orientation, double[] barBounds, double barWidth, double barW0) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barBounds[0] - barBounds[2], barW0, barBounds[1] + barBounds[3], barWidth);
    } else {
        return new Rectangle2D.Double(barW0, barBounds[0] - barBounds[2], barWidth, barBounds[1] + barBounds[3]);
    }
}

private void updateCrosshairValues(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, double value, double barW0, double barL0, PlotOrientation orientation) {
    int datasetIndex = plot.indexOf(dataset);
    updateCrosshairValues(state.getCrosshairState(), dataset.getRowKey(row), dataset.getColumnKey(column), value, datasetIndex, barW0, barL0, orientation);
}

private void addEntityCollection(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}