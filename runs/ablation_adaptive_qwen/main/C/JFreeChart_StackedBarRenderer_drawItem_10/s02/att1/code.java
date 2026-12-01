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

    if (!isSeriesVisible(row) || dataset.getValue(row, column) == null) {
        return;
    }

    double value = dataset.getValue(row, column).doubleValue();
    double total = 0.0;
    
    if (this.renderAsPercentages) {
        total = DataUtilities.calculateColumnTotal(dataset, column,
                state.getVisibleSeriesArray());
        value = value / total;
    }

    PlotOrientation orientation = plot.getOrientation();
    
    // Calculate bar position
    double barW0 = calculateBarW0(plot, orientation, dataArea, domainAxis, state, row, column);
    
    // Calculate base values
    BaseValues baseValues = calculateBaseValues(dataset, column, row, total, state);
    
    // Determine bar dimensions and orientation
    BarDimensions barDims = calculateBarDimensions(rangeAxis, dataArea, 
            value, baseValues.positiveBase, baseValues.negativeBase, 
            orientation, plot.getRangeAxisEdge());
    
    // Create the bar rectangle
    Rectangle2D bar = createBarRectangle(barW0, barDims, state.getBarWidth(), orientation);
    
    // Handle different passes
    handlePass(g2, state, plot, dataset, row, column, bar, barDims.barBase, 
               baseValues, value, pass);
}

private double calculateBarW0(CategoryPlot plot, PlotOrientation orientation, 
                            Rectangle2D dataArea, CategoryAxis domainAxis,
                            CategoryItemRendererState state, int row, int column) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
}

private static class BaseValues {
    double positiveBase;
    double negativeBase;
    
    BaseValues(double positiveBase, double negativeBase) {
        this.positiveBase = positiveBase;
        this.negativeBase = negativeBase;
    }
}

private BaseValues calculateBaseValues(CategoryDataset dataset, int column, 
                                       int currentRow, double total,
                                       CategoryItemRendererState state) {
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

private static class BarDimensions {
    double barL0;
    double barLength;
    RectangleEdge barBase;
    
    BarDimensions(double barL0, double barLength, RectangleEdge barBase) {
        this.barL0 = barL0;
        this.barLength = barLength;
        this.barBase = barBase;
    }
}

private BarDimensions calculateBarDimensions(ValueAxis rangeAxis, Rectangle2D dataArea,
                                            double value, double positiveBase, 
                                            double negativeBase,
                                            PlotOrientation orientation, 
                                            RectangleEdge rangeAxisEdge) {
    boolean positive = (value > 0.0);
    boolean inverted = rangeAxis.isInverted();
    
    RectangleEdge barBase = determineBarBase(orientation, positive, inverted);
    
    double translatedBase, translatedValue;
    if (positive) {
        translatedBase = rangeAxis.valueToJava2D(positiveBase, dataArea, rangeAxisEdge);
        translatedValue = rangeAxis.valueToJava2D(positiveBase + value, dataArea, rangeAxisEdge);
    } else {
        translatedBase = rangeAxis.valueToJava2D(negativeBase, dataArea, rangeAxisEdge);
        translatedValue = rangeAxis.valueToJava2D(negativeBase + value, dataArea, rangeAxisEdge);
    }
    
    double barL0 = Math.min(translatedBase, translatedValue);
    double barLength = Math.max(Math.abs(translatedValue - translatedBase), getMinimumBarLength());
    
    return new BarDimensions(barL0, barLength, barBase);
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

private Rectangle2D createBarRectangle(double barW0, BarDimensions dims,
                                       double barWidth, PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(dims.barL0, barW0, dims.barLength, barWidth);
    } else {
        return new Rectangle2D.Double(barW0, dims.barL0, barWidth, dims.barLength);
    }
}

private void handlePass(Graphics2D g2, CategoryItemRendererState state,
                       CategoryPlot plot, CategoryDataset dataset,
                       int row, int column, Rectangle2D bar,
                       RectangleEdge barBase, BaseValues baseValues,
                       double value, int pass) {
    boolean positive = (value > 0.0);
    
    switch (pass) {
        case 0:
            handlePass0(g2, state, row, column, bar, barBase, baseValues, positive);
            break;
        case 1:
            handlePass1(g2, state, dataset, row, column, bar);
            break;
        case 2:
            handlePass2(g2, state, plot, dataset, row, column, bar, value);
            break;
    }
}

private void handlePass0(Graphics2D g2, CategoryItemRendererState state,
                        int row, int column, Rectangle2D bar,
                        RectangleEdge barBase, BaseValues baseValues,
                        boolean positive) {
    if (getShadowsVisible()) {
        boolean pegToBase = (positive && (baseValues.positiveBase == getBase()))
                || (!positive && (baseValues.negativeBase == getBase()));
        getBarPainter().paintBarShadow(g2, this, row, column, bar, barBase, pegToBase);
    }
}

private void handlePass1(Graphics2D g2, CategoryItemRendererState state,
                        CategoryDataset dataset, int row, int column,
                        Rectangle2D bar) {
    getBarPainter().paintBar(g2, this, row, column, bar, RectangleEdge.BOTTOM);
    
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private void handlePass2(Graphics2D g2, CategoryItemRendererState state,
                        CategoryPlot plot, CategoryDataset dataset,
                        int row, int column, Rectangle2D bar, double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }
}