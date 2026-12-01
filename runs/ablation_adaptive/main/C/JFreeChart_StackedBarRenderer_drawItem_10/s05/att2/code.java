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

    double value = calculateValue(dataset, row, column, state);
    double barW0 = calculateBarW0(domainAxis, dataArea, plot, state, column);

    double base = getBase();
    double positiveBase = calculateBase(dataset, row, column, base, state, true);
    double negativeBase = calculateBase(dataset, row, column, base, state, false);

    RectangleEdge barBase = calculateBarBase(value, rangeAxis, plot.getOrientation());

    double translatedBase = calculateTranslatedBase(value, rangeAxis, dataArea, plot.getRangeAxisEdge(), positiveBase, negativeBase);
    double translatedValue = calculateTranslatedValue(value, rangeAxis, dataArea, plot.getRangeAxisEdge(), positiveBase, negativeBase);

    Rectangle2D bar = calculateBar(plot.getOrientation(), Math.min(translatedBase, translatedValue), barW0, Math.max(Math.abs(translatedValue - translatedBase), getMinimumBarLength()), state);

    if (pass == 0) {
        drawBarShadow(g2, this, row, column, bar, barBase, isBaseIncluded(value, positiveBase, negativeBase));
    } else if (pass == 1) {
        drawBar(g2, this, row, column, bar, barBase);
        addEntity(state, dataset, row, column, bar);
    } else if (pass == 2) {
        drawItemLabel(g2, dataset, row, column, plot, bar, value < 0.0);
    }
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

private double calculateBase(CategoryDataset dataset, int row, int column, double base, CategoryItemRendererState state, boolean positive) {
    for (int i = 0; i < row; i++) {
        Number v = dataset.getValue(i, column);
        if (v != null && isSeriesVisible(i)) {
            double d = v.doubleValue();
            if (this.renderAsPercentages) {
                double total = DataUtilities.calculateColumnTotal(dataset, column, state.getVisibleSeriesArray());
                d = d / total;
            }
            if ((positive && d > 0) || (!positive && d <= 0)) {
                base = base + d;
            }
        }
    }
    return base;
}

private RectangleEdge calculateBarBase(double value, ValueAxis rangeAxis, PlotOrientation orientation) {
    boolean positive = (value > 0.0);
    boolean inverted = rangeAxis.isInverted();
    if (orientation == PlotOrientation.HORIZONTAL) {
        return (positive && inverted || !positive && !inverted) ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (positive && !inverted || !positive && inverted) ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private double calculateTranslatedBase(double value, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location, double positiveBase, double negativeBase) {
    return rangeAxis.valueToJava2D((value > 0.0) ? positiveBase : negativeBase, dataArea, location);
}

private double calculateTranslatedValue(double value, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location, double positiveBase, double negativeBase) {
    return rangeAxis.valueToJava2D(((value > 0.0) ? positiveBase : negativeBase) + value, dataArea, location);
}

private Rectangle2D calculateBar(PlotOrientation orientation, double barL0, double barW0, double barLength, CategoryItemRendererState state) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(barL0, barW0, barLength, state.getBarWidth());
    } else {
        return new Rectangle2D.Double(barW0, barL0, state.getBarWidth(), barLength);
    }
}

private boolean isBaseIncluded(double value, double positiveBase, double negativeBase) {
    return (value > 0.0 && positiveBase == getBase()) || (value <= 0.0 && negativeBase == getBase());
}

private void addEntity(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}