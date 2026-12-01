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

    double[] barRange = calculateVerticalBarRange(meanValue.doubleValue());
    if (barRange == null) {
        return;
    }

    double rectX = calculateVerticalBarX(state, dataArea, plot, domainAxis,
            visibleRow, column);
    double rectWidth = state.getBarWidth();

    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    double translatedBase = rangeAxis.valueToJava2D(barRange[0], dataArea,
            rangeAxisEdge);
    double translatedValue = rangeAxis.valueToJava2D(barRange[1], dataArea,
            rangeAxisEdge);

    Rectangle2D bar = new Rectangle2D.Double(
            rectX,
            Math.min(translatedBase, translatedValue),
            rectWidth,
            Math.abs(translatedValue - translatedBase));

    drawVerticalBar(g2, state, bar, row, column);
    drawVerticalErrorIndicator(g2, dataArea, rangeAxis, rangeAxisEdge,
            dataset, meanValue.doubleValue(), row, column, rectX, rectWidth);
    drawVerticalItemLabel(g2, dataset, plot, bar, row, column, barRange[1]);
    addVerticalItemEntity(state, dataset, bar, row, column);
}

private double calculateVerticalBarX(CategoryItemRendererState state,
                                     Rectangle2D dataArea,
                                     CategoryPlot plot,
                                     CategoryAxis domainAxis,
                                     int visibleRow,
                                     int column) {

    double rectX = domainAxis.getCategoryStart(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge());

    int seriesCount = state.getVisibleSeriesCount();
    if (seriesCount < 0) {
        seriesCount = getRowCount();
    }

    double seriesOffset = state.getBarWidth();
    if (seriesCount > 1) {
        seriesOffset += dataArea.getWidth() * getItemMargin()
                / (getColumnCount() * (seriesCount - 1));
    }
    return rectX + visibleRow * seriesOffset;
}

private double[] calculateVerticalBarRange(double value) {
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

private void drawVerticalBar(Graphics2D g2,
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

private void drawVerticalErrorIndicator(Graphics2D g2,
                                        Rectangle2D dataArea,
                                        ValueAxis rangeAxis,
                                        RectangleEdge rangeAxisEdge,
                                        StatisticalCategoryDataset dataset,
                                        double meanValue,
                                        int row,
                                        int column,
                                        double rectX,
                                        double rectWidth) {

    Number deviation = dataset.getStdDevValue(row, column);
    if (deviation == null) {
        return;
    }

    double valueDelta = deviation.doubleValue();
    double highValue = rangeAxis.valueToJava2D(meanValue + valueDelta,
            dataArea, rangeAxisEdge);
    double lowValue = rangeAxis.valueToJava2D(meanValue - valueDelta,
            dataArea, rangeAxisEdge);
    double centerX = rectX + rectWidth / 2.0;

    Paint paint = this.errorIndicatorPaint;
    if (paint == null) {
        paint = getItemOutlinePaint(row, column);
    }
    g2.setPaint(paint);

    Stroke stroke = this.errorIndicatorStroke;
    if (stroke == null) {
        stroke = getItemOutlineStroke(row, column);
    }
    g2.setStroke(stroke);

    g2.draw(new Line2D.Double(centerX, lowValue, centerX, highValue));
    g2.draw(new Line2D.Double(centerX - 5.0, highValue,
            centerX + 5.0, highValue));
    g2.draw(new Line2D.Double(centerX - 5.0, lowValue,
            centerX + 5.0, lowValue));
}

private void drawVerticalItemLabel(Graphics2D g2,
                                   StatisticalCategoryDataset dataset,
                                   CategoryPlot plot,
                                   Rectangle2D bar,
                                   int row,
                                   int column,
                                   double value) {

    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                value < 0.0);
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