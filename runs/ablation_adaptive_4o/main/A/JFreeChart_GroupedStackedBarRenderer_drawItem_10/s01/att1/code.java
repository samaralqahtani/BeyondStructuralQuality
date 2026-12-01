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

    BaseValues baseValues = calculateBaseValues(dataset, group, row, column);

    RectangleEdge barBase = determineBarBase(orientation, value, rangeAxis.isInverted());
    RectangleEdge location = plot.getRangeAxisEdge();

    TranslatedValues translatedValues = calculateTranslatedValues(value, baseValues, rangeAxis, dataArea, location);

    Rectangle2D bar = createBarRectangle(orientation, barW0, translatedValues, state.getBarWidth());
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);

    drawItemLabelIfVisible(g2, dataset, row, column, plot, bar, value);

    collectEntityInfo(state, dataset, row, column, bar);
}

private BaseValues calculateBaseValues(CategoryDataset dataset, Comparable group, int row, int column) {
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

private RectangleEdge determineBarBase(PlotOrientation orientation, double value, boolean inverted) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return (value > 0 && inverted) || (value <= 0 && !inverted) ? RectangleEdge.RIGHT : RectangleEdge.LEFT;
    } else {
        return (value > 0 && !inverted) || (value <= 0 && inverted) ? RectangleEdge.BOTTOM : RectangleEdge.TOP;
    }
}

private TranslatedValues calculateTranslatedValues(double value, BaseValues baseValues, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge location) {
    double translatedBase = rangeAxis.valueToJava2D(value > 0 ? baseValues.getPositiveBase() : baseValues.getNegativeBase(), dataArea, location);
    double translatedValue = rangeAxis.valueToJava2D(value > 0 ? baseValues.getPositiveBase() + value : baseValues.getNegativeBase() + value, dataArea, location);
    return new TranslatedValues(translatedBase, translatedValue);
}

private Rectangle2D createBarRectangle(PlotOrientation orientation, double barW0, TranslatedValues translatedValues, double barWidth) {
    double barL0 = Math.min(translatedValues.getBase(), translatedValues.getValue());
    double barLength = Math.max(Math.abs(translatedValues.getValue() - translatedValues.getBase()), getMinimumBarLength());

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

private static class BaseValues {
    private final double positiveBase;
    private final double negativeBase;

    public BaseValues(double positiveBase, double negativeBase) {
        this.positiveBase = positiveBase;
        this.negativeBase = negativeBase;
    }

    public double getPositiveBase() {
        return positiveBase;
    }

    public double getNegativeBase() {
        return negativeBase;
    }
}

private static class TranslatedValues {
    private final double base;
    private final double value;

    public TranslatedValues(double base, double value) {
        this.base = base;
        this.value = value;
    }

    public double getBase() {
        return base;
    }

    public double getValue() {
        return value;
    }
}