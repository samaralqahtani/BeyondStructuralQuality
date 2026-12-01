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

    RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();

    double j2dy0 = rangeAxis.valueToJava2D(previous, dataArea, rangeAxisLocation);
    double j2dy1 = rangeAxis.valueToJava2D(current, dataArea, rangeAxisLocation);

    double valDiff = current - previous;
    if (j2dy1 < j2dy0) {
        double temp = j2dy1;
        j2dy1 = j2dy0;
        j2dy0 = temp;
    }

    double rectWidth = state.getBarWidth();
    double rectHeight = Math.max(getMinimumBarLength(), Math.abs(j2dy1 - j2dy0));

    Comparable seriesKey = dataset.getRowKey(row);
    Comparable categoryKey = dataset.getColumnKey(column);

    Rectangle2D bar = calculateBar(orientation, domainAxis, dataArea, seriesKey, categoryKey, dataset, j2dy0, j2dy1, rectWidth, rectHeight, state);

    Paint seriesPaint = determineSeriesPaint(column, categoryCount, valDiff);

    if (getGradientPaintTransformer() != null && seriesPaint instanceof GradientPaint) {
        GradientPaint gp = (GradientPaint) seriesPaint;
        seriesPaint = getGradientPaintTransformer().transform(gp, bar);
    }

    g2.setPaint(seriesPaint);
    g2.fill(bar);

    drawBarOutline(g2, row, column, state, bar);

    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (valDiff < 0.0));
    }

    addEntityCollection(state, dataset, row, column, bar);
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

private Rectangle2D calculateBar(PlotOrientation orientation, CategoryAxis domainAxis, Rectangle2D dataArea, Comparable seriesKey, Comparable categoryKey, CategoryDataset dataset, double j2dy0, double j2dy1, double rectWidth, double rectHeight, CategoryItemRendererState state) {
    double rectX = 0.0;
    double rectY = 0.0;

    if (orientation == PlotOrientation.HORIZONTAL) {
        rectY = domainAxis.getCategorySeriesMiddle(categoryKey, seriesKey, dataset, getItemMargin(), dataArea, RectangleEdge.LEFT);
        rectX = j2dy0;
        rectHeight = state.getBarWidth();
        rectY = rectY - rectHeight / 2.0;
        rectWidth = Math.max(getMinimumBarLength(), Math.abs(j2dy1 - j2dy0));
    } else if (orientation == PlotOrientation.VERTICAL) {
        rectX = domainAxis.getCategorySeriesMiddle(categoryKey, seriesKey, dataset, getItemMargin(), dataArea, RectangleEdge.TOP);
        rectX = rectX - rectWidth / 2.0;
        rectY = j2dy0;
    }

    return new Rectangle2D.Double(rectX, rectY, rectWidth, rectHeight);
}

private Paint determineSeriesPaint(int column, int categoryCount, double valDiff) {
    Paint seriesPaint = getFirstBarPaint();
    if (column == 0) {
        seriesPaint = getFirstBarPaint();
    } else if (column == categoryCount - 1) {
        seriesPaint = getLastBarPaint();
    } else {
        if (valDiff < 0.0) {
            seriesPaint = getNegativeBarPaint();
        } else if (valDiff > 0.0) {
            seriesPaint = getPositiveBarPaint();
        } else {
            seriesPaint = getLastBarPaint();
        }
    }
    return seriesPaint;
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

private void addEntityCollection(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}