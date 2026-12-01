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

    // nothing is drawn for null values...
    Number dataValue = dataset.getValue(row, column);
    if (dataValue == null) {
        return;
    }

    double value = dataValue.doubleValue();
    Comparable group = this.seriesToGroupMap.getGroup(dataset.getRowKey(row));
    PlotOrientation orientation = plot.getOrientation();
    double barW0 = calculateBarW0(plot, orientation, dataArea, domainAxis, state, row, column);

    BaseValues baseValues = calculateBaseValues(dataset, row, column, group);
    BarCoordinates barCoords = calculateBarCoordinates(rangeAxis, dataArea, value, 
                                                     baseValues.positiveBase, baseValues.negativeBase);

    RectangleEdge barBase = determineBarBase(orientation, value, rangeAxis.isInverted());
    Rectangle2D bar = createBarRectangle(orientation, barCoords, barW0, state.getBarWidth());

    getBarPainter().paintBar(g2, this, row, column, bar, barBase);

    handleItemLabels(g2, dataset, row, column, plot, bar, value);

    handleEntities(state, dataset, row, column, bar);
}

private BaseValues calculateBaseValues(CategoryDataset dataset, int row, int column, Comparable group) {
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
    
    return new BaseValues(positiveBase, negativeBase);
}

private BarCoordinates calculateBarCoordinates(ValueAxis rangeAxis, Rectangle2D dataArea, 
                                              double value, double positiveBase, double negativeBase) {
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

    double barL0 = Math.min(translatedBase, translatedValue);
    double barLength = Math.max(Math.abs(translatedValue - translatedBase), getMinimumBarLength());

    return new BarCoordinates(barL0, barLength);
}

private RectangleEdge determineBarBase(PlotOrientation orientation, double value, boolean inverted) {
    boolean positive = (value > 0.0);
    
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

private Rectangle2D createBarRectangle(PlotOrientation orientation, BarCoordinates coords, 
                                      double barW0, double barWidth) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(coords.barL0, barW0, coords.barLength, barWidth);
    } else {
        return new Rectangle2D.Double(barW0, coords.barL0, barWidth, coords.barLength);
    }
}

private void handleItemLabels(Graphics2D g2, CategoryDataset dataset, int row, int column, 
                             CategoryPlot plot, Rectangle2D bar, double value) {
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