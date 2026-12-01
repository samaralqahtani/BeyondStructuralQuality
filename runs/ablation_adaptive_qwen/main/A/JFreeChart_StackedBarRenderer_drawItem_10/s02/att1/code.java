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

    if (!shouldDrawItem(row, dataset, column)) {
        return;
    }

    double value = getValue(dataset, row, column);
    double total = calculateTotalIfNeeded(dataset, column, state);
    if (this.renderAsPercentages) {
        value = value / total;
    }

    BarCalculationContext context = createBarCalculationContext(
        plot, domainAxis, dataArea, state, row, column, dataset, total);
    
    drawItemForPass(g2, state, dataArea, plot, rangeAxis, dataset, 
                   row, column, pass, value, context);
}

private boolean shouldDrawItem(int row, CategoryDataset dataset, int column) {
    if (!isSeriesVisible(row)) {
        return false;
    }
    
    Number dataValue = dataset.getValue(row, column);
    return dataValue != null;
}

private double getValue(CategoryDataset dataset, int row, int column) {
    Number dataValue = dataset.getValue(row, column);
    return dataValue != null ? dataValue.doubleValue() : 0.0;
}

private double calculateTotalIfNeeded(CategoryDataset dataset, int column, 
                                     CategoryItemRendererState state) {
    if (this.renderAsPercentages) {
        return DataUtilities.calculateColumnTotal(dataset, column,
                state.getVisibleSeriesArray());
    }
    return 0.0;
}

private BarCalculationContext createBarCalculationContext(
        CategoryPlot plot, CategoryAxis domainAxis, Rectangle2D dataArea,
        CategoryItemRendererState state, int row, int column,
        CategoryDataset dataset, double total) {
    
    PlotOrientation orientation = plot.getOrientation();
    double barW0 = calculateBarW0(domainAxis, column, dataArea, state);
    
    BaseValues baseValues = calculateBaseValues(row, column, dataset, total);
    
    return new BarCalculationContext(orientation, barW0, baseValues.positiveBase, 
                                    baseValues.negativeBase);
}

private double calculateBarW0(CategoryAxis domainAxis, int column, 
                             Rectangle2D dataArea, CategoryItemRendererState state) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
}

private BaseValues calculateBaseValues(int row, int column, 
                                      CategoryDataset dataset, double total) {
    double positiveBase = getBase();
    double negativeBase = positiveBase;

    for (int i = 0; i < row; i++) {
        Number v = dataset.getValue(i, column);
        if (v != null && isSeriesVisible(i)) {
            double d = v.doubleValue();
            if (this.renderAsPercentages) {
                d = d / total;
            }
            if (d > 0) {
                positiveBase += d;
            } else {
                negativeBase += d;
            }
        }
    }
    
    return new BaseValues(positiveBase, negativeBase);
}

private void drawItemForPass(Graphics2D g2, CategoryItemRendererState state,
                           Rectangle2D dataArea, CategoryPlot plot,
                           ValueAxis rangeAxis, CategoryDataset dataset,
                           int row, int column, int pass, double value,
                           BarCalculationContext context) {
    
    switch (pass) {
        case 0:
            handlePass0(g2, state, dataArea, plot, rangeAxis, row, column, 
                       value, context);
            break;
        case 1:
            handlePass1(g2, state, dataArea, plot, rangeAxis, dataset, row, 
                       column, value, context);
            break;
        case 2:
            handlePass2(g2, dataset, row, column, plot, value, context);
            break;
    }
}

private void handlePass0(Graphics2D g2, CategoryItemRendererState state,
                        Rectangle2D dataArea, CategoryPlot plot,
                        ValueAxis rangeAxis, int row, int column, double value,
                        BarCalculationContext context) {
    if (getShadowsVisible()) {
        BarCoordinates coordinates = calculateBarCoordinates(dataArea, plot, 
                                                           rangeAxis, row, 
                                                           value, context);
        Rectangle2D bar = coordinates.bar;
        RectangleEdge barBase = coordinates.barBase;
        
        boolean pegToBase = (value > 0.0 && (context.positiveBase == getBase()))
                || (value <= 0.0 && (context.negativeBase == getBase()));
                
        getBarPainter().paintBarShadow(g2, this, row, column, bar, barBase, 
                                       pegToBase);
    }
}

