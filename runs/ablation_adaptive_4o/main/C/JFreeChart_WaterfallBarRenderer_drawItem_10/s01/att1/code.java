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

    double previous = calculatePreviousValue(state, dataset, column);
    double current = calculateCurrentValue(dataset, row, column, previous);
    state.setSeriesRunningTotal(current);

    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();

    double[] barBounds = calculateBarBounds(rangeAxis, dataArea, rangeAxisLocation, previous, current);
    double rectX = 0.0, rectY = 0.0, rectWidth = state.getBarWidth(), rectHeight = Math.max(getMinimumBarLength(), Math.abs(barBounds[1] - barBounds[0]));

    if (orientation == PlotOrientation.HORIZONTAL) {
        rectY = calculateHorizontalBarPosition(domainAxis, dataset, dataArea, row, column);
        rectX = barBounds[0];
        rectHeight = state.getBarWidth();
        rectY -= rectHeight / 2.0;
        rectWidth = Math.max(getMinimumBarLength(), Math.abs(barBounds[1] - barBounds[0]));
    } else if (orientation == PlotOrientation.VERTICAL) {
        rectX = calculateVerticalBarPosition(domainAxis, dataset, dataArea, row, column, rectWidth);
        rectY = barBounds[0];
    }

    Rectangle2D bar = new Rectangle2D.Double(rectX, rectY, rectWidth, rectHeight);
    Paint seriesPaint = determineBarPaint(column, dataset.getColumnCount(), current - previous);
    seriesPaint = applyGradientPaint(seriesPaint, bar);

    drawBar(g2, bar, seriesPaint);
    drawBarOutline(g2, state, row, column, bar);
    drawItemLabelIfVisible(g2, dataset, row, column, plot, bar, current - previous);
    addEntityIfRequired(state, dataset, row, column, bar);
}

private double calculatePreviousValue(CategoryItemRendererState state, CategoryDataset dataset, int column) {
    return (column == dataset.getColumnCount() - 1) ? 0.0 : state.getSeriesRunningTotal();
}

private double calculateCurrentValue(CategoryDataset dataset, int row, int column, double previous) {
    Number n = dataset.getValue(row, column);
    return (n != null) ? previous + n.doubleValue() : previous;
}

private double[] calculateBarBounds(ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge rangeAxisLocation, double previous, double current) {
    double j2dy0 = rangeAxis.valueToJava2D(previous, dataArea, rangeAxisLocation);
    double j2dy1 = rangeAxis.valueToJava2D(current, dataArea, rangeAxisLocation);
    if (j2dy1 < j2dy0) {
        double temp = j2dy1;
        j2dy1 = j2dy0;
        j2dy0 = temp;
    }
    return new double[]{j2dy0, j2dy1};
}

private double calculateHorizontalBarPosition(CategoryAxis domainAxis, CategoryDataset dataset, Rectangle2D dataArea, int row, int column) {
    Comparable seriesKey = dataset.getRowKey(row);
    Comparable categoryKey = dataset.getColumnKey(column);
    return domainAxis.getCategorySeriesMiddle(categoryKey, seriesKey, dataset, getItemMargin(), dataArea, RectangleEdge.LEFT);
}

private double calculateVerticalBarPosition(CategoryAxis domainAxis, CategoryDataset dataset, Rectangle2D dataArea, int row, int column, double rectWidth) {
    Comparable seriesKey = dataset.getRowKey(row);
    Comparable categoryKey = dataset.getColumnKey(column);
    double rectX = domainAxis.getCategorySeriesMiddle(categoryKey, seriesKey, dataset, getItemMargin(), dataArea, RectangleEdge.TOP);
    return rectX - rectWidth / 2.0;
}

private Paint determineBarPaint(int column, int categoryCount, double valDiff) {
    if (column == 0) {
        return getFirstBarPaint();
    } else if (column == categoryCount - 1) {
        return getLastBarPaint();
    } else if (valDiff < 0.0) {
        return getNegativeBarPaint();
    } else if (valDiff > 0.0) {
        return getPositiveBarPaint();
    } else {
        return getLastBarPaint();
    }
}

private Paint applyGradientPaint(Paint seriesPaint, Rectangle2D bar) {
    if (getGradientPaintTransformer() != null && seriesPaint instanceof GradientPaint) {
        GradientPaint gp = (GradientPaint) seriesPaint;
        return getGradientPaintTransformer().transform(gp, bar);
    }
    return seriesPaint;
}

private void drawBar(Graphics2D g2, Rectangle2D bar, Paint seriesPaint) {
    g2.setPaint(seriesPaint);
    g2.fill(bar);
}

private void drawBarOutline(Graphics2D g2, CategoryItemRendererState state, int row, int column, Rectangle2D bar) {
    if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        Stroke stroke = getItemOutlineStroke(row, column);
        Paint paint = getItemOutlinePaint(row, column);
        if (stroke != null && paint != null) {
            g2.setStroke(stroke);
            g2.setPaint(paint);
            g2.draw(bar);
        }
    }
}

private void drawItemLabelIfVisible(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar, double valDiff) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (valDiff < 0.0));
    }
}

private void addEntityIfRequired(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}