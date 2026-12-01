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
    
    // Calculate bar position and dimensions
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
    BarDimensionAdjustment adjustment = calculateBarDimensions(
        transL0, transL1, value, orientation, rangeAxis.isInverted());
    
    // Create and draw the bar
    Rectangle2D bar = createBarRectangle(barW0, adjustment, state, orientation);
    
    RectangleEdge barBase = adjustment.barBase;
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, row, column, bar, barBase, true);
    }
    this.barPainter.paintBar(g2, this, row, column, bar, barBase);

    // Draw item label if needed
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }

    // Update crosshair values
    int datasetIndex = plot.indexOf(dataset);
    updateCrosshairValues(state.getCrosshairState(),
            dataset.getRowKey(row), dataset.getColumnKey(column), value,
            datasetIndex, barW0, adjustment.barL0, orientation);

    // Add entity if collecting
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private BarDimensionAdjustment calculateBarDimensions(double transL0, 
                                                      double transL1, 
                                                      double value,
                                                      PlotOrientation orientation, 
                                                      boolean inverted) {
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
    
    return new BarDimensionAdjustment(barL0, barL0Adj, barLength, barLengthAdj, barBase);
}

private Rectangle2D createBarRectangle(double barW0, 
                                       BarDimensionAdjustment adjustment,
                                       CategoryItemRendererState state,
                                       PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
            adjustment.barL0 - adjustment.barL0Adj, 
            barW0,
            adjustment.barLength + adjustment.barLengthAdj, 
            state.getBarWidth()
        );
    } else {
        return new Rectangle2D.Double(
            barW0, 
            adjustment.barL0 - adjustment.barL0Adj,
            state.getBarWidth(), 
            adjustment.barLength + adjustment.barLengthAdj
        );
    }
}

// Helper class to encapsulate bar dimension calculations
private static class BarDimensionAdjustment {
    final double barL0;
    final double barL0Adj;
    final double barLength;
    final double barLengthAdj;
    final RectangleEdge barBase;
    
    BarDimensionAdjustment(double barL0, double barL0Adj, double barLength, 
                          double barLengthAdj, RectangleEdge barBase) {
        this.barL0 = barL0;
        this.barL0Adj = barL0Adj;
        this.barLength = barLength;
        this.barLengthAdj = barLengthAdj;
        this.barBase = barBase;
    }
}