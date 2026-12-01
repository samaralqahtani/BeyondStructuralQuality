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

    // Exit early if the data value is null
    Number dataValue = dataset.getValue(row, column);
    if (dataValue == null) {
        return;
    }

    double value = dataValue.doubleValue();
    Comparable group = seriesToGroupMap.getGroup(dataset.getRowKey(row));
    PlotOrientation orientation = plot.getOrientation();
    double barW0 = calculateBarW0(plot, orientation, dataArea, domainAxis, state, row, column);

    // Calculate base values for stacking
    double[] baseValues = calculateBaseValues(dataset, group, column, row);
    double positiveBase = baseValues[0];
    double negativeBase = baseValues[1];

    // Determine bar base and orientation
    RectangleEdge barBase = determineBarBase(orientation, rangeAxis.isInverted(), value);

    // Translate base and value to Java2D space
    RectangleEdge location = plot.getRangeAxisEdge();
    double[] translatedValues = translateValues(rangeAxis, dataArea, location, value, positiveBase, negativeBase);
    double translatedBase = translatedValues[0];
    double translatedValue = translatedValues[1];

    // Create the bar rectangle
    Rectangle2D bar = createBarRectangle(orientation, barW0, translatedBase, translatedValue, state.getBarWidth());

    // Paint the bar
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);

    // Draw item label if visible
    drawItemLabelIfVisible(g2, dataset, row, column, plot, bar, value);

    // Collect entity and tooltip information
    collectEntityInfo(state, dataset, row, column, bar);
}

private double[] calculateBaseValues(CategoryDataset dataset, Comparable group, int column, int row) {
    double positiveBase = 0.0;
    double negativeBase = 0.0;

    for (int i = 0; i < row; i++) {
        if (group.equals(seriesToGroupMap.getGroup(dataset.getRowKey(i)))) {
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
    return new double[]{positiveBase, negativeBase};
}

private RectangleEdge determineBarBase(PlotOrientation orientation, boolean inverted, double value) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return (value > 0 && inverted) || (value <= 0 && !inverted) ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (value > 0 && !inverted) || (value <= 0 && inverted) ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private double[] translateValues(ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location, double value, double positiveBase, double negativeBase) {
    double translatedBase;
    double translatedValue;

    if (value > 0.0) {
        translatedBase = rangeAxis.valueToJava2D(positiveBase, dataArea, location);
        translatedValue = rangeAxis.valueToJava2D(positiveBase + value, dataArea, location);
    } else {
        translatedBase = rangeAxis.valueToJava2D(negativeBase, dataArea, location);
        translatedValue = rangeAxis.valueToJava2D(negativeBase + value, dataArea, location);
    }

    return new double[]{translatedBase, translatedValue};
}

private Rectangle2D createBarRectangle(PlotOrientation orientation, double barW0, double translatedBase, double translatedValue, double barWidth) {
    double barL0 = Math.min(translatedBase, translatedValue);
    double barLength = Math.max(Math.abs(translatedValue - translatedBase), getMinimumBarLength());

    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0, barW0, barLength, barWidth);
    } else {
        return new Rectangle2D.Double(barW0, barL0, barWidth, barLength);
    }
}

private void drawItemLabelIfVisible(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar, double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, value < 0.0);
    }
}

private void collectEntityInfo(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    if (state.getInfo() != null) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, bar);
        }
    }
}