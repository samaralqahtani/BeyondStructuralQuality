private static final class VerticalBarValues {

    private final double base;
    private final double value;

    private VerticalBarValues(double base, double value) {
        this.base = base;
        this.value = value;
    }
}

protected void drawVerticalItem(Graphics2D g2,
                                CategoryItemRendererState state,
                                Rectangle2D dataArea,
                                CategoryPlot plot,
                                CategoryAxis domainAxis,
                                ValueAxis rangeAxis,
                                CategoryDataset dataset,
                                int row,
                                int column) {

    Number dataValue = dataset.getValue(row, column);
    if (dataValue == null) {
        return;
    }

    VerticalBarValues values = getVerticalBarValues(
            dataValue.doubleValue(), getLowerClip(), getUpperClip());
    if (values == null) {
        return;
    }

    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    double translatedBase = rangeAxis.valueToJava2D(
            values.base, dataArea, rangeAxisEdge);
    double translatedValue = rangeAxis.valueToJava2D(
            values.value, dataArea, rangeAxisEdge);

    Rectangle2D bar = createVerticalBar(
            state, dataArea, plot, domainAxis, row,
            translatedBase, translatedValue);

    paintVerticalBar(g2, state, bar, row, column);
    drawVerticalItemLabel(g2, dataset, plot, row, column, bar,
            translatedBase > translatedValue);
    addVerticalItemEntity(state, dataset, row, column, bar);
}

private VerticalBarValues getVerticalBarValues(double value,
                                               double lowerClip,
                                               double upperClip) {

    double base = 0.0;

    if (upperClip <= 0.0) {
        if (value >= upperClip) {
            return null;
        }
        base = upperClip;
        value = Math.max(value, lowerClip);
    }
    else if (lowerClip <= 0.0) {
        value = Math.max(lowerClip, Math.min(value, upperClip));
    }
    else {
        if (value <= lowerClip) {
            return null;
        }
        base = lowerClip;
        value = Math.min(value, upperClip);
    }

    return new VerticalBarValues(base, value);
}

private Rectangle2D createVerticalBar(CategoryItemRendererState state,
                                      Rectangle2D dataArea,
                                      CategoryPlot plot,
                                      CategoryAxis domainAxis,
                                      int row,
                                      double translatedBase,
                                      double translatedValue) {

    double standardWidth = state.getBarWidth();
    double widthFactor = getSeriesBarWidth(row);
    if (Double.isNaN(widthFactor)) {
        widthFactor = 1.0;
    }

    double barWidth = widthFactor * standardWidth;
    double barX = domainAxis.getCategoryMiddle(
            row < 0 ? 0 : 0, getColumnCount(), dataArea,
            plot.getDomainAxisEdge());
    return createVerticalBarForColumn(state, dataArea, plot, domainAxis,
            row, barWidth, standardWidth, translatedBase, translatedValue);
}

private Rectangle2D createVerticalBarForColumn(
                                      CategoryItemRendererState state,
                                      Rectangle2D dataArea,
                                      CategoryPlot plot,
                                      CategoryAxis domainAxis,
                                      int row,
                                      double barWidth,
                                      double standardWidth,
                                      double translatedBase,
                                      double translatedValue) {
    throw new UnsupportedOperationException();
}