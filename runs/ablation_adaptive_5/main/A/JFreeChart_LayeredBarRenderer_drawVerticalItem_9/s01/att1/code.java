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

    BarValues values = clipBarValues(dataValue.doubleValue());
    if (values == null) {
        return;
    }

    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    double translatedBase = rangeAxis.valueToJava2D(
            values.base, dataArea, rangeAxisEdge);
    double translatedValue = rangeAxis.valueToJava2D(
            values.value, dataArea, rangeAxisEdge);

    Rectangle2D bar = createVerticalBar(
            state, dataArea, plot, domainAxis, row, column,
            translatedBase, translatedValue);

    drawBar(g2, bar, row, column);
    drawBarOutline(g2, state, bar, row, column);
    drawBarLabel(g2, dataset, plot, bar, row, column,
            translatedBase > translatedValue);
    addBarEntity(state, dataset, bar, row, column);
}

private BarValues clipBarValues(double value) {
    double lowerClip = getLowerClip();
    double upperClip = getUpperClip();

    if (upperClip <= 0.0) {
        if (value >= upperClip) {
            return null;
        }
        return new BarValues(upperClip, Math.max(value, lowerClip));
    }

    if (lowerClip <= 0.0) {
        return new BarValues(
                0.0,
                Math.max(lowerClip, Math.min(value, upperClip)));
    }

    if (value <= lowerClip) {
        return null;
    }

    return new BarValues(lowerClip, Math.min(value, upperClip));
}

private Rectangle2D createVerticalBar(CategoryItemRendererState state,
                                      Rectangle2D dataArea,
                                      CategoryPlot plot,
                                      CategoryAxis domainAxis,
                                      int row,
                                      int column,
                                      double translatedBase,
                                      double translatedValue) {

    double standardWidth = state.getBarWidth();
    double widthFactor = getSeriesWidthFactor(row);
    double barWidth = widthFactor * standardWidth;

    double barX = domainAxis.getCategoryMiddle(
            column,
            getColumnCount(),
            dataArea,
            plot.getDomainAxisEdge());

    barX -= standardWidth / 2.0;
    barX += (1.0 - widthFactor) * standardWidth / 2.0;

    int seriesCount = getRowCount();
    double shift = calculateSeriesShift(barWidth, seriesCount);
    double seriesOffset = (seriesCount - 1 - row) * shift;

    double barY = Math.min(translatedBase, translatedValue);
    double barHeight = Math.abs(translatedValue - translatedBase);

    return new Rectangle2D.Double(
            barX + seriesOffset,
            barY,
            barWidth - 2.0 * seriesOffset,
            barHeight);
}

private double getSeriesWidthFactor(int row) {
    double seriesBarWidth = getSeriesBarWidth(row);
    return Double.isNaN(seriesBarWidth) ? 1.0 : seriesBarWidth;
}

private double calculateSeriesShift(double barWidth, int seriesCount) {
    return seriesCount > 1
            ? barWidth * 0.20 / (seriesCount - 1)
            : 0.0;
}

private void drawBar(Graphics2D g2,
                     Rectangle2D bar,
                     int row,
                     int column) {

    Paint itemPaint = getItemPaint(row, column);
    GradientPaintTransformer transformer = getGradientPaintTransformer();

    if (transformer != null && itemPaint instanceof GradientPaint) {
        itemPaint = transformer.transform((GradientPaint) itemPaint, bar);
    }

    g2.setPaint(itemPaint);
    g2.fill(bar);
}

private void drawBarOutline(Graphics2D g2,
                            CategoryItemRendererState state,
                            Rectangle2D bar,
                            int row,
                            int column) {

    if (!isDrawBarOutline()
            || state.getBarWidth() <= BAR_OUTLINE_WIDTH_THRESHOLD) {
        return;
    }

    Stroke stroke = getItemOutlineStroke(row, column);
    Paint paint = getItemOutlinePaint(row, column);
    if (stroke == null || paint == null) {
        return;
    }

    g2.setStroke(stroke);
    g2.setPaint(paint);
    g2.draw(bar);
}

private void drawBarLabel(Graphics2D g2,
                          CategoryDataset dataset,
                          CategoryPlot plot,
                          Rectangle2D bar,
                          int row,
                          int column,
                          boolean negative) {

    CategoryItemLabelGenerator generator =
            getItemLabelGenerator(row, column);

    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(
                g2, dataset, row, column, plot, generator, bar, negative);
    }
}

private void addBarEntity(CategoryItemRendererState state,
                          CategoryDataset dataset,
                          Rectangle2D bar,
                          int row,
                          int column) {

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private static final class BarValues {

    private final double base;
    private final double value;

    private BarValues(double base, double value) {
        this.base = base;
        this.value = value;
    }
}