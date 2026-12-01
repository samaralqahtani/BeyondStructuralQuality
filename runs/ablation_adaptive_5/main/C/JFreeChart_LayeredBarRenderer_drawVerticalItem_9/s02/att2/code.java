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

    double[] barValues = getClippedVerticalBarValues(
            dataValue.doubleValue());
    if (barValues == null) {
        return;
    }

    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    double translatedBase = rangeAxis.valueToJava2D(
            barValues[0], dataArea, rangeAxisEdge);
    double translatedValue = rangeAxis.valueToJava2D(
            barValues[1], dataArea, rangeAxisEdge);

    Rectangle2D bar = createVerticalBar(
            state, dataArea, plot, domainAxis, row, column,
            translatedBase, translatedValue);

    paintVerticalBar(g2, state, bar, row, column);
    drawVerticalItemLabel(g2, dataset, plot, row, column, bar,
            translatedBase > translatedValue);
    addVerticalItemEntity(state, dataset, row, column, bar);
}

private double[] getClippedVerticalBarValues(double value) {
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

private Rectangle2D createVerticalBar(CategoryItemRendererState state,
                                      Rectangle2D dataArea,
                                      CategoryPlot plot,
                                      CategoryAxis domainAxis,
                                      int row,
                                      int column,
                                      double translatedBase,
                                      double translatedValue) {

    double standardWidth = state.getBarWidth();
    double widthFactor = getSeriesBarWidth(row);
    if (Double.isNaN(widthFactor)) {
        widthFactor = 1.0;
    }

    double barWidth = widthFactor * standardWidth;
    double barX = domainAxis.getCategoryMiddle(
            column, getColumnCount(), dataArea, plot.getDomainAxisEdge())
            - standardWidth / 2.0;
    barX += (standardWidth - barWidth) / 2.0;

    int seriesCount = getRowCount();
    double seriesOffset = calculateVerticalSeriesOffset(
            row, seriesCount, barWidth);

    return new Rectangle2D.Double(
            barX + seriesOffset,
            Math.min(translatedBase, translatedValue),
            barWidth - 2.0 * seriesOffset,
            Math.abs(translatedValue - translatedBase));
}

private double calculateVerticalSeriesOffset(int row,
                                             int seriesCount,
                                             double barWidth) {
    if (seriesCount <= 1) {
        return 0.0;
    }

    double shift = barWidth * 0.20 / (seriesCount - 1);
    return (seriesCount - 1 - row) * shift;
}

private void paintVerticalBar(Graphics2D g2,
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

    if (isDrawBarOutline()
            && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        drawVerticalBarOutline(g2, bar, row, column);
    }
}

private void drawVerticalBarOutline(Graphics2D g2,
                                    Rectangle2D bar,
                                    int row,
                                    int column) {
    Stroke outlineStroke = getItemOutlineStroke(row, column);
    Paint outlinePaint = getItemOutlinePaint(row, column);

    if (outlineStroke != null && outlinePaint != null) {
        g2.setStroke(outlineStroke);
        g2.setPaint(outlinePaint);
        g2.draw(bar);
    }
}

private void drawVerticalItemLabel(Graphics2D g2,
                                   CategoryDataset dataset,
                                   CategoryPlot plot,
                                   int row,
                                   int column,
                                   Rectangle2D bar,
                                   boolean negative) {

    CategoryItemLabelGenerator generator =
            getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                negative);
    }
}

private void addVerticalItemEntity(CategoryItemRendererState state,
                                   CategoryDataset dataset,
                                   int row,
                                   int column,
                                   Rectangle2D bar) {

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}