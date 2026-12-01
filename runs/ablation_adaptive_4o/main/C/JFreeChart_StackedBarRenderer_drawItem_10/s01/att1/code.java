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
    double total = this.renderAsPercentages ? calculateColumnTotal(dataset, column, state) : 0.0;
    if (this.renderAsPercentages) {
        value /= total;
    }

    double barW0 = calculateBarW0(domainAxis, dataArea, plot, column, state);
    double positiveBase = getBase();
    double negativeBase = getBase();

    double[] bases = calculateBases(dataset, row, column, total);
    positiveBase += bases[0];
    negativeBase += bases[1];

    RectangleEdge barBase = determineBarBase(plot.getOrientation(), rangeAxis.isInverted(), value);
    double[] translatedValues = calculateTranslatedValues(rangeAxis, dataArea, plot, positiveBase, negativeBase, value);
    double barL0 = Math.min(translatedValues[0], translatedValues[1]);
    double barLength = Math.max(Math.abs(translatedValues[1] - translatedValues[0]), getMinimumBarLength());

    Rectangle2D bar = createBar(plot.getOrientation(), barW0, barL0, state.getBarWidth(), barLength);

    if (pass == 0) {
        drawBarShadow(g2, row, column, bar, barBase, positiveBase, negativeBase, value);
    } else if (pass == 1) {
        drawBar(g2, row, column, bar, barBase);
        addEntity(state, dataset, row, column, bar);
    } else if (pass == 2) {
        drawItemLabelIfVisible(g2, dataset, row, column, plot, bar, value);
    }
}

private double getValue(CategoryDataset dataset, int row, int column) {
    return dataset.getValue(row, column).doubleValue();
}

private double calculateColumnTotal(CategoryDataset dataset, int column, CategoryItemRendererState state) {
    return DataUtilities.calculateColumnTotal(dataset, column, state.getVisibleSeriesArray());
}

private double calculateBarW0(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, int column, CategoryItemRendererState state) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
}

private double[] calculateBases(CategoryDataset dataset, int row, int column, double total) {
    double positiveBase = 0.0;
    double negativeBase = 0.0;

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

private RectangleEdge determineBarBase(PlotOrientation orientation, boolean inverted, double value) {
    boolean positive = value > 0.0;
    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted) || (!positive && !inverted) ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (positive && !inverted) || (!positive && inverted) ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private double[] calculateTranslatedValues(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, double positiveBase, double negativeBase, double value) {
    RectangleEdge location = plot.getRangeAxisEdge();
    double translatedBase = rangeAxis.valueToJava2D(value > 0 ? positiveBase : negativeBase, dataArea, location);
    double translatedValue = rangeAxis.valueToJava2D(value > 0 ? positiveBase + value : negativeBase + value, dataArea, location);
    return new double[]{translatedBase, translatedValue};
}

private Rectangle2D createBar(PlotOrientation orientation, double barW0, double barL0, double barWidth, double barLength) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0, barW0, barLength, barWidth);
    } else {
        return new Rectangle2D.Double(barW0, barL0, barWidth, barLength);
    }
}

private void drawBarShadow(Graphics2D g2, int row, int column, Rectangle2D bar, RectangleEdge barBase, double positiveBase, double negativeBase, double value) {
    if (getShadowsVisible()) {
        boolean pegToBase = (value > 0 && positiveBase == getBase()) || (value <= 0 && negativeBase == getBase());
        getBarPainter().paintBarShadow(g2, this, row, column, bar, barBase, pegToBase);
    }
}

private void drawBar(Graphics2D g2, int row, int column, Rectangle2D bar, RectangleEdge barBase) {
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);
}

private void addEntity(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private void drawItemLabelIfVisible(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar, double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, value < 0.0);
    }
}