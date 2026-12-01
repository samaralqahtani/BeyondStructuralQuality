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
    
    // Calculate bar coordinates
    PlotOrientation orientation = plot.getOrientation();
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
    BarDimensionCalculation calc = calculateBarDimensions(value, transL0, transL1, orientation, rangeAxis);
    
    // Create bar rectangle
    Rectangle2D bar = createBarRectangle(orientation, barW0, calc, state.getBarWidth());

    // Draw bar
    drawBarComponents(g2, plot, row, column, bar, calc.barBase, dataset, value);

    // Update crosshair and entities
    updateCrosshairAndEntities(state, plot, dataset, row, column, value, barW0, calc.barL0, orientation, bar);
}

private BarDimensionCalculation calculateBarDimensions(double value, 
                                                       double transL0, 
                                                       double transL1, 
                                                       PlotOrientation orientation, 
                                                       ValueAxis rangeAxis) {
    boolean positive = (value >= this.base);
    boolean inverted = rangeAxis.isInverted();
    double barL0 = Math.min(transL0, transL1);
    double barLength = Math.abs(transL1 - transL0);
    
    double barLengthAdj = 0.0;
    if (barLength > 0.0 && barLength < getMinimumBarLength()) {
        barLengthAdj = getMinimumBarLength() - barLength;
    }
    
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
    
    return new BarDimensionCalculation(barL0, barL0Adj, barLength, barLengthAdj, barBase);
}

private Rectangle2D createBarRectangle(PlotOrientation orientation, 
                                      double barW0, 
                                      BarDimensionCalculation calc,
                                      double barWidth) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(calc.barL0 - calc.barL0Adj, barW0,
                calc.barLength + calc.barLengthAdj, barWidth);
    } else {
        return new Rectangle2D.Double(barW0, calc.barL0 - calc.barL0Adj,
                barWidth, calc.barLength + calc.barLengthAdj);
    }
}

private void drawBarComponents(Graphics2D g2, 
                              CategoryPlot plot, 
                              int row, 
                              int column, 
                              Rectangle2D bar, 
                              RectangleEdge barBase, 
                              CategoryDataset dataset, 
                              double value) {
    // Draw shadow if visible
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, row, column, bar, barBase, true);
    }
    
    // Draw main bar
    this.barPainter.paintBar(g2, this, row, column, bar, barBase);

    // Draw label if needed
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }
}

private void updateCrosshairAndEntities(CategoryItemRendererState state,
                                       CategoryPlot plot,
                                       CategoryDataset dataset,
                                       int row,
                                       int column,
                                       double value,
                                       double barW0,
                                       double barL0,
                                       PlotOrientation orientation,
                                       Rectangle2D bar) {
    // Submit current data point as a crosshair candidate
    int datasetIndex = plot.indexOf(dataset);
    updateCrosshairValues(state.getCrosshairState(),
            dataset.getRowKey(row), dataset.getColumnKey(column), value,
            datasetIndex, barW0, barL0, orientation);

    // Add item entity if information is being collected
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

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