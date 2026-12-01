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
    PlotOrientation orientation = plot.getOrientation();
    double barW0 = calculateBarW0(plot, orientation, dataArea, domainAxis, state, row, column);

    double[] baseValues = calculateBaseValues(dataset, group, row, column);
    double positiveBase = baseValues[0];
    double negativeBase = baseValues[1];

    RectangleEdge barBase = calculateBarBase(orientation, value, rangeAxis);
    RectangleEdge location = plot.getRangeAxisEdge();

    double[] translatedValues = calculateTranslatedValues(rangeAxis, positiveBase, negativeBase, value, dataArea, location);
    double translatedBase = translatedValues[0];
    double translatedValue = translatedValues[1];

    double barL0 = Math.min(translatedBase, translatedValue);
    double barLength = Math.max(Math.abs(translatedValue - translatedBase), getMinimumBarLength());

    Rectangle2D bar = createBar(orientation, barW0, barL0, state.getBarWidth(), barLength);
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);

    drawItemLabelIfVisible(g2, dataset, row, column, plot, bar, value);

    collectEntityAndToolTipInfo(state, dataset, row, column, bar);
}

private double[] calculateBaseValues(CategoryDataset dataset, Comparable group, int row, int column) {
    double positiveBase = 0.0;
    double negativeBase = 0.0;

    for (int i = 0; i < row; i++) {
        if (group.equals(this.seriesToGroupMap.getGroup(dataset.getRowKey(i)))) {
            Number v = dataset.getValue(i, column);
            if (v != null) {
                double d = v.doubleValue();
                if (d > 0) {
                    positiveBase = positiveBase + d;
                } else {
                    negativeBase = negativeBase + d;
                }
            }
        }
    }

    return new double[]{positiveBase, negativeBase};
}

private RectangleEdge calculateBarBase(PlotOrientation orientation, double value, ValueAxis rangeAxis) {
    boolean positive = (value > 0.0);
    boolean inverted = rangeAxis.isInverted();
    RectangleEdge barBase;

    if (orientation == PlotOrientation.HORIZONTAL) {
        barBase = positive && inverted || !positive && !inverted ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        barBase = positive && !inverted || !positive && inverted ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }

    return barBase;
}

private double[] calculateTranslatedValues(ValueAxis rangeAxis, double positiveBase, double negativeBase, double value, Rectangle2D dataArea, RectangleEdge location) {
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

private Rectangle2D createBar(PlotOrientation orientation, double barW0, double barL0, double barWidth, double barLength) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0, barW0, barLength, barWidth);
    } else {
        return new Rectangle2D.Double(barW0, barL0, barWidth, barLength);
    }
}

private void drawItemLabelIfVisible(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar, double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }
}

private void collectEntityAndToolTipInfo(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    if (state.getInfo() != null) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, bar);
        }
    }
}