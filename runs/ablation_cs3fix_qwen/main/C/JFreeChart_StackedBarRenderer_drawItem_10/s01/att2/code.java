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
    double total = 0.0;
    if (this.renderAsPercentages) {
        total = DataUtilities.calculateColumnTotal(dataset, column,
                state.getVisibleSeriesArray());
        value = value / total;
    }

    PlotOrientation orientation = plot.getOrientation();
    double barW0 = calculateBarW0(plot, domainAxis, column, dataArea, state);
    
    BaseValues baseValues = calculateStackedBaseValues(dataset, column, row, total, state);
    boolean positive = (value > 0.0);

    RectangleEdge barBase = determineBarBase(orientation, positive, rangeAxis.isInverted());
    RectangleEdge location = plot.getRangeAxisEdge();
    
    BarCoordinates coords = calculateBarPosition(rangeAxis, dataArea, location, 
            baseValues, value, positive);
    
    double barL0 = coords.barL0;
    double barLength = coords.barLength;

    Rectangle2D bar = createBarRectangle(barL0, barLength, barW0, 
            state.getBarWidth(), orientation);

    if (pass == 0) {
        if (getShadowsVisible()) {
            boolean pegToBase = (positive && (baseValues.positiveBase == getBase()))
                    || (!positive && (baseValues.negativeBase == getBase()));
            getBarPainter().paintBarShadow(g2, this, row, column, bar, barBase, pegToBase);
        }
    }
    else if (pass == 1) {
        getBarPainter().paintBar(g2, this, row, column, bar, barBase);

        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, bar);
        }
    }
    else if (pass == 2) {
        CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
        if (generator != null && isItemLabelVisible(row, column)) {
            drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
        }
    }
}

private double calculateBarW0(CategoryPlot plot, CategoryAxis domainAxis, int column, 
        Rectangle2D dataArea, CategoryItemRendererState state) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, 
            plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
}

private BaseValues calculateStackedBaseValues(CategoryDataset dataset, int column, 
        int row, double total, CategoryItemRendererState state) {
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
                positiveBase = positiveBase + d;
            }
            else {
                negativeBase = negativeBase + d;
            }
        }
    }
    
    return new BaseValues(positiveBase, negativeBase);
}

private RectangleEdge determineBarBase(PlotOrientation orientation, boolean positive, 
        boolean inverted) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        if (positive && inverted || !positive && !inverted) {
            return RectangleEdge.RIGHT;
        }
        else {
            return RectangleEdge.LEFT;
        }
    }
    else {
        if (positive && !inverted || !positive && inverted) {
            return RectangleEdge.BOTTOM;
        }
        else {
            return RectangleEdge.TOP;
        }
    }
}

private BarCoordinates calculateBarPosition(ValueAxis rangeAxis, Rectangle2D dataArea, 
        RectangleEdge location, BaseValues baseValues, double value, boolean positive) {
    double translatedBase;
    double translatedValue;
    
    if (positive) {
        translatedBase = rangeAxis.valueToJava2D(baseValues.positiveBase, dataArea, location);
        translatedValue = rangeAxis.valueToJava2D(baseValues.positiveBase + value, 
                dataArea, location);
    }
    else {
        translatedBase = rangeAxis.valueToJava2D(baseValues.negativeBase, dataArea, location);
        translatedValue = rangeAxis.valueToJava2D(baseValues.negativeBase + value, 
                dataArea, location);
    }
    
    double barL0 = Math.min(translatedBase, translatedValue);
    double barLength = Math.max(Math.abs(translatedValue - translatedBase), 
            getMinimumBarLength());
            
    return new BarCoordinates(barL0, barLength);
}

private Rectangle2D createBarRectangle(double barL0, double barLength, double barW0, 
        double barWidth, PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0, barW0, barLength, barWidth);
    }
    else {
        return new Rectangle2D.Double(barW0, barL0, barWidth, barLength);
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
    
    BarCoordinates(double barL0, double barLength) {
        this.barL0 = barL0;
        this.barLength = barLength;
    }
}