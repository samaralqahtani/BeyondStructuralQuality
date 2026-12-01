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

    // Check if row is visible and data value exists
    int visibleRow = state.getVisibleSeriesIndex(row);
    if (visibleRow < 0) {
        return;
    }
    
    Number dataValue = dataset.getValue(row, column);
    if (dataValue == null) {
        return;
    }

    final double value = dataValue.doubleValue();
    PlotOrientation orientation = plot.getOrientation();
    
    // Calculate bar position and length
    double barW0 = calculateBarW0(plot, orientation, dataArea, domainAxis,
            state, visibleRow, column);
    double[] barL0L1 = calculateBarL0L1(value);
    if (barL0L1 == null) {
        return;  // the bar is not visible
    }

    // Transform to Java2D coordinates
    RectangleEdge edge = plot.getRangeAxisEdge();
    double transL0 = rangeAxis.valueToJava2D(barL0L1[0], dataArea, edge);
    double transL1 = rangeAxis.valueToJava2D(barL0L1[1], dataArea, edge);

    // Apply minimum bar length adjustment
    BarDimensionCalculation calc = calculateBarDimensions(
        transL0, transL1, value, rangeAxis.isInverted(), orientation);
    
    // Create and draw the bar
    Rectangle2D bar = createBarRectangle(barW0, calc, state, orientation);
    
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, row, column, bar, 
            calc.barBase, true);
    }
    this.barPainter.paintBar(g2, this, row, column, bar, calc.barBase);

    // Draw item label if needed
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                (value < 0.0));
    }

    // Update crosshair values
    int datasetIndex = plot.indexOf(dataset);
    updateCrosshairValues(state.getCrosshairState(),
            dataset.getRowKey(row), dataset.getColumnKey(column), value,
            datasetIndex, barW0, calc.barL0, orientation);

    // Add entity if collecting
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private static class BarDimensionCalculation {
    final double barL0;
    final double barLength;
    final double barL0Adj;
    final RectangleEdge barBase;
    
    BarDimensionCalculation(double barL0, double barLength, 
                           double barL0Adj, RectangleEdge barBase) {
        this.barL0 = barL0;
        this.barLength = barLength;
        this.barL0Adj = barL0Adj;
        this.barBase = barBase;
    }
}

private BarDimensionCalculation calculateBarDimensions(double transL0, 
                                                      double transL1, 
                                                      double value, 
                                                      boolean inverted, 
                                                      PlotOrientation orientation) {
    boolean positive = (value >= this.base);
    double barL0 = Math.min(transL0, transL1);
    double barLength = Math.abs(transL1 - transL0);
    
    // Apply minimum bar length
    double barLengthAdj = 0.0;
    if (barLength > 0.0 && barLength < getMinimumBarLength()) {
        barLengthAdj = getMinimumBarLength() - barLength;
    }
    
    double barL0Adj = 0.0;
    RectangleEdge barBase;
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        if ((positive && inverted) || (!positive && !inverted)) {
            barL0Adj = barLengthAdj;
            barBase = RectangleEdge.RIGHT;
        } else {
            barBase = RectangleEdge.LEFT;
        }
    } else {
        if ((positive && !inverted) || (!positive && inverted)) {
            barL0Adj = barLengthAdj;
            barBase = RectangleEdge.BOTTOM;
        } else {
            barBase = RectangleEdge.TOP;
        }
    }
    
    return new BarDimensionCalculation(barL0, barLength, barL0Adj, barBase);
}

private Rectangle2D createBarRectangle(double barW0, 
                                      BarDimensionCalculation calc,
                                      CategoryItemRendererState state,
                                      PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(calc.barL0 - calc.barL0Adj, barW0,
                calc.barLength + calc.barLengthAdj, state.getBarWidth());
    } else {
        return new Rectangle2D.Double(barW0, calc.barL0 - calc.barL0Adj,
                state.getBarWidth(), calc.barLength + calc.barLengthAdj);
    }
}