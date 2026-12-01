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

    // Check if row is visible
    int visibleRow = state.getVisibleSeriesIndex(row);
    if (visibleRow < 0) {
        return;
    }

    // Check for null values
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
    BarDimensionCalculation barDim = calculateBarDimensions(
        transL0, transL1, value, orientation, rangeAxis.isInverted());
    
    // Create the bar rectangle
    Rectangle2D bar = createBarRectangle(barW0, barDim, state, orientation);

    // Draw the bar
    drawBar(g2, row, column, bar, barDim.barBase, plot);

    // Draw item label if needed
    drawItemLabelIfRequired(g2, dataset, row, column, plot, value, bar);

    // Update crosshair values
    updateCrosshairValues(state.getCrosshairState(),
            dataset.getRowKey(row), dataset.getColumnKey(column), value,
            plot.indexOf(dataset), barW0, barDim.barL0, orientation);

    // Add entity if collecting
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private BarDimensionCalculation calculateBarDimensions(
        double transL0, double transL1, double value, 
        PlotOrientation orientation, boolean inverted) {
    
    double barL0 = Math.min(transL0, transL1);
    double barLength = Math.abs(transL1 - transL0);
    double barLengthAdj = 0.0;
    
    if (barLength > 0.0 && barLength < getMinimumBarLength()) {
        barLengthAdj = getMinimumBarLength() - barLength;
    }
    
    double barL0Adj = 0.0;
    RectangleEdge barBase;
    boolean positive = (value >= this.base);
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        if (positive && inverted || !positive && !inverted) {
            barL0Adj = barLengthAdj;
            barBase = RectangleEdge.RIGHT;
        } else {
            barBase = RectangleEdge.LEFT;
        }
    } else {
        if (positive && !inverted || !positive && inverted) {
            barL0Adj = barLengthAdj;
            barBase = RectangleEdge.BOTTOM;
        } else {
            barBase = RectangleEdge.TOP;
        }
    }
    
    return new BarDimensionCalculation(barL0, barL0Adj, barLength, barLengthAdj, barBase);
}

private Rectangle2D createBarRectangle(double barW0, BarDimensionCalculation barDim,
                                      CategoryItemRendererState state, 
                                      PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
            barDim.barL0 - barDim.barL0Adj, barW0,
            barDim.barLength + barDim.barLengthAdj, state.getBarWidth());
    } else {
        return new Rectangle2D.Double(
            barW0, barDim.barL0 - barDim.barL0Adj,
            state.getBarWidth(), barDim.barLength + barDim.barLengthAdj);
    }
}

private void drawBar(Graphics2D g2, int row, int column, Rectangle2D bar, 
                    RectangleEdge barBase, CategoryPlot plot) {
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, row, column, bar, barBase, true);
    }
    this.barPainter.paintBar(g2, this, row, column, bar, barBase);
}

private void drawItemLabelIfRequired(Graphics2D g2, CategoryDataset dataset,
                                   int row, int column, CategoryPlot plot,
                                   double value, Rectangle2D bar) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }
}

// Helper class to encapsulate bar dimension calculations
private static class BarDimensionCalculation {
    final double barL0;
    final double barL0Adj;
    final double barLength;
    final double barLengthAdj;
    final RectangleEdge barBase;
    
    BarDimensionCalculation(double barL0, double barL0Adj, double barLength, 
                           double barLengthAdj, RectangleEdge barBase) {
        this.barL0 = barL0;
        this.barL0Adj = barL0Adj;
        this.barLength = barLength;
        this.barLengthAdj = barLengthAdj;
        this.barBase = barBase;
    }
}