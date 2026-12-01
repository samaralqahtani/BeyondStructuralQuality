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

    if (!isSeriesVisible(row) || isDataValueNull(dataset, row, column)) {
        return;
    }

    double value = dataset.getValue(row, column).doubleValue();
    double total = calculateTotalIfPercentage(dataset, column, state, value);
    value = adjustValueForPercentage(value, total);

    PlotOrientation orientation = plot.getOrientation();
    double barW0 = calculateBarW0(domainAxis, column, dataArea, state);
    
    BaseValues baseValues = calculateBaseValues(dataset, column, row, state, total);
    
    BarBaseAndEdges barInfo = calculateBarBaseAndEdges(orientation, rangeAxis, 
        plot, value, baseValues.positiveBase, baseValues.negativeBase);

    BarRectangle barRect = createBarRectangle(orientation, barW0, barInfo, 
        rangeAxis, dataArea, plot, state, value);

    renderBarBasedOnPass(g2, state, dataset, row, column, pass, barRect.bar, 
        barInfo.barBase, baseValues, value);
}

private boolean isDataValueNull(CategoryDataset dataset, int row, int column) {
    return dataset.getValue(row, column) == null;
}

private double calculateTotalIfPercentage(CategoryDataset dataset, int column, 
                                       CategoryItemRendererState state, double value) {
    if (this.renderAsPercentages) {
        return DataUtilities.calculateColumnTotal(dataset, column, state.getVisibleSeriesArray());
    }
    return 0.0;
}

private double adjustValueForPercentage(double value, double total) {
    if (this.renderAsPercentages) {
        return value / total;
    }
    return value;
}

private double calculateBarW0(CategoryAxis domainAxis, int column, 
                           Rectangle2D dataArea, CategoryItemRendererState state) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, 
                                      plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
}

private BaseValues calculateBaseValues(CategoryDataset dataset, int column, 
                                     int currentRow, CategoryItemRendererState state, 
                                     double total) {
    double positiveBase = getBase();
    double negativeBase = positiveBase;

    for (int i = 0; i < currentRow; i++) {
        if (!isSeriesVisible(i)) continue;
        
        Number v = dataset.getValue(i, column);
        if (v == null) continue;

        double d = adjustValueForPercentage(v.doubleValue(), total);
        if (d > 0) {
            positiveBase += d;
        } else {
            negativeBase += d;
        }
    }
    
    return new BaseValues(positiveBase, negativeBase);
}

private BarBaseAndEdges calculateBarBaseAndEdges(PlotOrientation orientation, 
                                               ValueAxis rangeAxis, CategoryPlot plot,
                                               double value, double positiveBase, 
                                               double negativeBase) {
    boolean positive = (value > 0.0);
    boolean inverted = rangeAxis.isInverted();
    RectangleEdge barBase = determineBarBase(orientation, positive, inverted);
    RectangleEdge location = plot.getRangeAxisEdge();
    
    double translatedBase, translatedValue;
    if (positive) {
        translatedBase = rangeAxis.valueToJava2D(positiveBase, dataArea, location);
        translatedValue = rangeAxis.valueToJava2D(positiveBase + value, dataArea, location);
    } else {
        translatedBase = rangeAxis.valueToJava2D(negativeBase, dataArea, location);
        translatedValue = rangeAxis.valueToJava2D(negativeBase + value, dataArea, location);
    }
    
    return new BarBaseAndEdges(barBase, translatedBase, translatedValue, location);
}

private RectangleEdge determineBarBase(PlotOrientation orientation, 
                                     boolean positive, boolean inverted) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted || !positive && !inverted) ? 
               RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (positive && !inverted || !positive && inverted) ? 
               RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private BarRectangle createBarRectangle(PlotOrientation orientation, double barW0,
                                      BarBaseAndEdges barInfo, ValueAxis rangeAxis,
                                      Rectangle2D dataArea, CategoryPlot plot,
                                      CategoryItemRendererState state, double value) {
    double barL0 = Math.min(barInfo.translatedBase, barInfo.translatedValue);
    double barLength = Math.max(Math.abs(barInfo.translatedValue - barInfo.translatedBase),
                               getMinimumBarLength());
                               
    Rectangle2D bar;
    if (orientation == PlotOrientation.HORIZONTAL) {
        bar = new Rectangle2D.Double(barL0, barW0, barLength, state.getBarWidth());
    } else {
        bar = new Rectangle2D.Double(barW0, barL0, state.getBarWidth(), barLength);
    }
    
    return new BarRectangle(bar, barL0, barLength);
}

private void renderBarBasedOnPass(Graphics2D g2, CategoryItemRendererState state,
                                CategoryDataset dataset, int row, int column,
                                int pass, Rectangle2D bar, RectangleEdge barBase,
                                BaseValues baseValues, double value) {
    boolean positive = (value > 0.0);
    
    switch (pass) {
        case 0:
            renderBarShadow(g2, state, row, column, bar, barBase, baseValues, positive);
            break;
        case 1:
            renderBarMain(g2, state, dataset, row, column, bar, barBase);
            break;
        case 2:
            renderBarLabels(g2, state, dataset, row, column, bar, value);
            break;
    }
}

private void renderBarShadow(Graphics2D g2, CategoryItemRendererState state,
                           int row, int column, Rectangle2D bar, 
                           RectangleEdge barBase, BaseValues baseValues, boolean positive) {
    if (getShadowsVisible()) {
        boolean pegToBase = (positive && (baseValues.positiveBase == getBase()))
                          || (!positive && (baseValues.negativeBase == getBase()));
        getBarPainter().paintBarShadow(g2, this, row, column, bar, barBase, pegToBase);
    }
}

private void renderBarMain(Graphics2D g2, CategoryItemRendererState state,
                         CategoryDataset dataset, int row, int column,
                         Rectangle2D bar, RectangleEdge barBase) {
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);
    
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private void renderBarLabels(Graphics2D g2, CategoryItemRendererState state,
                           CategoryDataset dataset, int row, int column,
                           Rectangle2D bar, double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }
}

// Helper classes to encapsulate related data
private static class BaseValues {
    final double positiveBase;
    final double negativeBase;
    
    BaseValues(double positiveBase, double negativeBase) {
        this.positiveBase = positiveBase;
        this.negativeBase = negativeBase;
    }
}

private static class BarBaseAndEdges {
    final RectangleEdge barBase;
    final double translatedBase;
    final double translatedValue;
    final RectangleEdge location;
    
    BarBaseAndEdges(RectangleEdge barBase, double translatedBase, 
                   double translatedValue, RectangleEdge location) {
        this.barBase = barBase;
        this.translatedBase = translatedBase;
        this.translatedValue = translatedValue;
        this.location = location;
    }
}

private static class BarRectangle {
    final Rectangle2D bar;
    final double barL0;
    final double barLength;
    
    BarRectangle(Rectangle2D bar, double barL0, double barLength) {
        this.bar = bar;
        this.barL0 = barL0;
        this.barLength = barLength;
    }
}