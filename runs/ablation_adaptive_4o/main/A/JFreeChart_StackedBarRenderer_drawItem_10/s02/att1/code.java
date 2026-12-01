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

    double value = getValue(dataset, row, column);
    double total = calculateTotalIfNeeded(dataset, column, state);
    if (this.renderAsPercentages) {
        value /= total;
    }

    double barW0 = calculateBarW0(domainAxis, dataArea, plot, state, column);
    double positiveBase = getBase();
    double negativeBase = calculateBase(dataset, column, row, total);

    boolean positive = value > 0.0;
    RectangleEdge barBase = determineBarBase(plot, rangeAxis, positive);
    double translatedBase = calculateTranslatedBase(rangeAxis, dataArea, plot, positive, positiveBase, negativeBase);
    double translatedValue = calculateTranslatedValue(rangeAxis, dataArea, plot, positive, positiveBase, negativeBase, value);

    Rectangle2D bar = createBar(plot, state, barW0, translatedBase, translatedValue);

    switch (pass) {
        case 0 -> drawShadow(g2, row, column, bar, barBase, positive, positiveBase, negativeBase);
        case 1 -> drawBar(g2, state, dataset, row, column, bar, barBase);
        case 2 -> drawLabel(g2, dataset, row, column, plot, bar, value);
    }
}

private double getValue(CategoryDataset dataset, int row, int column) {
    return dataset.getValue(row, column).doubleValue();
}

private double calculateTotalIfNeeded(CategoryDataset dataset, int column, CategoryItemRendererState state) {
    return this.renderAsPercentages
            ? DataUtilities.calculateColumnTotal(dataset, column, state.getVisibleSeriesArray())
            : 0.0;
}

private double calculateBarW0(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, CategoryItemRendererState state, int column) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge())
            - state.getBarWidth() / 2.0;
}

private double calculateBase(CategoryDataset dataset, int column, int row, double total) {
    double positiveBase = getBase();
    double negativeBase = positiveBase;

    for (int i = 0; i < row; i++) {
        Number v = dataset.getValue(i, column);
        if (v != null && isSeriesVisible(i)) {
            double d = v.doubleValue();
            if (this.renderAsPercentages) {
                d /= total;
            }
            if (d > 0) {
                positiveBase += d;
            } else {
                negativeBase += d;
            }
        }
    }
    return negativeBase;
}

private RectangleEdge determineBarBase(CategoryPlot plot, ValueAxis rangeAxis, boolean positive) {
    PlotOrientation orientation = plot.getOrientation();
    boolean inverted = rangeAxis.isInverted();

    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted || !positive && !inverted) ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (positive && !inverted || !positive && inverted) ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private double calculateTranslatedBase(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, boolean positive, double positiveBase, double negativeBase) {
    RectangleEdge location = plot.getRangeAxisEdge();
    return rangeAxis.valueToJava2D(positive ? positiveBase : negativeBase, dataArea, location);
}

private double calculateTranslatedValue(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, boolean positive, double positiveBase, double negativeBase, double value) {
    RectangleEdge location = plot.getRangeAxisEdge();
    return rangeAxis.valueToJava2D(positive ? positiveBase + value : negativeBase + value, dataArea, location);
}

private Rectangle2D createBar(PlotOrientation orientation, CategoryItemRendererState state, double barW0, double translatedBase, double translatedValue) {
    double barL0 = Math.min(translatedBase, translatedValue);
    double barLength = Math.max(Math.abs(translatedValue - translatedBase), getMinimumBarLength());

    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0, barW0, barLength, state.getBarWidth());
    } else {
        return new Rectangle2D.Double(barW0, barL0, state.getBarWidth(), barLength);
    }
}

private void drawShadow(Graphics2D g2, int row, int column, Rectangle2D bar, RectangleEdge barBase, boolean positive, double positiveBase, double negativeBase) {
    if (getShadowsVisible()) {
        boolean pegToBase = (positive && (positiveBase == getBase())) || (!positive && (negativeBase == getBase()));
        getBarPainter().paintBarShadow(g2, this, row, column, bar, barBase, pegToBase);
    }
}

private void drawBar(Graphics2D g2, CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Rectangle2D bar, RectangleEdge barBase) {
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private void drawLabel(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar, double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, value < 0.0);
    }
}