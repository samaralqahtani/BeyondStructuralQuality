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

    int visibleRow = state.getVisibleSeriesIndex(row);
    if (visibleRow < 0) {
        return;
    }

    Number dataValue = dataset.getValue(row, column);
    if (dataValue == null) {
        return;
    }

    double value = dataValue.doubleValue();
    PlotOrientation orientation = plot.getOrientation();
    double barW0 = calculateBarW0(plot, orientation, dataArea, domainAxis,
            state, visibleRow, column);
    double[] barL0L1 = calculateBarL0L1(value);
    if (barL0L1 == null) {
        return;
    }

    RectangleEdge axisEdge = plot.getRangeAxisEdge();
    double transL0 = rangeAxis.valueToJava2D(
            barL0L1[0], dataArea, axisEdge);
    double transL1 = rangeAxis.valueToJava2D(
            barL0L1[1], dataArea, axisEdge);
    double barL0 = Math.min(transL0, transL1);
    double barLength = Math.abs(transL1 - transL0);

    RectangleEdge barBase = calculateBarBase(
            orientation, value >= this.base, rangeAxis.isInverted());
    double lengthAdjustment = calculateBarLengthAdjustment(barLength);
    double startAdjustment = isFarBarBase(orientation, barBase)
            ? lengthAdjustment : 0.0;

    Rectangle2D bar = createBar(
            orientation, barW0, barL0 - startAdjustment,
            state.getBarWidth(), barLength + lengthAdjustment);

    paintBar(g2, row, column, bar, barBase);
    drawBarItemLabel(g2, dataset, row, column, plot, bar, value);
    updateBarCrosshair(
            state, plot, dataset, row, column, value, barW0, barL0,
            orientation);
    addBarEntity(state, dataset, row, column, bar);
}

private RectangleEdge calculateBarBase(PlotOrientation orientation,
                                       boolean positive,
                                       boolean inverted) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        if ((positive && inverted) || (!positive && !inverted)) {
            return RectangleEdge.RIGHT;
        }
        return RectangleEdge.LEFT;
    }

    if ((positive && !inverted) || (!positive && inverted)) {
        return RectangleEdge.BOTTOM;
    }
    return RectangleEdge.TOP;
}

private double calculateBarLengthAdjustment(double barLength) {
    double minimumLength = getMinimumBarLength();
    if (barLength > 0.0 && barLength < minimumLength) {
        return minimumLength - barLength;
    }
    return 0.0;
}

private boolean isFarBarBase(PlotOrientation orientation,
                             RectangleEdge barBase) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return barBase == RectangleEdge.RIGHT;
    }
    return barBase == RectangleEdge.BOTTOM;
}

private Rectangle2D createBar(PlotOrientation orientation,
                              double barW0,
                              double barL0,
                              double barWidth,
                              double barLength) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                barL0, barW0, barLength, barWidth);
    }
    return new Rectangle2D.Double(
            barW0, barL0, barWidth, barLength);
}

private void paintBar(Graphics2D g2,
                      int row,
                      int column,
                      Rectangle2D bar,
                      RectangleEdge barBase) {
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(
                g2, this, row, column, bar, barBase, true);
    }
    this.barPainter.paintBar(
            g2, this, row, column, bar, barBase);
}

private void drawBarItemLabel(Graphics2D g2,
                              CategoryDataset dataset,
                              int row,
                              int column,
                              CategoryPlot plot,
                              Rectangle2D bar,
                              double value) {
    CategoryItemLabelGenerator generator =
            getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(
                g2, dataset, row, column, plot, generator, bar, value < 0.0);
    }
}

private void updateBarCrosshair(CategoryItemRendererState state,
                                CategoryPlot plot,
                                CategoryDataset dataset,
                                int row,
                                int column,
                                double value,
                                double barW0,
                                double barL0,
                                PlotOrientation orientation) {
    int datasetIndex = plot.indexOf(dataset);
    updateCrosshairValues(
            state.getCrosshairState(),
            dataset.getRowKey(row),
            dataset.getColumnKey(column),
            value,
            datasetIndex,
            barW0,
            barL0,
            orientation);
}

private void addBarEntity(CategoryItemRendererState state,
                          CategoryDataset dataset,
                          int row,
                          int column,
                          Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}