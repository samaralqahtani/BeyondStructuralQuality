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

    // Calculate bar dimensions with minimum length adjustment
    BarDimensionCalculation dimCalc = calculateBarDimensions(
        transL0, transL1, value, rangeAxis, orientation);
    
    // Create the bar rectangle
    Rectangle2D bar = createBarRectangle(barW0, dimCalc, state, orientation);

    // Draw the bar
    drawBar(g2, row, column, bar, dimCalc.barBase);

    // Draw item label if needed
    drawItemLabelIfRequired(g2, dataset, row, column, plot, value, bar);

    // Update crosshair values
    updateCrosshairValues(state.getCrosshairState(),
            dataset.getRowKey(row), dataset.getColumnKey(column), value,
            plot.indexOf(dataset), barW0, dimCalc.barL0, orientation);

    // Add item entity if collecting entities
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private BarDimensionCalculation calculateBarDimensions(
        double transL0, double transL1, double value, 
        ValueAxis rangeAxis, PlotOrientation orientation) {
    
    boolean positive = (value >= this.base);
    boolean inverted = rangeAxis.isInverted();
    double barL0 = Math.min(transL0, transL1);
    double barLength = Math.abs(transL1 - transL0);
    
    // Adjust for minimum bar length
    double barLengthAdj = calculateLengthAdjustment(barLength);
    double barL0Adj = calculateL0Adjustment(positive, inverted, barLengthAdj, orientation);
    RectangleEdge barBase = determineBarBase(positive, inverted, orientation);
    
    return new BarDimensionCalculation(barL0, barL0Adj, barLength, barLengthAdj, barBase);
}

private double calculateLengthAdjustment(double barLength) {
    double adjustment = 0.0;
    if (barLength > 0.0 && barLength < getMinimumBarLength()) {
        adjustment = getMinimumBarLength() - barLength;
    }
    return adjustment;
}

private double calculateL0Adjustment(boolean positive, boolean inverted, 
                                   double barLengthAdj, PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        if (positive && inverted || !positive && !inverted) {
            return barLengthAdj;
        }
    } else {
        if (positive && !inverted || !positive && inverted) {
            return barLengthAdj;
        }
    }
    return 0.0;
}

private RectangleEdge determineBarBase(boolean positive, boolean inverted, 
                                     PlotOrientation orientation) {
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

private Rectangle2D createBarRectangle(double barW0, BarDimensionCalculation dimCalc,
                                     CategoryItemRendererState state, 
                                     PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
            dimCalc.barL0 - dimCalc.barL0Adj, barW0,
            dimCalc.barLength + dimCalc.barLengthAdj, state.getBarWidth());
    } else {
        return new Rectangle2D.Double(
            barW0, dimCalc.barL0 - dimCalc.barL0Adj,
            state.getBarWidth(), dimCalc.barLength + dimCalc.barLengthAdj);
    }
}

private void drawBar(Graphics2D g2, int row, int column, Rectangle2D bar, 
                    RectangleEdge barBase) {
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