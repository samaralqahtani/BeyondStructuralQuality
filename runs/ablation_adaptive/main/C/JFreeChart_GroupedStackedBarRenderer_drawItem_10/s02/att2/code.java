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

    double[] baseValues = calculateBaseValues(dataset, row, group, column);
    double positiveBase = baseValues[0];
    double negativeBase = baseValues[1];

    RectangleEdge barBase = calculateBarBase(orientation, value, rangeAxis);
    RectangleEdge location = plot.getRangeAxisEdge();

    double[] translatedValues = calculateTranslatedValues(rangeAxis, positiveBase, negativeBase, value, dataArea, location);
    double translatedBase = translatedValues[0];
    double translatedValue = translatedValues[1];

    double barL0 = Math.min(translatedBase, translatedValue);
    double barLength = Math.max(Math.abs(translatedValue - translatedBase), getMinimumBarLength());

    Rectangle2D bar = calculateBar(orientation, barL0, barW0, barLength, state);
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);

    drawItemLabelIfNeeded(g2, dataset, row, column, plot, bar, value);

    collectEntityInfoIfNeeded(state, dataset, row, column, bar);
}

private double[] calculateBaseValues(CategoryDataset dataset, int row, Comparable group, int column) {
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

    return new double[]{positiveBase, negativeBase};
}

// ... rest of the methods remain the same