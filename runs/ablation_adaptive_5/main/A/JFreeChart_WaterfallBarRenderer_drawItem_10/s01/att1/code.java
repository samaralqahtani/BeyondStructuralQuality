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
    double current = getCurrentValue(dataset.getValue(row, column), previous);
    double valueDifference = current - previous;

    state.setSeriesRunningTotal(current);

    Rectangle2D bar = createBar(
            state, dataArea, plot, domainAxis, rangeAxis, dataset,
            row, column, previous, current);

    Paint barPaint = getBarPaint(column, getColumnCount(), valueDifference);
    barPaint = transformGradientPaint(barPaint, bar);

    g2.setPaint(barPaint);
    g2.fill(bar);

    drawBarOutline(g2, state, bar, row, column);
    drawBarLabel(g2, dataset, plot, bar, row, column, valueDifference);
    addEntity(state, dataset, bar, row, column);
}

private double getPreviousValue(CategoryItemRendererState state,
                                CategoryDataset dataset,
                                int column) {
    return column == dataset.getColumnCount() - 1
            ? 0.0
            : state.getSeriesRunningTotal();
}

private double getCurrentValue(Number value, double previous) {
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
    double previousJava2D = rangeAxis.valueToJava2D(
            previous, dataArea, rangeAxisEdge);
    double currentJava2D = rangeAxis.valueToJava2D(
            current, dataArea, rangeAxisEdge);

    double start = Math.min(previousJava2D, currentJava2D);
    double length = Math.max(
            getMinimumBarLength(),
            Math.abs(currentJava2D - previousJava2D));

    Comparable seriesKey = dataset.getRowKey(row);
    Comparable categoryKey = dataset.getColumnKey(column);
    double categoryMiddle;

    if (plot.getOrientation() == PlotOrientation.HORIZONTAL) {
        categoryMiddle = domainAxis.getCategorySeriesMiddle(
                categoryKey,
                seriesKey,
                dataset,
                getItemMargin(),
                dataArea,
                RectangleEdge.LEFT);

        return new Rectangle2D.Double(
                start,
                categoryMiddle - state.getBarWidth() / 2.0,
                length,
                state.getBarWidth());
    }

    categoryMiddle = domainAxis.getCategorySeriesMiddle(
            categoryKey,
            seriesKey,
            dataset,
            getItemMargin(),
            dataArea,
            RectangleEdge.TOP);

    return new Rectangle2D.Double(
            categoryMiddle - state.getBarWidth() / 2.0,
            start,
            state.getBarWidth(),
            length);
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
                          double valueDifference) {
    CategoryItemLabelGenerator generator =
            getItemLabelGenerator(row, column);

    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(
                g2,
                dataset,
                row,
                column,
                plot,
                generator,
                bar,
                valueDifference < 0.0);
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