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

    // Adjust bar length if necessary
    BarDimension barDim = calculateBarDimensions(orientation, value, transL0, transL1, rangeAxis);
    
    // Create and draw the bar
    Rectangle2D bar = createBarRectangle(orientation, barW0, barDim);
    
    RectangleEdge barBase = calculateBarBase(orientation, barDim.isPositive(), rangeAxis.isInverted());
    
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, row, column, bar, barBase, true);
    }
    this.barPainter.paintBar(g2, this, row, column, bar, barBase);

    // Draw item labels
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }

    // Update crosshair values
    int datasetIndex = plot.indexOf(dataset);
    updateCrosshairValues(state.getCrosshairState(),
            dataset.getRowKey(row), dataset.getColumnKey(column), value,
            datasetIndex, barW0, barDim.getBarL0(), orientation);

    // Add entity if collecting
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private BarDimension calculateBarDimensions(PlotOrientation orientation, 
                                          double value, 
                                          double transL0, 
                                          double transL1, 
                                          ValueAxis rangeAxis) {
    boolean positive = (value >= this.base);
    double barL0 = Math.min(transL0, transL1);
    double barLength = Math.abs(transL1 - transL0);
    double barLengthAdj = 0.0;
    
    if (barLength > 0.0 && barLength < getMinimumBarLength()) {
        barLengthAdj = getMinimumBarLength() - barLength;
    }
    
    return new BarDimension(barL0, barLength, barLengthAdj, positive);
}

private Rectangle2D createBarRectangle(PlotOrientation orientation, 
                                     double barW0, 
                                     BarDimension barDim) {
    double barL0Adj = barDim.shouldAdjustBase() ? barDim.getBarLengthAdj() : 0.0;
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barDim.getBarL0() - barL0Adj, barW0,
                barDim.getBarLength() + barDim.getBarLengthAdj(), getState().getBarWidth());
    } else {
        return new Rectangle2D.Double(barW0, barDim.getBarL0() - barL0Adj,
                getState().getBarWidth(), barDim.getBarLength() + barDim.getBarLengthAdj());
    }
}

private RectangleEdge calculateBarBase(PlotOrientation orientation, 
                                      boolean positive, 
                                      boolean inverted) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        if (positive && inverted || !positive && !inverted) {
            return RectangleEdge.RIGHT;
        } else {
            return RectangleEdge.LEFT;
        }
    } else {
        if (positive && !inverted || !positive && inverted) {
            return RectangleEdge.BOTTOM;
        } else {
            return RectangleEdge.TOP;
        }
    }
}

// Helper class to encapsulate bar dimension calculations
private static class BarDimension {
    private final double barL0;
    private final double barLength;
    private final double barLengthAdj;
    private final boolean positive;
    
    public BarDimension(double barL0, double barLength, double barLengthAdj, boolean positive) {
        this.barL0 = barL0;
        this.barLength = barLength;
        this.barLengthAdj = barLengthAdj;
        this.positive = positive;
    }
    
    public double getBarL0() { return barL0; }
    public double getBarLength() { return barLength; }
    public double getBarLengthAdj() { return barLengthAdj; }
    public boolean isPositive() { return positive; }
    public boolean shouldAdjustBase() { 
        return barLengthAdj > 0.0; 
    }
}