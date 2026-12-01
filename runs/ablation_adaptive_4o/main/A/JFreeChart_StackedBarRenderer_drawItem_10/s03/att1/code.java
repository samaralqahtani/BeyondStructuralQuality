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

    double value = calculateValue(dataset, row, column, state);
    double barW0 = calculateBarW0(domainAxis, dataArea, plot, state, column);
    double[] baseValues = calculateBaseValues(dataset, row, column, state);
    double positiveBase = baseValues[0];
    double negativeBase = baseValues[1];

    boolean positive = (value > 0.0);
    RectangleEdge barBase = determineBarBase(plot, rangeAxis, positive);
    double[] translatedValues = calculateTranslatedValues(rangeAxis, dataArea, plot, positive, positiveBase, negativeBase, value);
    double barL0 = translatedValues[0];
    double barLength = translatedValues[1];

    Rectangle2D bar = createBar(plot, state, barW0, barL0, barLength);

    if (pass == 0) {
        drawShadow(g2, row, column, bar, barBase, positive, positiveBase, negativeBase);
    } else if (pass == 1) {
        drawBar(g2, row, column, bar, barBase, state, dataset);
    } else if (pass == 2) {
        drawItemLabelIfVisible(g2, dataset, row, column, plot, bar, value);
    }
}

private double calculateValue(CategoryDataset dataset, int row, int column, CategoryItemRendererState state) {
    double value = dataset.getValue(row, column).doubleValue();
    if (this.renderAsPercentages) {
        double total = DataUtilities.calculateColumnTotal(dataset, column, state.getVisibleSeriesArray());
        value /= total;
    }
    return value;
}

private double calculateBarW0(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, CategoryItemRendererState state, int column) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
}

private double[] calculateBaseValues(CategoryDataset dataset, int row, int column, CategoryItemRendererState state) {
    double positiveBase = getBase();
    double negativeBase = positiveBase;
    double total = this.renderAsPercentages ? DataUtilities.calculateColumnTotal(dataset, column, state.getVisibleSeriesArray()) : 0.0;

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
    return new double[]{positiveBase, negativeBase};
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

private double[] calculateTranslatedValues(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, boolean positive, double positiveBase, double negativeBase, double value) {
    RectangleEdge location = plot.getRangeAxisEdge();
    double translatedBase = positive ? rangeAxis.valueToJava2D(positiveBase, dataArea, location)
                                      : rangeAxis.valueToJava2D(negativeBase, dataArea, location);
    double translatedValue = positive ? rangeAxis.valueToJava2D(positiveBase + value, dataArea, location)
                                       : rangeAxis.valueToJava2D(negativeBase + value, dataArea, location);
    double barL0 = Math.min(translatedBase, translatedValue);
    double barLength = Math.max(Math.abs(translatedValue - translatedBase), getMinimumBarLength());
    return new double[]{barL0, barLength};
}

private Rectangle2D createBar(PlotOrientation orientation, CategoryItemRendererState state, double barW0, double barL0, double barLength) {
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

private void drawBar(Graphics2D g2, int row, int column, Rectangle2D bar, RectangleEdge barBase, CategoryItemRendererState state, CategoryDataset dataset) {
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private void drawItemLabelIfVisible(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar, double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }
}