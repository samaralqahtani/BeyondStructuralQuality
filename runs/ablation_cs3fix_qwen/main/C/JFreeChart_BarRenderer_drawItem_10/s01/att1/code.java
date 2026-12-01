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
    BarDimensions barDimensions = calculateBarDimensions(
        orientation, value, transL0, transL1, rangeAxis.isInverted());
    
    // Create the bar rectangle
    Rectangle2D bar = createBarRectangle(orientation, barW0, 
        barDimensions.barL0, barDimensions.barL0Adj, 
        barDimensions.barLength, barDimensions.barLengthAdj, state);

    // Draw the bar
    drawBar(g2, row, column, bar, barDimensions.barBase, value);

    // Handle labels
    handleItemLabels(g2, dataset, row, column, plot, bar, value);

    // Update crosshair values
    updateCrosshair(point, dataset, row, column, plot, value, 
        barW0, barDimensions.barL0, orientation, state);

    // Add entity collection
    handleEntityCollection(state, dataset, row, column, bar);
}

private BarDimensions calculateBarDimensions(PlotOrientation orientation, 
                                           double value, 
                                           double transL0, 
                                           double transL1, 
                                           boolean inverted) {
    BarDimensions dims = new BarDimensions();
    
    dims.barL0 = Math.min(transL0, transL1);
    double barLength = Math.abs(transL1 - transL0);
    double barLengthAdj = 0.0;
    
    if (barLength > 0.0 && barLength < getMinimumBarLength()) {
        barLengthAdj = getMinimumBarLength() - barLength;
    }
    
    dims.barLength = barLength;
    dims.barLengthAdj = barLengthAdj;
    dims.barL0Adj = 0.0;
    
    boolean positive = (value >= this.base);
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        if (positive && inverted || !positive && !inverted) {
            dims.barL0Adj = barLengthAdj;
            dims.barBase = RectangleEdge.RIGHT;
        } else {
            dims.barBase = RectangleEdge.LEFT;
        }
    } else {
        if (positive && !inverted || !positive && inverted) {
            dims.barL0Adj = barLengthAdj;
            dims.barBase = RectangleEdge.BOTTOM;
        } else {
            dims.barBase = RectangleEdge.TOP;
        }
    }
    
    return dims;
}

private Rectangle2D createBarRectangle(PlotOrientation orientation,
                                      double barW0,
                                      double barL0,
                                      double barL0Adj,
                                      double barLength,
                                      double barLengthAdj,
                                      CategoryItemRendererState state) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0 - barL0Adj, barW0,
                barLength + barLengthAdj, state.getBarWidth());
    } else {
        return new Rectangle2D.Double(barW0, barL0 - barL0Adj,
                state.getBarWidth(), barLength + barLengthAdj);
    }
}

private void drawBar(Graphics2D g2, int row, int column, 
                    Rectangle2D bar, RectangleEdge barBase, double value) {
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, row, column, bar, barBase, true);
    }
    this.barPainter.paintBar(g2, this, row, column, bar, barBase);
}

private void handleItemLabels(Graphics2D g2, CategoryDataset dataset, 
                             int row, int column, CategoryPlot plot,
                             Rectangle2D bar, double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }
}

private void updateCrosshair(Point2D point, CategoryDataset dataset,
                            int row, int column, CategoryPlot plot,
                            double value, double barW0, double barL0,
                            PlotOrientation orientation,
                            CategoryItemRendererState state) {
    int datasetIndex = plot.indexOf(dataset);
    updateCrosshairValues(state.getCrosshairState(),
            dataset.getRowKey(row), dataset.getColumnKey(column), value,
            datasetIndex, barW0, barL0, orientation);
}

private void handleEntityCollection(CategoryItemRendererState state,
                                   CategoryDataset dataset,
                                   int row, int column,
                                   Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private static class BarDimensions {
    double barL0;
    double barLength;
    double barLengthAdj;
    double barL0Adj;
    RectangleEdge barBase;
}