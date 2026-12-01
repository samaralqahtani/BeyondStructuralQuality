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

    if (!shouldDrawItem(state, dataset, row, column)) {
        return;
    }

    double value = dataset.getValue(row, column).doubleValue();
    PlotOrientation orientation = plot.getOrientation();
    
    double barW0 = calculateBarW0(plot, orientation, dataArea, domainAxis, state, 
                                state.getVisibleSeriesIndex(row), column);
    double[] barL0L1 = calculateBarL0L1(value);
    
    if (barL0L1 == null) {
        return;
    }

    RectangleEdge edge = plot.getRangeAxisEdge();
    BarCoordinates barCoords = calculateBarCoordinates(rangeAxis, dataArea, edge, 
                                                       barL0L1, value, barW0, orientation);
    
    drawBar(g2, state, row, column, barCoords, orientation);
    
    handleLabelsAndEntities(g2, state, dataArea, plot, dataset, row, column, 
                           value, barCoords, barW0, orientation);
}

private boolean shouldDrawItem(CategoryItemRendererState state, 
                              CategoryDataset dataset, int row, int column) {
    if (state.getVisibleSeriesIndex(row) < 0) {
        return false;
    }
    
    Number dataValue = dataset.getValue(row, column);
    return dataValue != null;
}

private BarCoordinates calculateBarCoordinates(ValueAxis rangeAxis, 
                                               Rectangle2D dataArea,
                                               RectangleEdge edge,
                                               double[] barL0L1,
                                               double value,
                                               double barW0,
                                               PlotOrientation orientation) {
    double transL0 = rangeAxis.valueToJava2D(barL0L1[0], dataArea, edge);
    double transL1 = rangeAxis.valueToJava2D(barL0L1[1], dataArea, edge);
    
    boolean positive = (value >= this.base);
    boolean inverted = rangeAxis.isInverted();
    double barL0 = Math.min(transL0, transL1);
    double barLength = Math.abs(transL1 - transL0);
    
    double barLengthAdj = adjustBarLength(barLength);
    double barL0Adj = 0.0;
    RectangleEdge barBase = determineBarBase(orientation, positive, inverted);
    
    if (requiresAdjustment(orientation, positive, inverted)) {
        barL0Adj = barLengthAdj;
    }
    
    Rectangle2D bar = createBarRectangle(orientation, barL0, barW0, barL0Adj, 
                                       barLength, barLengthAdj);
    
    return new BarCoordinates(bar, barBase);
}

private double adjustBarLength(double barLength) {
    double adjustment = 0.0;
    if (barLength > 0.0 && barLength < getMinimumBarLength()) {
        adjustment = getMinimumBarLength() - barLength;
    }
    return adjustment;
}

private RectangleEdge determineBarBase(PlotOrientation orientation, 
                                     boolean positive, 
                                     boolean inverted) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted || !positive && !inverted) ? 
               RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (positive && !inverted || !positive && inverted) ? 
               RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private boolean requiresAdjustment(PlotOrientation orientation, 
                                  boolean positive, 
                                  boolean inverted) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted || !positive && !inverted);
    } else {
        return (positive && !inverted || !positive && inverted);
    }
}

private Rectangle2D createBarRectangle(PlotOrientation orientation,
                                       double barL0,
                                       double barW0,
                                       double barL0Adj,
                                       double barLength,
                                       double barLengthAdj) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0 - barL0Adj, barW0,
                barLength + barLengthAdj, state.getBarWidth());
    } else {
        return new Rectangle2D.Double(barW0, barL0 - barL0Adj,
                state.getBarWidth(), barLength + barLengthAdj);
    }
}

private void drawBar(Graphics2D g2, 
                    CategoryItemRendererState state,
                    int row, 
                    int column,
                    BarCoordinates barCoords,
                    PlotOrientation orientation) {
    if (getShadowsVisible()) {
        this.barPainter.paintBarShadow(g2, this, row, column, 
                                     barCoords.bar, barCoords.barBase, true);
    }
    this.barPainter.paintBar(g2, this, row, column, barCoords.bar, barCoords.barBase);
}

private void handleLabelsAndEntities(Graphics2D g2,
                                   CategoryItemRendererState state,
                                   Rectangle2D dataArea,
                                   CategoryPlot plot,
                                   CategoryDataset dataset,
                                   int row,
                                   int column,
                                   double value,
                                   BarCoordinates barCoords,
                                   double barW0,
                                   PlotOrientation orientation) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, 
                     barCoords.bar, (value < 0.0));
    }

    int datasetIndex = plot.indexOf(dataset);
    updateCrosshairValues(state.getCrosshairState(),
            dataset.getRowKey(row), dataset.getColumnKey(column), value,
            datasetIndex, barW0, barCoords.bar.getMinY(), orientation);

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, barCoords.bar);
    }
}

private static class BarCoordinates {
    final Rectangle2D bar;
    final RectangleEdge barBase;
    
    BarCoordinates(Rectangle2D bar, RectangleEdge barBase) {
        this.bar = bar;
        this.barBase = barBase;
    }
}