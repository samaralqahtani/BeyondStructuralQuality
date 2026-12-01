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

    if (!isSeriesVisible(row)) {
        return;
    }

    Number dataValue = dataset.getValue(row, column);
    if (dataValue == null) {
        return;
    }

    double value = dataValue.doubleValue();
    double total = calculateTotalIfPercentage(dataset, column, state);
    if (this.renderAsPercentages) {
        value = value / total;
    }

    PlotOrientation orientation = plot.getOrientation();
    double barW0 = calculateBarW0(domainAxis, column, dataArea, state);
    BaseValues baseValues = calculateBaseValues(dataset, column, row, total, state);
    
    RectangleEdge barBase = determineBarBase(orientation, value, rangeAxis.isInverted());
    RectangleEdge location = plot.getRangeAxisEdge();
    
    BarCoordinates barCoords = calculateBarCoordinates(
        rangeAxis, dataArea, location, baseValues, value, barW0, orientation, state);
    
    Rectangle2D bar = createBarRectangle(barCoords, orientation, state);
    
    handlePass(g2, state, dataset, row, column, pass, bar, barBase, baseValues, value);
}

private double calculateTotalIfPercentage(CategoryDataset dataset, int column, 
                                          CategoryItemRendererState state) {
    if (this.renderAsPercentages) {
        return DataUtilities.calculateColumnTotal(dataset, column, 
                                                  state.getVisibleSeriesArray());
    }
    return 0.0;
}

private double calculateBarW0(CategoryAxis domainAxis, int column, 
                              Rectangle2D dataArea, CategoryItemRendererState state) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, 
                                        plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
}

private BaseValues calculateBaseValues(CategoryDataset dataset, int column, int row,
                                       double total, CategoryItemRendererState state) {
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

private RectangleEdge determineBarBase(PlotOrientation orientation, double value, 
                                       boolean inverted) {
    boolean positive = (value > 0.0);
    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted || !positive && !inverted) ? 
               RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (positive && !inverted || !positive && inverted) ? 
               RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private BarCoordinates calculateBarCoordinates(ValueAxis rangeAxis, Rectangle2D dataArea,
                                               RectangleEdge location, BaseValues baseValues,
                                               double value, double barW0, 
                                               PlotOrientation orientation,
                                               CategoryItemRendererState state) {
    boolean positive = (value > 0.0);
    double translatedBase, translatedValue;
    
    if (positive) {
        translatedBase = rangeAxis.valueToJava2D(baseValues.positiveBase, dataArea, location);
        translatedValue = rangeAxis.valueToJava2D(baseValues.positiveBase + value, dataArea, location);
    } else {
        translatedBase = rangeAxis.valueToJava2D(baseValues.negativeBase, dataArea, location);
        translatedValue = rangeAxis.valueToJava2D(baseValues.negativeBase + value, dataArea, location);
    }
    
    double barL0 = Math.min(translatedBase, translatedValue);
    double barLength = Math.max(Math.abs(translatedValue - translatedBase), getMinimumBarLength());
    
    return new BarCoordinates(barL0, barLength, barW0);
}

private Rectangle2D createBarRectangle(BarCoordinates coords, PlotOrientation orientation,
                                        CategoryItemRendererState state) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(coords.barL0, coords.barW0, coords.barLength, 
                                       state.getBarWidth());
    } else {
        return new Rectangle2D.Double(coords.barW0, coords.barL0, state.getBarWidth(), 
                                       coords.barLength);
    }
}

private void handlePass(Graphics2D g2, CategoryItemRendererState state, 
                        CategoryDataset dataset, int row, int column, int pass,
                        Rectangle2D bar, RectangleEdge barBase, BaseValues baseValues, 
                        double value) {
    switch (pass) {
        case 0:
            handlePass0(g2, state, row, column, bar, barBase, baseValues, value);
            break;
        case 1:
            handlePass1(g2, state, dataset, row, column, bar);
            break;
        case 2:
            handlePass2(g2, state, dataset, row, column, bar, value);
            break;
    }
}

private void handlePass0(Graphics2D g2, CategoryItemRendererState state, int row, int column,
                         Rectangle2D bar, RectangleEdge barBase, BaseValues baseValues, 
                         double value) {
    if (getShadowsVisible()) {
        boolean positive = (value > 0.0);
        boolean pegToBase = (positive && (baseValues.positiveBase == getBase()))
                          || (!positive && (baseValues.negativeBase == getBase()));
        getBarPainter().paintBarShadow(g2, this, row, column, bar, barBase, pegToBase);
    }
}

private void handlePass1(Graphics2D g2, CategoryItemRendererState state, 
                         CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    getBarPainter().paintBar(g2, this, row, column, bar, RectangleEdge.BOTTOM);

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private void handlePass2(Graphics2D g2, CategoryItemRendererState state, 
                         CategoryDataset dataset, int row, int column, 
                         Rectangle2D bar, double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }
}

private static class BaseValues {
    final double positiveBase;
    final double negativeBase;
    
    BaseValues(double positiveBase, double negativeBase) {
        this.positiveBase = positiveBase;
        this.negativeBase = negativeBase;
    }
}

private static class BarCoordinates {
    final double barL0;
    final double barLength;
    final double barW0;
    
    BarCoordinates(double barL0, double barLength, double barW0) {
        this.barL0 = barL0;
        this.barLength = barLength;
        this.barW0 = barW0;
    }
}