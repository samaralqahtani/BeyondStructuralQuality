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
    
    // Calculate total and adjust value if rendering as percentages
    double total = calculateTotalIfPercentage(dataset, column, state);
    if (this.renderAsPercentages) {
        value = value / total;
    }

    PlotOrientation orientation = plot.getOrientation();
    double barW0 = calculateBarW0(domainAxis, dataArea, column, state);
    
    // Calculate base values for stacking
    BaseValues baseValues = calculateStackedBaseValues(dataset, column, row, total, state);
    
    // Determine bar orientation and edges
    BarOrientationInfo orientationInfo = determineBarOrientation(orientation, value, rangeAxis);
    
    // Calculate bar dimensions
    BarDimensions barDimensions = calculateBarDimensions(rangeAxis, dataArea, 
            orientationInfo.location, baseValues, value);
    
    // Create the bar rectangle
    Rectangle2D bar = createBarRectangle(orientation, barW0, state.getBarWidth(), barDimensions);

    // Handle different rendering passes
    handleRenderingPass(g2, state, dataset, row, column, pass, bar, 
            orientationInfo.barBase, baseValues, value, barDimensions);
}

private double calculateTotalIfPercentage(CategoryDataset dataset, int column, 
        CategoryItemRendererState state) {
    if (this.renderAsPercentages) {
        return DataUtilities.calculateColumnTotal(dataset, column, state.getVisibleSeriesArray());
    }
    return 0.0;
}

private double calculateBarW0(CategoryAxis domainAxis, Rectangle2D dataArea, 
        int column, CategoryItemRendererState state) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, 
            domainAxis.getPlot().getDomainAxisEdge()) - state.getBarWidth() / 2.0;
}

private BaseValues calculateStackedBaseValues(CategoryDataset dataset, int column, 
        int currentRow, double total, CategoryItemRendererState state) {
    double positiveBase = getBase();
    double negativeBase = positiveBase;

    for (int i = 0; i < currentRow; i++) {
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

private BarOrientationInfo determineBarOrientation(PlotOrientation orientation, 
        double value, ValueAxis rangeAxis) {
    boolean positive = (value > 0.0);
    boolean inverted = rangeAxis.isInverted();
    RectangleEdge barBase;
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        if (positive && inverted || !positive && !inverted) {
            barBase = RectangleEdge.RIGHT;
        } else {
            barBase = RectangleEdge.LEFT;
        }
    } else {
        if (positive && !inverted || !positive && inverted) {
            barBase = RectangleEdge.BOTTOM;
        } else {
            barBase = RectangleEdge.TOP;
        }
    }
    
    RectangleEdge location = rangeAxis.getPlot().getRangeAxisEdge();
    return new BarOrientationInfo(barBase, location, positive, inverted);
}

private BarDimensions calculateBarDimensions(ValueAxis rangeAxis, Rectangle2D dataArea, 
        RectangleEdge location, BaseValues baseValues, double value) {
    double translatedBase;
    double translatedValue;
    
    if (value > 0.0) {
        translatedBase = rangeAxis.valueToJava2D(baseValues.positiveBase, dataArea, location);
        translatedValue = rangeAxis.valueToJava2D(baseValues.positiveBase + value, dataArea, location);
    } else {
        translatedBase = rangeAxis.valueToJava2D(baseValues.negativeBase, dataArea, location);
        translatedValue = rangeAxis.valueToJava2D(baseValues.negativeBase + value, dataArea, location);
    }
    
    double barL0 = Math.min(translatedBase, translatedValue);
    double barLength = Math.max(Math.abs(translatedValue - translatedBase), getMinimumBarLength());
    
    return new BarDimensions(barL0, barLength, translatedBase, translatedValue);
}

private Rectangle2D createBarRectangle(PlotOrientation orientation, double barW0, 
        double barWidth, BarDimensions dimensions) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(dimensions.barL0, barW0, dimensions.barLength, barWidth);
    } else {
        return new Rectangle2D.Double(barW0, dimensions.barL0, barWidth, dimensions.barLength);
    }
}

private void handleRenderingPass(Graphics2D g2, CategoryItemRendererState state, 
        CategoryDataset dataset, int row, int column, int pass, Rectangle2D bar, 
        RectangleEdge barBase, BaseValues baseValues, double value, BarDimensions dimensions) {
        
    if (pass == 0) {
        renderShadow(g2, state, row, column, bar, barBase, baseValues, value);
    } else if (pass == 1) {
        renderBar(g2, state, dataset, row, column, bar, barBase);
    } else if (pass == 2) {
        renderLabel(g2, state, dataset, row, column, bar, value);
    }
}

private void renderShadow(Graphics2D g2, CategoryItemRendererState state, 
        int row, int column, Rectangle2D bar, RectangleEdge barBase, 
        BaseValues baseValues, double value) {
    if (getShadowsVisible()) {
        boolean pegToBase = (value > 0.0 && (baseValues.positiveBase == getBase()))
                || (value <= 0.0 && (baseValues.negativeBase == getBase()));
        getBarPainter().paintBarShadow(g2, this, row, column, bar, barBase, pegToBase);
    }
}

private void renderBar(Graphics2D g2, CategoryItemRendererState state, 
        CategoryDataset dataset, int row, int column, Rectangle2D bar, RectangleEdge barBase) {
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);
    
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private void renderLabel(Graphics2D g2, CategoryItemRendererState state, 
        CategoryDataset dataset, int row, int column, Rectangle2D bar, double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, getPlot(), generator, bar, (value < 0.0));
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

private static class BarOrientationInfo {
    final RectangleEdge barBase;
    final RectangleEdge location;
    final boolean positive;
    final boolean inverted;
    
    BarOrientationInfo(RectangleEdge barBase, RectangleEdge location, 
            boolean positive, boolean inverted) {
        this.barBase = barBase;
        this.location = location;
        this.positive = positive;
        this.inverted = inverted;
    }
}

private static class BarDimensions {
    final double barL0;
    final double barLength;
    final double translatedBase;
    final double translatedValue;
    
    BarDimensions(double barL0, double barLength, double translatedBase, double translatedValue) {
        this.barL0 = barL0;
        this.barLength = barLength;
        this.translatedBase = translatedBase;
        this.translatedValue = translatedValue;
    }
}