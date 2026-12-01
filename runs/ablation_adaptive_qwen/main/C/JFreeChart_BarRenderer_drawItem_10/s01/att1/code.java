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

    // Transform coordinates
    RectangleEdge edge = plot.getRangeAxisEdge();
    double transL0 = rangeAxis.valueToJava2D(barL0L1[0], dataArea, edge);
    double transL1 = rangeAxis.valueToJava2D(barL0L1[1], dataArea, edge);

    // Calculate adjusted bar dimensions
    BarDimensionCalculation calc = calculateBarDimensions(
        orientation, value, rangeAxis, transL0, transL1);
    
    // Create the bar rectangle
    Rectangle2D bar = createBarRectangle(orientation, barW0, 
        calc.barL0 - calc.barL0Adj, state.getBarWidth(), 
        calc.barLength + calc.barLengthAdj);

    // Draw the bar
    drawBar(g2, bar, row, column, calc.barBase, barW0, calc.barL0);
    
    // Draw item label if needed
    drawItemLabelIfRequired(g2, dataset, row, column, plot, bar, value);
    
    // Update crosshair values
    updateCrosshairValues(state.getCrosshairState(),
            dataset.getRowKey(row), dataset.getColumnKey(column), value,
            plot.indexOf(dataset), barW0, calc.barL0, orientation);

    // Add entity if collecting
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private BarDimensionCalculation calculateBarDimensions(
        PlotOrientation orientation, double value, ValueAxis rangeAxis,
        double transL0, double transL1) {
    
    BarDimensionCalculation calc = new BarDimensionCalculation();
    
    boolean positive = (value >= this.base);
    boolean inverted = rangeAxis.isInverted();
    calc.barL0 = Math.min(transL0, transL1);
    double barLength = Math.abs(transL1 - transL0);
    double barLengthAdj = 0.0;
    
    if (barLength > 0.0 && barLength < getMinimumBarLength()) {
        barLengthAdj = getMinimumBarLength() - barLength;
    }
    double barL0Adj = 0.0;

    if (orientation == PlotOrientation.HORIZONTAL) {
        if (positive && inverted || !positive && !inverted) {
            barL0Adj = barLengthAdj;
            calc.barBase = RectangleEdge.RIGHT;
        } else {
            calc.barBase = RectangleEdge.LEFT;
        }
    } else {
        if (positive && !inverted || !positive && inverted) {
            barL0Adj = barLengthAdj;
            calc.barBase = RectangleEdge.BOTTOM;
        } else {
            calc.barBase = RectangleEdge.TOP;
        }
    }
    
    calc.barLength = barLength;
    calc.barLengthAdj = barLengthAdj;
    calc.barL0Adj = barL0Adj;
    
    return calc;
}

private Rectangle2D createBarRectangle(PlotOrientation orientation,
        double barW0, double barL0Adjusted, double barWidth, 
        double barLengthAdjusted) {
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0Adjusted, barW0,
                barLengthAdjusted, barWidth);
    } else {
        return new Rectangle2D.Double(barW0, barL0Adjusted,
                barWidth, barLengthAdjusted);
    }
}

private void drawBar(Graphics2D g2, Rectangle2D bar, int row, int column,
        RectangleEdge barBase, double barW0, double barL0) {
    
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, row, column, bar, barBase, true);
    }
    this.barPainter.paintBar(g2, this, row, column, bar, barBase);
}

private void drawItemLabelIfRequired(Graphics2D g2, CategoryDataset dataset,
        int row, int column, CategoryPlot plot, Rectangle2D bar, double value) {
    
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }
}

private static class BarDimensionCalculation {
    double barL0;
    double barLength;
    double barLengthAdj;
    double barL0Adj;
    RectangleEdge barBase;
}