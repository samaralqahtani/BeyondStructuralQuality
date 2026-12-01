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

    double j2dy0 = rangeAxis.valueToJava2D(previous, dataArea, rangeAxisLocation);
    double j2dy1 = rangeAxis.valueToJava2D(current, dataArea, rangeAxisLocation);

    if (j2dy1 < j2dy0) {
        double temp = j2dy1;
        j2dy1 = j2dy0;
        j2dy0 = temp;
    }

    Rectangle2D bar = createBarRectangle(state, domainAxis, dataset, row, column, orientation, dataArea, j2dy0, j2dy1);

    Paint seriesPaint = determineBarPaint(column, dataset.getColumnCount(), current - previous);
    seriesPaint = applyGradientPaint(seriesPaint, bar);

    g2.setPaint(seriesPaint);
    g2.fill(bar);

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

private Rectangle2D createBarRectangle(CategoryItemRendererState state, 
                                       CategoryAxis domainAxis, 
                                       CategoryDataset dataset, 
                                       int row, 
                                       int column, 
                                       PlotOrientation orientation, 
                                       Rectangle2D dataArea, 
                                       double j2dy0, 
                                       double j2dy1) {
    double rectX = 0.0;
    double rectY = 0.0;
    double rectWidth = state.getBarWidth();
    double rectHeight = Math.max(getMinimumBarLength(), Math.abs(j2dy1 - j2dy0));

    Comparable seriesKey = dataset.getRowKey(row);
    Comparable categoryKey = dataset.getColumnKey(column);

    if (orientation == PlotOrientation.HORIZONTAL) {
        rectY = domainAxis.getCategorySeriesMiddle(categoryKey, seriesKey, dataset, getItemMargin(), dataArea, RectangleEdge.LEFT);
        rectX = j2dy0;
        rectHeight = state.getBarWidth();
        rectY -= rectHeight / 2.0;
        rectWidth = Math.max(getMinimumBarLength(), Math.abs(j2dy1 - j2dy0));
    } else if (orientation == PlotOrientation.VERTICAL) {
        rectX = domainAxis.getCategorySeriesMiddle(categoryKey, seriesKey, dataset, getItemMargin(), dataArea, RectangleEdge.TOP);
        rectX -= rectWidth / 2.0;
        rectY = j2dy0;
    }

    return new Rectangle2D.Double(rectX, rectY, rectWidth, rectHeight);
}

private Paint determineBarPaint(int column, int categoryCount, double valDiff) {
    if (column == 0) {
        return getFirstBarPaint();
    } else if (column == categoryCount - 1) {
        return getLastBarPaint();
    } else {
        if (valDiff < 0.0) {
            return getNegativeBarPaint();
        } else if (valDiff > 0.0) {
            return getPositiveBarPaint();
        } else {
            return getLastBarPaint();
        }
    }
}

private Paint applyGradientPaint(Paint seriesPaint, Rectangle2D bar) {
    if (getGradientPaintTransformer() != null && seriesPaint instanceof GradientPaint) {
        GradientPaint gp = (GradientPaint) seriesPaint;
        return getGradientPaintTransformer().transform(gp, bar);
    }
    return seriesPaint;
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