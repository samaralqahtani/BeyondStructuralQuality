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

    // Check early exit conditions
    if (!shouldDrawItem(state, dataset, row)) {
        return;
    }

    // Get required values
    final double value = dataset.getValue(row, column).doubleValue();
    PlotOrientation orientation = plot.getOrientation();
    
    // Calculate bar dimensions
    double barW0 = calculateBarW0(plot, orientation, dataArea, domainAxis, state, state.getVisibleSeriesIndex(row), column);
    double[] barL0L1 = calculateBarL0L1(value);
    
    if (barL0L1 == null) {
        return; // the bar is not visible
    }

    // Transform coordinates
    RectangleEdge edge = plot.getRangeAxisEdge();
    double transL0 = rangeAxis.valueToJava2D(barL0L1[0], dataArea, edge);
    double transL1 = rangeAxis.valueToJava2D(barL0L1[1], dataArea, edge);

    // Calculate adjusted bar dimensions
    BarDimensionCalculationResult dimensionResult = calculateBarDimensions(
        value, orientation, rangeAxis, transL0, transL1);
    
    // Draw the bar
    Rectangle2D bar = createBarRectangle(orientation, barW0, 
        dimensionResult.barL0, dimensionResult.barLength, 
        dimensionResult.barLengthAdj, state.getBarWidth());
    
    drawBar(g2, row, column, bar, dimensionResult.barBase);
    
    // Handle labels
    handleItemLabels(g2, dataset, row, column, plot, value, bar);
    
    // Update crosshairs
    updateCrosshairValues(state.getCrosshairState(),
        dataset.getRowKey(row), dataset.getColumnKey(column), value,
        plot.indexOf(dataset), barW0, dimensionResult.barL0, orientation);

    // Add entity collection
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private boolean shouldDrawItem(CategoryItemRendererState state, 
                               CategoryDataset dataset, int row) {
    int visibleRow = state.getVisibleSeriesIndex(row);
    if (visibleRow < 0) {
        return false;
    }
    
    Number dataValue = dataset.getValue(row, column);
    return dataValue != null;
}

private static class BarDimensionCalculationResult {
    final double barL0;
    final double barLength;
    final double barLengthAdj;
    final RectangleEdge barBase;
    
    BarDimensionCalculationResult(double barL0, double barLength, 
                                 double barLengthAdj, RectangleEdge barBase) {
        this.barL0 = barL0;
        this.barLength = barLength;
        this.barLengthAdj = barLengthAdj;
        this.barBase = barBase;
    }
}

private BarDimensionCalculationResult calculateBarDimensions(
        double value, PlotOrientation orientation, ValueAxis rangeAxis,
        double transL0, double transL1) {
    
    boolean positive = (value >= this.base);
    boolean inverted = rangeAxis.isInverted();
    double barL0 = Math.min(transL0, transL1);
    double barLength = Math.abs(transL1 - transL0);
    double barLengthAdj = calculateBarLengthAdjustment(barLength);
    double barL0Adj = 0.0;
    RectangleEdge barBase;
    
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
    
    return new BarDimensionCalculationResult(barL0 - barL0Adj, barLength, barLengthAdj, barBase);
}

private double calculateBarLengthAdjustment(double barLength) {
    double barLengthAdj = 0.0;
    if (barLength > 0.0 && barLength < getMinimumBarLength()) {
        barLengthAdj = getMinimumBarLength() - barLength;
    }
    return barLengthAdj;
}

private Rectangle2D createBarRectangle(PlotOrientation orientation,
                                      double barW0, double barL0,
                                      double barLength, double barLengthAdj,
                                      double barWidth) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0, barW0, barLength + barLengthAdj, barWidth);
    } else {
        return new Rectangle2D.Double(barW0, barL0, barWidth, barLength + barLengthAdj);
    }
}

private void drawBar(Graphics2D g2, int row, int column, Rectangle2D bar, 
                    RectangleEdge barBase) {
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, row, column, bar, barBase, true);
    }
    this.barPainter.paintBar(g2, this, row, column, bar, barBase);
}

private void handleItemLabels(Graphics2D g2, CategoryDataset dataset,
                             int row, int column, CategoryPlot plot,
                             double value, Rectangle2D bar) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }
}