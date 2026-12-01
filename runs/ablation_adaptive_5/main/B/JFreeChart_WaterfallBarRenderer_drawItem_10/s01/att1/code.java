public void drawItem(Graphics2D g2,
                     CategoryItemRendererState state,
                     Rectangle2D dataArea,
                     CategoryPlot plot,
                     CategoryAxis domainAxis,
                     ValueAxis rangeAxis,
                     CategoryDataset dataset,
                     int row,
                     int column,
                     int pass) {

    double previous = getPreviousValue(state, dataset, column);
    double current = getCurrentValue(dataset, row, column, previous);
    state.setSeriesRunningTotal(current);

    double difference = current - previous;
    Rectangle2D bar = createBar(state, dataArea, plot, domainAxis,
            rangeAxis, dataset, row, column, previous, current);

    Paint paint = getWaterfallPaint(column, getColumnCount(), difference);
    paint = transformPaint(paint, bar);
    g2.setPaint(paint);
    g2.fill(bar);

    drawBarOutline(g2, state, bar, row, column);
    drawBarLabel(g2, dataset, plot, bar, row, column, difference);
    addEntity(state, dataset, bar, row, column);
}

private double getPreviousValue(CategoryItemRendererState state,
                                CategoryDataset dataset,
                                int column) {
    if (column == dataset.getColumnCount() - 1) {
        return 0.0;
    }
    return state.getSeriesRunningTotal();
}

private double getCurrentValue(CategoryDataset dataset,
                               int row,
                               int column,
                               double previous) {
    Number value = dataset.getValue(row, column);
    if (value == null) {
        return 0.0;
    }
    return previous + value.doubleValue();
}

private Rectangle2D createBar(CategoryItemRendererState state,
                              Rectangle2D dataArea,
                              CategoryPlot plot,
                              CategoryAxis domainAxis,
                              ValueAxis rangeAxis,
                              CategoryDataset dataset,
                              int row,
                              int column,
                              double previous,
                              double current) {

    RectangleEdge rangeEdge = plot.getRangeAxisEdge();
    double java2DPrevious = rangeAxis.valueToJava2D(
            previous, dataArea, rangeEdge);
    double java2DCurrent = rangeAxis.valueToJava2D(
            current, dataArea, rangeEdge);

    double lower = Math.min(java2DPrevious, java2DCurrent);
    double length = Math.max(getMinimumBarLength(),
            Math.abs(java2DCurrent - java2DPrevious));

    Comparable seriesKey = dataset.getRowKey(row);
    Comparable categoryKey = dataset.getColumnKey(column);
    PlotOrientation orientation = plot.getOrientation();

    if (orientation == PlotOrientation.HORIZONTAL) {
        double middle = domainAxis.getCategorySeriesMiddle(
                categoryKey, seriesKey, dataset, getItemMargin(),
                dataArea, RectangleEdge.LEFT);
        double barWidth = state.getBarWidth();
        return new Rectangle2D.Double(
                lower, middle - barWidth / 2.0, length, barWidth);
    }

    double middle = domainAxis.getCategorySeriesMiddle(
            categoryKey, seriesKey, dataset, getItemMargin(),
            dataArea, RectangleEdge.TOP);
    double barWidth = state.getBarWidth();
    return new Rectangle2D.Double(
            middle - barWidth / 2.0, lower, barWidth, length);
}

private Paint getWaterfallPaint(int column,
                                int categoryCount,
                                double difference) {
    if (column == 0) {
        return getFirstBarPaint();
    }
    if (column == categoryCount - 1) {
        return getLastBarPaint();
    }
    if (difference < 0.0) {
        return getNegativeBarPaint();
    }
    if (difference > 0.0) {
        return getPositiveBarPaint();
    }
    return getLastBarPaint();
}

private Paint transformPaint(Paint paint, Rectangle2D bar) {
    if (paint instanceof GradientPaint
            && getGradientPaintTransformer() != null) {
        return getGradientPaintTransformer().transform(
                (GradientPaint) paint, bar);
    }
    return paint;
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
    if (stroke != null && paint != null) {
        g2.setStroke(stroke);
        g2.setPaint(paint);
        g2.draw(bar);
    }
}

private void drawBarLabel(Graphics2D g2,
                          CategoryDataset dataset,
                          CategoryPlot plot,
                          Rectangle2D bar,
                          int row,
                          int column,
                          double difference) {
    CategoryItemLabelGenerator generator =
            getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                difference < 0.0);
    }
}

private void addEntity(CategoryItemRendererState state,
                       CategoryDataset dataset,
                       Rectangle2D bar,
                       int row,
                       int column) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}