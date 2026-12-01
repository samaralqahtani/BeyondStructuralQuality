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

    double valueDifference = current - previous;
    Rectangle2D bar = createBar(
            state, dataArea, plot, domainAxis, rangeAxis, dataset,
            row, column, previous, current);

    Paint paint = getBarPaint(column, getColumnCount(), valueDifference);
    paint = transformGradientPaint(paint, bar);

    g2.setPaint(paint);
    g2.fill(bar);

    drawBarOutline(g2, state, row, column, bar);
    drawBarLabel(g2, plot, dataset, row, column, bar, valueDifference);
    addItemEntity(state, dataset, row, column, bar);
}

private double getPreviousValue(CategoryItemRendererState state,
                                CategoryDataset dataset,
                                int column) {
    return column == dataset.getColumnCount() - 1
            ? 0.0
            : state.getSeriesRunningTotal();
}

private double getCurrentValue(CategoryDataset dataset,
                               int row,
                               int column,
                               double previous) {
    Number value = dataset.getValue(row, column);
    return value == null ? 0.0 : previous + value.doubleValue();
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

    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    double java2DPrevious = rangeAxis.valueToJava2D(
            previous, dataArea, rangeAxisEdge);
    double java2DCurrent = rangeAxis.valueToJava2D(
            current, dataArea, rangeAxisEdge);

    if (java2DCurrent < java2DPrevious) {
        double temporary = java2DCurrent;
        java2DCurrent = java2DPrevious;
        java2DPrevious = temporary;
    }

    double barWidth = state.getBarWidth();
    double barLength = Math.max(
            getMinimumBarLength(),
            Math.abs(java2DCurrent - java2DPrevious));

    Comparable seriesKey = dataset.getRowKey(row);
    Comparable categoryKey = dataset.getColumnKey(column);
    PlotOrientation orientation = plot.getOrientation();

    if (orientation == PlotOrientation.HORIZONTAL) {
        double center = domainAxis.getCategorySeriesMiddle(
                categoryKey, seriesKey, dataset, getItemMargin(),
                dataArea, RectangleEdge.LEFT);

        return new Rectangle2D.Double(
                java2DPrevious,
                center - barWidth / 2.0,
                barLength,
                barWidth);
    }

    if (orientation == PlotOrientation.VERTICAL) {
        double center = domainAxis.getCategorySeriesMiddle(
                categoryKey, seriesKey, dataset, getItemMargin(),
                dataArea, RectangleEdge.TOP);

        return new Rectangle2D.Double(
                center - barWidth / 2.0,
                java2DPrevious,
                barWidth,
                barLength);
    }

    return new Rectangle2D.Double(0.0, 0.0, barWidth, barLength);
}

private Paint getBarPaint(int column,
                          int categoryCount,
                          double valueDifference) {
    if (column == 0) {
        return getFirstBarPaint();
    }
    if (column == categoryCount - 1 || valueDifference == 0.0) {
        return getLastBarPaint();
    }
    return valueDifference < 0.0
            ? getNegativeBarPaint()
            : getPositiveBarPaint();
}

private Paint transformGradientPaint(Paint paint, Rectangle2D bar) {
    if (paint instanceof GradientPaint
            && getGradientPaintTransformer() != null) {
        return getGradientPaintTransformer().transform(
                (GradientPaint) paint, bar);
    }
    return paint;
}

private void drawBarOutline(Graphics2D g2,
                            CategoryItemRendererState state,
                            int row,
                            int column,
                            Rectangle2D bar) {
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
                          CategoryPlot plot,
                          CategoryDataset dataset,
                          int row,
                          int column,
                          Rectangle2D bar,
                          double valueDifference) {
    CategoryItemLabelGenerator generator =
            getItemLabelGenerator(row, column);

    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(
                g2, dataset, row, column, plot, generator, bar,
                valueDifference < 0.0);
    }
}

private void addItemEntity(CategoryItemRendererState state,
                           CategoryDataset dataset,
                           int row,
                           int column,
                           Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}