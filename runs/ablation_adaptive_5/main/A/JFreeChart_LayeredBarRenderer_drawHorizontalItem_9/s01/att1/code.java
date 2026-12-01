protected void drawHorizontalItem(Graphics2D g2,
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

    ClippedValues values = clipHorizontalValues(dataValue.doubleValue());
    if (values == null) {
        return;
    }

    RectangleEdge rangeEdge = plot.getRangeAxisEdge();
    double translatedBase = rangeAxis.valueToJava2D(
            values.base, dataArea, rangeEdge);
    double translatedValue = rangeAxis.valueToJava2D(
            values.value, dataArea, rangeEdge);

    Rectangle2D bar = createHorizontalBar(
            state, dataArea, plot, domainAxis, row, column,
            translatedBase, translatedValue);

    drawBarFill(g2, bar, row, column);
    drawBarOutline(g2, state, bar, row, column);
    drawBarLabel(g2, dataset, plot, bar, row, column,
            translatedBase > translatedValue);
    addBarEntity(state, dataset, bar, row, column);
}

private ClippedValues clipHorizontalValues(double value) {
    double lowerClip = getLowerClip();
    double upperClip = getUpperClip();
    double base = 0.0;

    if (upperClip <= 0.0) {
        if (value >= upperClip) {
            return null;
        }
        base = upperClip;
        value = Math.max(value, lowerClip);
    } else if (lowerClip <= 0.0) {
        value = Math.max(lowerClip, Math.min(value, upperClip));
    } else {
        if (value <= lowerClip) {
            return null;
        }
        base = lowerClip;
        value = Math.min(value, upperClip);
    }

    return new ClippedValues(base, value);
}

private Rectangle2D createHorizontalBar(CategoryItemRendererState state,
                                        Rectangle2D dataArea,
                                        CategoryPlot plot,
                                        CategoryAxis domainAxis,
                                        int row,
                                        int column,
                                        double translatedBase,
                                        double translatedValue) {

    double barWidth = state.getBarWidth();
    double categoryMiddle = domainAxis.getCategoryMiddle(
            column, getColumnCount(), dataArea, plot.getDomainAxisEdge());

    double widthFactor = getBarWidthFactor(row);
    double barHeight = widthFactor * barWidth;
    double barY = categoryMiddle - barWidth / 2.0
            + (1.0 - widthFactor) * barWidth / 2.0;

    int seriesCount = getRowCount();
    double shift = seriesCount > 1
            ? barHeight * 0.20 / (seriesCount - 1)
            : 0.0;
    double seriesOffset = (seriesCount - 1 - row) * shift;

    return new Rectangle2D.Double(
            Math.min(translatedBase, translatedValue),
            barY + seriesOffset,
            Math.abs(translatedValue - translatedBase),
            barHeight - seriesOffset * 2.0);
}

private double getBarWidthFactor(int row) {
    double seriesBarWidth = getSeriesBarWidth(row);
    return Double.isNaN(seriesBarWidth) ? 1.0 : seriesBarWidth;
}

private void drawBarFill(Graphics2D g2,
                         Rectangle2D bar,
                         int row,
                         int column) {

    Paint paint = getItemPaint(row, column);
    GradientPaintTransformer transformer = getGradientPaintTransformer();

    if (transformer != null && paint instanceof GradientPaint) {
        paint = transformer.transform((GradientPaint) paint, bar);
    }

    g2.setPaint(paint);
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

private static final class ClippedValues {
    private final double base;
    private final double value;

    private ClippedValues(double base, double value) {
        this.base = base;
        this.value = value;
    }
}