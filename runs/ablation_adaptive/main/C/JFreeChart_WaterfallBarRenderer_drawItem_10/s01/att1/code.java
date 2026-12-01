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
    double current = calculateCurrentValue(state, dataset, row, column, previous);

    int categoryCount = getColumnCount();
    PlotOrientation orientation = plot.getOrientation();

    double rectX = 0.0;
    double rectY = 0.0;

    RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();

    double[] barValues = calculateBarValues(rangeAxis, dataArea, rangeAxisLocation, previous, current);
    double rectWidth = state.getBarWidth();
    double rectHeight = calculateBarHeight(barValues[0], barValues[1]);

    Comparable seriesKey = dataset.getRowKey(row);
    Comparable categoryKey = dataset.getColumnKey(column);
    double[] rectValues = calculateRectValues(orientation, domainAxis, categoryKey, seriesKey, dataset, dataArea, rectWidth, barValues[0], barValues[1]);
    rectX = rectValues[0];
    rectY = rectValues[1];
    rectWidth = rectValues[2];
    rectHeight = rectValues[3];

    Rectangle2D bar = new Rectangle2D.Double(rectX, rectY, rectWidth, rectHeight);
    Paint seriesPaint = calculateSeriesPaint(column, categoryCount, current - previous);
    g2.setPaint(seriesPaint);
    g2.fill(bar);

    drawBarOutline(g2, row, column, state, bar);
    drawItemLabel(g2, dataset, row, column, plot, bar, current - previous);
    addItemEntity(state, dataset, row, column, bar);
}

private double calculatePreviousValue(CategoryItemRendererState state, CategoryDataset dataset, int column) {
    double previous = state.getSeriesRunningTotal();
    if (column == dataset.getColumnCount() - 1) {
        previous = 0.0;
    }
    return previous;
}

private double calculateCurrentValue(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, double previous) {
    double current = 0.0;
    Number n = dataset.getValue(row, column);
    if (n != null) {
        current = previous + n.doubleValue();
    }
    state.setSeriesRunningTotal(current);
    return current;
}

private double[] calculateBarValues(ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge rangeAxisLocation, double previous, double current) {
    double j2dy0 = rangeAxis.valueToJava2D(previous, dataArea, rangeAxisLocation);
    double j2dy1 = rangeAxis.valueToJava2D(current, dataArea, rangeAxisLocation);
    if (j2dy1 < j2dy0) {
        return new double[]{j2dy1, j2dy0};
    } else {
        return new double[]{j2dy0, j2dy1};
    }
}

private double calculateBarHeight(double j2dy0, double j2dy1) {
    return Math.max(getMinimumBarLength(), Math.abs(j2dy1 - j2dy0));
}

private double[] calculateRectValues(PlotOrientation orientation, CategoryAxis domainAxis, Comparable categoryKey, Comparable seriesKey, CategoryDataset dataset, Rectangle2D dataArea, double rectWidth, double j2dy0, double j2dy1) {
    double rectX = 0.0;
    double rectY = 0.0;
    double rectHeight = 0.0;
    if (orientation == PlotOrientation.HORIZONTAL) {
        rectY = domainAxis.getCategorySeriesMiddle(categoryKey, seriesKey, dataset, getItemMargin(), dataArea, RectangleEdge.LEFT);
        rectX = j2dy0;
        rectHeight = rectWidth;
        rectY = rectY - rectHeight / 2.0;
        rectWidth = Math.max(getMinimumBarLength(), Math.abs(j2dy1 - j2dy0));
    } else if (orientation == PlotOrientation.VERTICAL) {
        rectX = domainAxis.getCategorySeriesMiddle(categoryKey, seriesKey, dataset, getItemMargin(), dataArea, RectangleEdge.TOP);
        rectX = rectX - rectWidth / 2.0;
        rectY = j2dy0;
    }
    return new double[]{rectX, rectY, rectWidth, rectHeight};
}

private Paint calculateSeriesPaint(int column, int categoryCount, double valDiff) {
    Paint seriesPaint;
    if (column == 0) {
        seriesPaint = getFirstBarPaint();
    } else if (column == categoryCount - 1) {
        seriesPaint = getLastBarPaint();
    } else {
        seriesPaint = getBarPaintBasedOnValue(valDiff);
    }
    if (getGradientPaintTransformer() != null && seriesPaint instanceof GradientPaint) {
        GradientPaint gp = (GradientPaint) seriesPaint;
        seriesPaint = getGradientPaintTransformer().transform(gp, bar);
    }
    return seriesPaint;
}

private Paint getBarPaintBasedOnValue(double valDiff) {
    if (valDiff < 0.0) {
        return getNegativeBarPaint();
    } else if (valDiff > 0.0) {
        return getPositiveBarPaint();
    } else {
        return getLastBarPaint();
    }
}

private void drawBarOutline(Graphics2D g2, int row, int column, CategoryItemRendererState state, Rectangle2D bar) {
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

private void drawItemLabel(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar, double valDiff) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (valDiff < 0.0));
    }
}

private void addItemEntity(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}