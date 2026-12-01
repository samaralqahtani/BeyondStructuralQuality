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

    if (!isSeriesVisible(row) || isDataValueNull(dataset, row, column)) {
        return;
    }

    double value = calculateValue(dataset, row, column, state);
    double barW0 = calculateBarW0(domainAxis, dataArea, plot, state, column);
    double[] baseValues = calculateBaseValues(dataset, row, column, state);
    double positiveBase = baseValues[0];
    double negativeBase = baseValues[1];

    RectangleEdge barBase = calculateBarBase(orientation, value, rangeAxis);
    RectangleEdge location = plot.getRangeAxisEdge();
    double[] translatedValues = calculateTranslatedValues(rangeAxis, positiveBase, negativeBase, value, dataArea, location);
    double translatedBase = translatedValues[0];
    double translatedValue = translatedValues[1];

    Rectangle2D bar = calculateBar(orientation, barW0, barL0, barLength, state);
    drawBar(pass, g2, row, column, bar, barBase, positiveBase, negativeBase, state, dataset, plot);
}

private boolean isDataValueNull(CategoryDataset dataset, int row, int column) {
    Number dataValue = dataset.getValue(row, column);
    return dataValue == null;
}

private double calculateValue(CategoryDataset dataset, int row, int column, CategoryItemRendererState state) {
    double value = dataset.getValue(row, column).doubleValue();
    if (this.renderAsPercentages) {
        double total = DataUtilities.calculateColumnTotal(dataset, column, state.getVisibleSeriesArray());
        value = value / total;
    }
    return value;
}

private double calculateBarW0(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, CategoryItemRendererState state, int column) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
}

private double[] calculateBaseValues(CategoryDataset dataset, int row, int column, CategoryItemRendererState state) {
    double positiveBase = getBase();
    double negativeBase = positiveBase;
    for (int i = 0; i < row; i++) {
        if (isSeriesVisible(i)) {
            double d = calculateValue(dataset, i, column, state);
            if (d > 0) {
                positiveBase += d;
            } else {
                negativeBase += d;
            }
        }
    }
    return new double[]{positiveBase, negativeBase};
}

private RectangleEdge calculateBarBase(PlotOrientation orientation, double value, ValueAxis rangeAxis) {
    boolean positive = (value > 0.0);
    boolean inverted = rangeAxis.isInverted();
    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted || !positive && !inverted) ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (positive && !inverted || !positive && inverted) ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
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

private Rectangle2D calculateBar(PlotOrientation orientation, double barW0, double barL0, double barLength, CategoryItemRendererState state) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0, barW0, barLength, state.getBarWidth());
    } else {
        return new Rectangle2D.Double(barW0, barL0, state.getBarWidth(), barLength);
    }
}

private void drawBar(int pass, Graphics2D g2, int row, int column, Rectangle2D bar, RectangleEdge barBase, double positiveBase, double negativeBase, CategoryItemRendererState state, CategoryDataset dataset, CategoryPlot plot) {
    if (pass == 0) {
        drawBarShadow(g2, row, column, bar, barBase, positiveBase, negativeBase);
    } else if (pass == 1) {
        drawBarAndAddEntity(g2, row, column, bar, barBase, state, dataset);
    } else if (pass == 2) {
        drawItemLabel(g2, row, column, dataset, plot, bar);
    }
}

private void drawBarShadow(Graphics2D g2, int row, int column, Rectangle2D bar, RectangleEdge barBase, double positiveBase, double negativeBase) {
    if (getShadowsVisible()) {
        boolean pegToBase = (positive && (positiveBase == getBase())) || (!positive && (negativeBase == getBase()));
        getBarPainter().paintBarShadow(g2, this, row, column, bar, barBase, pegToBase);
    }
}

private void drawBarAndAddEntity(Graphics2D g2, int row, int column, Rectangle2D bar, RectangleEdge barBase, CategoryItemRendererState state, CategoryDataset dataset) {
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private void drawItemLabel(Graphics2D g2, int row, int column, CategoryDataset dataset, CategoryPlot plot, Rectangle2D bar) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }
}