private void handlePass1(Graphics2D g2, CategoryItemRendererState state,
                        Rectangle2D dataArea, CategoryPlot plot,
                        ValueAxis rangeAxis, CategoryDataset dataset,
                        int row, int column, double value,
                        BarCalculationContext context) {
    BarCoordinates coordinates = calculateBarCoordinates(dataArea, plot, 
                                                       rangeAxis, row, 
                                                       value, context);
    Rectangle2D bar = coordinates.bar;
    RectangleEdge barBase = coordinates.barBase;
    
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private void handlePass2(Graphics2D g2, CategoryDataset dataset, int row, 
                        int column, CategoryPlot plot, double value,
                        BarCalculationContext context) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        BarCoordinates coordinates = calculateBarCoordinates(
            new Rectangle2D.Double(), plot, null, row, value, context);
        drawItemLabel(g2, dataset, row, column, plot, generator, 
                     coordinates.bar, (value < 0.0));
    }
}

private BarCoordinates calculateBarCoordinates(Rectangle2D dataArea, 
                                              CategoryPlot plot,
                                              ValueAxis rangeAxis, int row,
                                              double value,
                                              BarCalculationContext context) {
    boolean positive = (value > 0.0);
    boolean inverted = rangeAxis != null ? rangeAxis.isInverted() : false;
    
    RectangleEdge barBase = determineBarBase(context.orientation, 
                                             positive, inverted);
    
    RectangleEdge location = plot != null ? plot.getRangeAxisEdge() : null;
    double[] barEndpoints = calculateBarEndpoints(rangeAxis, dataArea, 
                                                  location, value, 
                                                  context.positiveBase, 
                                                  context.negativeBase, 
                                                  positive);
    double barL0 = barEndpoints[0];
    double barLength = barEndpoints[1];
    
    Rectangle2D bar = createBarRectangle(context.orientation, barL0, 
                                       context.barW0, barLength, 
                                       getStateBarWidth());
    
    return new BarCoordinates(bar, barBase);
}

private RectangleEdge determineBarBase(PlotOrientation orientation, 
                                      boolean positive, boolean inverted) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted || !positive && !inverted) 
               ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (positive && !inverted || !positive && inverted) 
               ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private double[] calculateBarEndpoints(ValueAxis rangeAxis, Rectangle2D dataArea,
                                     RectangleEdge location, double value,
                                     double positiveBase, double negativeBase,
                                     boolean positive) {
    double translatedBase;
    double translatedValue;
    
    if (positive) {
        translatedBase = rangeAxis.valueToJava2D(positiveBase, dataArea, location);
        translatedValue = rangeAxis.valueToJava2D(positiveBase + value, dataArea, location);
    } else {
        translatedBase = rangeAxis.valueToJava2D(negativeBase, dataArea, location);
        translatedValue = rangeAxis.valueToJava2D(negativeBase + value, dataArea, location);
    }
    
    double barL0 = Math.min(translatedBase, translatedValue);
    double barLength = Math.max(Math.abs(translatedValue - translatedBase),
                               getMinimumBarLength());
                               
    return new double[]{barL0, barLength};
}

private Rectangle2D createBarRectangle(PlotOrientation orientation, 
                                     double barL0, double barW0, 
                                     double barLength, double barWidth) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0, barW0, barLength, barWidth);
    } else {
        return new Rectangle2D.Double(barW0, barL0, barWidth, barLength);
    }
}

private double getStateBarWidth() {
    // This would need access to the state object
    return 0; // Placeholder - actual implementation depends on state access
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

private static class BarCalculationContext {
    final PlotOrientation orientation;
    final double barW0;
    final double positiveBase;
    final double negativeBase;
    
    BarCalculationContext(PlotOrientation orientation, double barW0, 
                         double positiveBase, double negativeBase) {
        this.orientation = orientation;
        this.barW0 = barW0;
        this.positiveBase = positiveBase;
        this.negativeBase = negativeBase;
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