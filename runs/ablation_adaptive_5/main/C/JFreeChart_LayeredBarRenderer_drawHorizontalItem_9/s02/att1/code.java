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

    double[] barValues = clipHorizontalBar(dataValue.doubleValue());
    if (barValues == null) {
        return;
    }

    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    double translatedBase = rangeAxis.valueToJava2D(
            barValues[0], dataArea, rangeAxisEdge);
    double translatedValue = rangeAxis.valueToJava2D(
            barValues[1], dataArea, rangeAxisEdge);

    Rectangle2D bar = createHorizontalBar(
            state, dataArea, plot, domainAxis, row, column,
            translatedBase, translatedValue);

    drawLayeredBar(g2, state, bar, row, column);
    drawHorizontalItemLabel(g2, dataset, plot, bar, row, column,
            translatedBase > translatedValue);
    addHorizontalItemEntity(state, dataset, bar, row, column);
}

private double[] clipHorizontalBar(double value) {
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
                                        double translatedBase,
                                        double translatedValue) {

    double barWidth = state.getBarWidth();
    double categoryMiddle = domainAxis.getCategoryMiddle(
            column, getColumnCount(), dataArea, plot.getDomainAxisEdge());

    double widthFactor = getSeriesBarWidth(row);
    if (Double.isNaN(widthFactor)) {
        widthFactor = 1.0;
    }

    double barHeight = widthFactor * barWidth;
    double barY = categoryMiddle - barHeight / 2.0;

    int seriesCount = getRowCount();
    double shift = 0.0;
    if (seriesCount > 1) {
        shift = barHeight * 0.20 / (seriesCount - 1);
    }

    int layer = seriesCount - 1 - row;
    double layerOffset = layer * shift;

    return new Rectangle2D.Double(
            Math.min(translatedBase, translatedValue),
            barY + layerOffset,
            Math.abs(translatedValue - translatedBase),
            barHeight - layerOffset * 2.0);
}

private void drawLayeredBar(Graphics2D g2,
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
    if (outlineStroke != null && outlinePaint != null) {
        g2.setStroke(outlineStroke);
        g2.setPaint(outlinePaint);
        g2.draw(bar);
    }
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