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
    Rectangle2D bar = createBar(state, dataArea, plot, domainAxis,
            rangeAxis, dataset, row, column, previous, current);

    Paint paint = getWaterfallBarPaint(column, valueDifference);
    paintBar(g2, state, bar, paint, row, column);

    drawWaterfallItemLabel(g2, dataset, row, column, plot, bar,
            valueDifference);
    addWaterfallItemEntity(state, dataset, row, column, bar);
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

    RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();
    double java2DPrevious = rangeAxis.valueToJava2D(previous, dataArea,
            rangeAxisLocation);
    double java2DCurrent = rangeAxis.valueToJava2D(current, dataArea,
            rangeAxisLocation);

    double barStart = Math.min(java2DPrevious, java2DCurrent);
    double barLength = Math.max(getMinimumBarLength(),
            Math.abs(java2DCurrent - java2DPrevious));
    double barWidth = state.getBarWidth();

    Comparable seriesKey = dataset.getRowKey(row);
    Comparable categoryKey = dataset.getColumnKey(column);
    PlotOrientation orientation = plot.getOrientation();

    if (orientation == PlotOrientation.HORIZONTAL) {
        double barY = domainAxis.getCategorySeriesMiddle(categoryKey,
                seriesKey, dataset, getItemMargin(), dataArea,
                RectangleEdge.LEFT);
        return new Rectangle2D.Double(barStart, barY - barWidth / 2.0,
                barLength, barWidth);
    }

    if (orientation == PlotOrientation.VERTICAL) {
        double barX = domainAxis.getCategorySeriesMiddle(categoryKey,
                seriesKey, dataset, getItemMargin(), dataArea,
                RectangleEdge.TOP);
        return new Rectangle2D.Double(barX - barWidth / 2.0, barStart,
                barWidth, barLength);
    }

    return new Rectangle2D.Double(0.0, 0.0, barWidth, barLength);
}

private Paint getWaterfallBarPaint(int column, double valueDifference) {
    if (column == 0) {
        return getFirstBarPaint();
    }
    if (column == getColumnCount() - 1) {
        return getLastBarPaint();
    }
    if (valueDifference < 0.0) {
        return getNegativeBarPaint();
    }
    if (valueDifference > 0.0) {
        return getPositiveBarPaint();
    }
    return getLastBarPaint();
}

private void paintBar(Graphics2D g2,
                      CategoryItemRendererState state,
                      Rectangle2D bar,
                      Paint paint,
                      int row,
                      int column) {

    Paint transformedPaint = transformBarPaint(paint, bar);
    g2.setPaint(transformedPaint);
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

private Paint transformBarPaint(Paint paint, Rectangle2D bar) {
    if (getGradientPaintTransformer() != null
            && paint instanceof GradientPaint) {
        return getGradientPaintTransformer().transform(
                (GradientPaint) paint, bar);
    }
    return paint;
}

private void drawWaterfallItemLabel(Graphics2D g2,
                                    CategoryDataset dataset,
                                    int row,
                                    int column,
                                    CategoryPlot plot,
                                    Rectangle2D bar,
                                    double valueDifference) {
    CategoryItemLabelGenerator generator =
            getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                valueDifference < 0.0);
    }
}

private void addWaterfallItemEntity(CategoryItemRendererState state,
                                    CategoryDataset dataset,
                                    int row,
                                    int column,
                                    Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}