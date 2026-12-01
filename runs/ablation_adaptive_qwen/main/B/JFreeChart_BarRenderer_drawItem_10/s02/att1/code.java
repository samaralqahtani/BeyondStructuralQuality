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

    // Calculate bar dimensions with minimum length adjustment
    BarDimensionCalculation dimCalc = calculateBarDimensions(
        value, transL0, transL1, rangeAxis, orientation);
    
    // Create bar rectangle
    Rectangle2D bar = createBarRectangle(barW0, dimCalc, state, orientation);

    // Draw bar shadow and main bar
    RectangleEdge barBase = dimCalc.barBase;
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, row, column, bar, barBase, true);
    }
    this.barPainter.paintBar(g2, this, row, column, bar, barBase);

    // Draw item label if needed
    drawItemLabelIfRequired(g2, dataset, row, column, plot, value, bar);

    // Update crosshair and entity collection
    updateCrosshairAndEntities(state, plot, dataset, row, column, value, 
                               barW0, dimCalc.barL0, orientation, bar);
}

private BarDimensionCalculation calculateBarDimensions(double value,
                                                      double transL0,
                                                      double transL1,
                                                      ValueAxis rangeAxis,
                                                      PlotOrientation orientation) {
    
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

private Rectangle2D createBarRectangle(double barW0,
                                      BarDimensionCalculation dimCalc,
                                      CategoryItemRendererState state,
                                      PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(dimCalc.barL0 - dimCalc.barL0Adj, barW0,
                dimCalc.barLength + dimCalc.barLengthAdj, state.getBarWidth());
    } else {
        return new Rectangle2D.Double(barW0, dimCalc.barL0 - dimCalc.barL0Adj,
                state.getBarWidth(), dimCalc.barLength + dimCalc.barLengthAdj);
    }
}

private void drawItemLabelIfRequired(Graphics2D g2,
                                   CategoryDataset dataset,
                                   int row,
                                   int column,
                                   CategoryPlot plot,
                                   double value,
                                   Rectangle2D bar) {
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