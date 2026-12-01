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

    // Calculate bar dimensions
    BarDimension barDim = calculateBarDimensions(value, transL0, transL1);
    RectangleEdge barBase = calculateBarBase(orientation, barDim.positive, rangeAxis.isInverted());
    
    // Create and draw the bar
    Rectangle2D bar = createBarRectangle(orientation, barW0, barDim, state.getBarWidth());
    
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
            datasetIndex, barW0, barDim.barL0, orientation);

    // Add entity if collecting
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private BarDimension calculateBarDimensions(double value, 
                                           double transL0, 
                                           double transL1) {
    boolean positive = (value >= this.base);
    double barL0 = Math.min(transL0, transL1);
    double barLength = Math.abs(transL1 - transL0);
    double barLengthAdj = 0.0;
    double barL0Adj = 0.0;
    
    if (barLength > 0.0 && barLength < getMinimumBarLength()) {
        barLengthAdj = getMinimumBarLength() - barLength;
    }
    
    return new BarDimension(barL0, barLength, barLengthAdj, barL0Adj, positive);
}

private Rectangle2D createBarRectangle(PlotOrientation orientation, 
                                     double barW0, 
                                     BarDimension barDim,
                                     double barWidth) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        double barL0Adj = (barDim.barLengthAdj > 0.0) ? barDim.barLengthAdj : 0.0;
        return new Rectangle2D.Double(barDim.barL0 - barL0Adj, barW0,
                barDim.barLength + barDim.barLengthAdj, barWidth);
    } else {
        double barL0Adj = (barDim.barLengthAdj > 0.0) ? barDim.barLengthAdj : 0.0;
        return new Rectangle2D.Double(barW0, barDim.barL0 - barL0Adj,
                barWidth, barDim.barLength + barDim.barLengthAdj);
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
    private final double barL0Adj;
    private final boolean positive;
    
    public BarDimension(double barL0, double barLength, double barLengthAdj, double barL0Adj, boolean positive) {
        this.barL0 = barL0;
        this.barLength = barLength;
        this.barLengthAdj = barLengthAdj;
        this.barL0Adj = barL0Adj;
        this.positive = positive;
    }
}