protected void drawHorizontalItem(Graphics2D g2,
                                  CategoryItemRendererState state,
                                  Rectangle2D dataArea,
                                  CategoryPlot plot,
                                  CategoryAxis domainAxis,
                                  ValueAxis rangeAxis,
                                  StatisticalCategoryDataset dataset,
                                  int visibleRow,
                                  int row,
                                  int column) {

    Number meanValue = dataset.getMeanValue(row, column);
    if (meanValue == null) {
        return;
    }

    ClippedBarValue clippedValue = clipBarValue(meanValue.doubleValue());
    if (clippedValue == null) {
        return;
    }

    double barY = calculateHorizontalBarY(
            state, dataArea, plot, domainAxis, visibleRow, column);
    Rectangle2D bar = createHorizontalBar(
            state, dataArea, plot, rangeAxis, barY, clippedValue);

    drawBar(g2, state, bar, row, column);
    drawErrorIndicator(
            g2, dataArea, plot, rangeAxis, dataset, meanValue.doubleValue(),
            barY, state.getBarWidth(), row, column);
    drawHorizontalItemLabel(
            g2, dataset, plot, bar, clippedValue.value, row, column);
    addEntity(state, dataset, bar, row, column);
}

private double calculateHorizontalBarY(CategoryItemRendererState state,
                                       Rectangle2D dataArea,
                                       CategoryPlot plot,
                                       CategoryAxis domainAxis,
                                       int visibleRow,
                                       int column) {

    double barY = domainAxis.getCategoryStart(
            column, getColumnCount(), dataArea, plot.getDomainAxisEdge());

    int seriesCount = state.getVisibleSeriesCount() >= 0
            ? state.getVisibleSeriesCount()
            : getRowCount();

    if (seriesCount <= 1) {
        return barY + visibleRow * state.getBarWidth();
    }

    double seriesGap = dataArea.getHeight() * getItemMargin()
            / (getColumnCount() * (seriesCount - 1));
    return barY + visibleRow * (state.getBarWidth() + seriesGap);
}

private ClippedBarValue clipBarValue(double value) {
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

    return new ClippedBarValue(base, value);
}

private Rectangle2D createHorizontalBar(CategoryItemRendererState state,
                                        Rectangle2D dataArea,
                                        CategoryPlot plot,
                                        ValueAxis rangeAxis,
                                        double barY,
                                        ClippedBarValue clippedValue) {

    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    double translatedBase = rangeAxis.valueToJava2D(
            clippedValue.base, dataArea, rangeAxisEdge);
    double translatedValue = rangeAxis.valueToJava2D(
            clippedValue.value, dataArea, rangeAxisEdge);

    return new Rectangle2D.Double(
            Math.min(translatedBase, translatedValue),
            barY,
            Math.abs(translatedValue - translatedBase),
            state.getBarWidth());
}

private void drawBar(Graphics2D g2,
                     CategoryItemRendererState state,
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

    if (!isDrawBarOutline()
            || state.getBarWidth() <= BAR_OUTLINE_WIDTH_THRESHOLD) {
        return;
    }

    Stroke outlineStroke = getItemOutlineStroke(row, column);
    Paint outlinePaint = getItemOutlinePaint(row, column);
    if (outlineStroke == null || outlinePaint == null) {
        return;
    }

    g2.setStroke(outlineStroke);
    g2.setPaint(outlinePaint);
    g2.draw(bar);
}

private void drawErrorIndicator(Graphics2D g2,
                                Rectangle2D dataArea,
                                CategoryPlot plot,
                                ValueAxis rangeAxis,
                                StatisticalCategoryDataset dataset,
                                double meanValue,
                                double barY,
                                double barHeight,
                                int row,
                                int column) {

    Number standardDeviation = dataset.getStdDevValue(row, column);
    if (standardDeviation == null) {
        return;
    }

    double delta = standardDeviation.doubleValue();
    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    double highValue = rangeAxis.valueToJava2D(
            meanValue + delta, dataArea, rangeAxisEdge);
    double lowValue = rangeAxis.valueToJava2D(
            meanValue - delta, dataArea, rangeAxisEdge);

    g2.setPaint(errorIndicatorPaint != null
            ? errorIndicatorPaint
            : getItemOutlinePaint(row, column));
    g2.setStroke(errorIndicatorStroke != null
            ? errorIndicatorStroke
            : getItemOutlineStroke(row, column));

    double centerY = barY + barHeight / 2.0;
    double capTop = barY + barHeight * 0.25;
    double capBottom = barY + barHeight * 0.75;

    g2.draw(new Line2D.Double(lowValue, centerY, highValue, centerY));
    g2.draw(new Line2D.Double(highValue, capTop, highValue, capBottom));
    g2.draw(new Line2D.Double(lowValue, capTop, lowValue, capBottom));
}

private void drawHorizontalItemLabel(Graphics2D g2,
                                     StatisticalCategoryDataset dataset,
                                     CategoryPlot plot,
                                     Rectangle2D bar,
                                     double value,
                                     int row,
                                     int column) {

    CategoryItemLabelGenerator generator =
            getItemLabelGenerator(row, column);

    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(
                g2, dataset, row, column, plot, generator, bar, value < 0.0);
    }
}

private void addEntity(CategoryItemRendererState state,
                       StatisticalCategoryDataset dataset,
                       Rectangle2D bar,
                       int row,
                       int column) {

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private static final class ClippedBarValue {

    private final double base;
    private final double value;

    private ClippedBarValue(double base, double value) {
        this.base = base;
        this.value = value;
    }
}