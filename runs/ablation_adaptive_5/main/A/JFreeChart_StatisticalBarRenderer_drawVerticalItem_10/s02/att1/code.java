protected void drawVerticalItem(Graphics2D g2,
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

    double[] barValues = calculateBarValues(meanValue.doubleValue());
    if (barValues == null) {
        return;
    }

    RectangleEdge domainAxisEdge = plot.getDomainAxisEdge();
    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    double barX = calculateBarX(
            state, dataArea, domainAxis, domainAxisEdge, visibleRow, column);

    Rectangle2D bar = createVerticalBar(
            state, dataArea, rangeAxis, rangeAxisEdge, barX,
            barValues[0], barValues[1]);

    drawBar(g2, state, bar, row, column);
    drawErrorIndicator(
            g2, dataset, rangeAxis, dataArea, rangeAxisEdge,
            bar, meanValue.doubleValue(), row, column);
    drawVerticalItemLabel(
            g2, dataset, plot, bar, barValues[1], row, column);
    addVerticalItemEntity(state, dataset, bar, row, column);
}

private double calculateBarX(CategoryItemRendererState state,
                             Rectangle2D dataArea,
                             CategoryAxis domainAxis,
                             RectangleEdge domainAxisEdge,
                             int visibleRow,
                             int column) {

    double barX = domainAxis.getCategoryStart(
            column, getColumnCount(), dataArea, domainAxisEdge);

    int seriesCount = state.getVisibleSeriesCount() >= 0
            ? state.getVisibleSeriesCount()
            : getRowCount();

    if (seriesCount <= 1) {
        return barX + visibleRow * state.getBarWidth();
    }

    double seriesGap = dataArea.getWidth() * getItemMargin()
            / (getColumnCount() * (seriesCount - 1));

    return barX + visibleRow * (state.getBarWidth() + seriesGap);
}

private double[] calculateBarValues(double value) {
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

    return new double[] {base, value};
}

private Rectangle2D createVerticalBar(CategoryItemRendererState state,
                                      Rectangle2D dataArea,
                                      ValueAxis rangeAxis,
                                      RectangleEdge rangeAxisEdge,
                                      double barX,
                                      double base,
                                      double value) {

    double translatedBase = rangeAxis.valueToJava2D(
            base, dataArea, rangeAxisEdge);
    double translatedValue = rangeAxis.valueToJava2D(
            value, dataArea, rangeAxisEdge);

    return new Rectangle2D.Double(
            barX,
            Math.min(translatedBase, translatedValue),
            state.getBarWidth(),
            Math.abs(translatedValue - translatedBase));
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
                                StatisticalCategoryDataset dataset,
                                ValueAxis rangeAxis,
                                Rectangle2D dataArea,
                                RectangleEdge rangeAxisEdge,
                                Rectangle2D bar,
                                double mean,
                                int row,
                                int column) {

    Number standardDeviation = dataset.getStdDevValue(row, column);
    if (standardDeviation == null) {
        return;
    }

    double delta = standardDeviation.doubleValue();
    double high = rangeAxis.valueToJava2D(
            mean + delta, dataArea, rangeAxisEdge);
    double low = rangeAxis.valueToJava2D(
            mean - delta, dataArea, rangeAxisEdge);
    double centerX = bar.getCenterX();

    Paint paint = errorIndicatorPaint != null
            ? errorIndicatorPaint
            : getItemOutlinePaint(row, column);
    Stroke stroke = errorIndicatorStroke != null
            ? errorIndicatorStroke
            : getItemOutlineStroke(row, column);

    g2.setPaint(paint);
    g2.setStroke(stroke);
    g2.draw(new Line2D.Double(centerX, low, centerX, high));
    g2.draw(new Line2D.Double(centerX - 5.0, high, centerX + 5.0, high));
    g2.draw(new Line2D.Double(centerX - 5.0, low, centerX + 5.0, low));
}

private void drawVerticalItemLabel(Graphics2D g2,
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

private void addVerticalItemEntity(CategoryItemRendererState state,
                                   StatisticalCategoryDataset dataset,
                                   Rectangle2D bar,
                                   int row,
                                   int column) {

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}