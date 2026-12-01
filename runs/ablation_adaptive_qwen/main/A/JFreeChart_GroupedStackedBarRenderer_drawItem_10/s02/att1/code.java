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

    Number dataValue = dataset.getValue(row, column);
    if (dataValue == null) {
        return;
    }

    double value = dataValue.doubleValue();
    Comparable group = this.seriesToGroupMap.getGroup(dataset.getRowKey(row));
    
    BarCalculationResult calcResult = calculateBarValues(dataset, row, column, group, value);
    
    PlotOrientation orientation = plot.getOrientation();
    double barW0 = calculateBarW0(plot, orientation, dataArea, domainAxis, state, row, column);
    
    BarRenderingInfo renderingInfo = createBarRenderingInfo(plot, rangeAxis, dataArea, 
            calcResult.translatedBase, calcResult.translatedValue, orientation, barW0, state);
    
    getBarPainter().paintBar(g2, this, row, column, renderingInfo.bar, renderingInfo.barBase);

    handleItemLabels(g2, dataset, row, column, plot, value, renderingInfo.bar);

    handleEntities(state, dataset, row, column, renderingInfo.bar);
}

private BarCalculationResult calculateBarValues(CategoryDataset dataset, int row, int column, 
        Comparable group, double value) {
    
    double positiveBase = 0.0;
    double negativeBase = 0.0;

    for (int i = 0; i < row; i++) {
        if (group.equals(this.seriesToGroupMap.getGroup(dataset.getRowKey(i)))) {
            Number v = dataset.getValue(i, column);
            if (v != null) {
                double d = v.doubleValue();
                if (d > 0) {
                    positiveBase += d;
                } else {
                    negativeBase += d;
                }
            }
        }
    }

    double translatedBase;
    double translatedValue;
    RectangleEdge location = plot.getRangeAxisEdge();
    
    if (value > 0.0) {
        translatedBase = rangeAxis.valueToJava2D(positiveBase, dataArea, location);
        translatedValue = rangeAxis.valueToJava2D(positiveBase + value, dataArea, location);
    } else {
        translatedBase = rangeAxis.valueToJava2D(negativeBase, dataArea, location);
        translatedValue = rangeAxis.valueToJava2D(negativeBase + value, dataArea, location);
    }
    
    return new BarCalculationResult(translatedBase, translatedValue);
}

private BarRenderingInfo createBarRenderingInfo(CategoryPlot plot, ValueAxis rangeAxis, 
        Rectangle2D dataArea, double translatedBase, double translatedValue, 
        PlotOrientation orientation, double barW0, CategoryItemRendererState state) {
    
    double barL0 = Math.min(translatedBase, translatedValue);
    double barLength = Math.max(Math.abs(translatedValue - translatedBase), getMinimumBarLength());
    
    Rectangle2D bar;
    if (orientation == PlotOrientation.HORIZONTAL) {
        bar = new Rectangle2D.Double(barL0, barW0, barLength, state.getBarWidth());
    } else {
        bar = new Rectangle2D.Double(barW0, barL0, state.getBarWidth(), barLength);
    }
    
    RectangleEdge barBase = determineBarBase(plot, rangeAxis, translatedValue > translatedBase);
    
    return new BarRenderingInfo(bar, barBase);
}

private RectangleEdge determineBarBase(CategoryPlot plot, ValueAxis rangeAxis, boolean isPositive) {
    PlotOrientation orientation = plot.getOrientation();
    boolean inverted = rangeAxis.isInverted();
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        if (isPositive && inverted || !isPositive && !inverted) {
            return RectangleEdge.RIGHT;
        } else {
            return RectangleEdge.LEFT;
        }
    } else {
        if (isPositive && !inverted || !isPositive && inverted) {
            return RectangleEdge.BOTTOM;
        } else {
            return RectangleEdge.TOP;
        }
    }
}

private void handleItemLabels(Graphics2D g2, CategoryDataset dataset, int row, int column, 
        CategoryPlot plot, double value, Rectangle2D bar) {
    
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }
}

private void handleEntities(CategoryItemRendererState state, CategoryDataset dataset, 
        int row, int column, Rectangle2D bar) {
    
    if (state.getInfo() != null) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, bar);
        }
    }
}

private static class BarCalculationResult {
    final double translatedBase;
    final double translatedValue;
    
    BarCalculationResult(double translatedBase, double translatedValue) {
        this.translatedBase = translatedBase;
        this.translatedValue = translatedValue;
    }
}

private static class BarRenderingInfo {
    final Rectangle2D bar;
    final RectangleEdge barBase;
    
    BarRenderingInfo(Rectangle2D bar, RectangleEdge barBase) {
        this.bar = bar;
        this.barBase = barBase;
    }
}