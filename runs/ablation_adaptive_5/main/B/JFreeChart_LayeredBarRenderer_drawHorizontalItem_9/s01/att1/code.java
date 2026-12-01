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

    double[] barValues = clipHorizontalBarValue(dataValue.doubleValue());
    if (barValues == null) {
        return;
    }

    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    double basePosition = rangeAxis.valueToJava2D(
            barValues[0], dataArea, rangeAxisEdge);
    double valuePosition = rangeAxis.valueToJava2D(
            barValues[1], dataArea, rangeAxisEdge);

    Rectangle2D bar = createHorizontalBar(
            state, dataArea, plot, domainAxis, row, column,
            basePosition, valuePosition);

    fillBar(g2, bar, row, column);
    drawBarOutline(g2, state, bar, row, column);
    drawHorizontalItemLabel(g2, dataset, plot, bar, row, column,
            basePosition > valuePosition);
    addHorizontalItemEntity(state, dataset, bar, row, column);
}

private double[] clipHorizontalBarValue(double value) {
    double lowerClip = getLowerClip();
    double upperClip = getUpperClip();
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

    return new double[] {base, value};
}

private Rectangle2D createHorizontalBar(CategoryItemRendererState state,
                                        Rectangle2D dataArea,
                                        CategoryPlot plot,
                                        CategoryAxis domainAxis,
                                        int row,
                                        int column,
                                        double basePosition,
                                        double valuePosition) {

    double barWidth = state.getBarWidth();
    double widthFactor = getSeriesBarWidth(row);
    if (Double.isNaN(widthFactor)) {
        widthFactor = 1.0;
    }

    double barHeight = widthFactor * barWidth;
    double categoryMiddle = domainAxis.getCategoryMiddle(
            column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    double barY = categoryMiddle - barHeight / 2.0;

    int seriesCount = getRowCount();
    double shift = 0.0;
    if (seriesCount > 1) {
        shift = barHeight * 0.20 / (seriesCount - 1);
    }

    int layer = seriesCount - 1 - row;
    barY += layer * shift;
    barHeight -= layer * shift * 2.0;

    return new Rectangle2D.Double(
            Math.min(basePosition, valuePosition),
            barY,
            Math.abs(valuePosition - basePosition),
            barHeight);
}

private void fillBar(Graphics2D g2,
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

private void drawHorizontalItemLabel(Graphics2D g2,
                                     CategoryDataset dataset,
                                     CategoryPlot plot,
                                     Rectangle2D bar,
                                     int row,
                                     int column,
                                     boolean negative) {

    CategoryItemLabelGenerator generator =
            getItemLabelGenerator(row, column);

    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                negative);
    }
}

private void addHorizontalItemEntity(CategoryItemRendererState state,
                                     CategoryDataset dataset,
                                     Rectangle2D bar,
                                     int row,
                                     int column) {

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}