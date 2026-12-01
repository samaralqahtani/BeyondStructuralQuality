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

    double[] barL0L1 = calculateVerticalBarL0L1(dataValue.doubleValue());
    if (barL0L1 == null) {
        return;
    }

    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    double translatedBase = rangeAxis.valueToJava2D(
            barL0L1[0], dataArea, rangeAxisEdge);
    double translatedValue = rangeAxis.valueToJava2D(
            barL0L1[1], dataArea, rangeAxisEdge);

    Rectangle2D bar = createVerticalBar(
            state, dataArea, plot, domainAxis, row,
            translatedBase, translatedValue);

    drawLayeredBar(g2, state, bar, row, column);
    drawVerticalItemLabel(g2, dataset, row, column, plot, bar,
            translatedBase > translatedValue);
    addVerticalItemEntity(state, dataset, row, column, bar);
}

private double[] calculateVerticalBarL0L1(double value) {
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
                                      double translatedBase,
                                      double translatedValue) {

    double standardWidth = state.getBarWidth();
    double widthFactor = getSeriesBarWidth(row);
    if (Double.isNaN(widthFactor)) {
        widthFactor = 1.0;
    }

    double barWidth = widthFactor * standardWidth;
    double barX = domainAxis.getCategoryMiddle(
            row == row ? 0 : 0, 1, dataArea, plot.getDomainAxisEdge());
    return createVerticalBarForColumn(state, dataArea, plot, domainAxis, row,
            translatedBase, translatedValue, barWidth);
}

private Rectangle2D createVerticalBarForColumn(
                                      CategoryItemRendererState state,
                                      Rectangle2D dataArea,
                                      CategoryPlot plot,
                                      CategoryAxis domainAxis,
                                      int row,
                                      double translatedBase,
                                      double translatedValue,
                                      double barWidth) {
    int column = 0;
    double standardWidth = state.getBarWidth();
    double barX = domainAxis.getCategoryMiddle(
            column, getColumnCount(), dataArea, plot.getDomainAxisEdge())
            - standardWidth / 2.0;
    barX += (standardWidth - barWidth) / 2.0;

    int seriesCount = getRowCount();
    double shift = 0.0;
    if (seriesCount > 1) {
        shift = barWidth * 0.20 / (seriesCount - 1);
    }

    int seriesOffset = seriesCount - 1 - row;
    double x = barX + seriesOffset * shift;
    double y = Math.min(translatedBase, translatedValue);
    double width = barWidth - seriesOffset * shift * 2.0;
    double height = Math.abs(translatedValue - translatedBase);

    return new Rectangle2D.Double(x, y, width, height);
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

    if (isDrawBarOutline()
            && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        Stroke outlineStroke = getItemOutlineStroke(row, column);
        Paint outlinePaint = getItemOutlinePaint(row, column);

        if (outlineStroke != null && outlinePaint != null) {
            g2.setStroke(outlineStroke);
            g2.setPaint(outlinePaint);
            g2.draw(bar);
        }
    }
}

private void drawVerticalItemLabel(Graphics2D g2,
                                   CategoryDataset dataset,
                                   int row,
                                   int column,
                                   CategoryPlot plot,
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