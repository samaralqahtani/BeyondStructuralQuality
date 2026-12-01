protected void drawTask(Graphics2D g2,
                        CategoryItemRendererState state,
                        Rectangle2D dataArea,
                        CategoryPlot plot,
                        CategoryAxis domainAxis,
                        ValueAxis rangeAxis,
                        GanttCategoryDataset dataset,
                        int row,
                        int column) {

    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();

    // Y0
    double java2dValue0 = getJava2dValue(dataset.getEndValue(row, column), rangeAxis, dataArea, rangeAxisLocation);
    if (Double.isNaN(java2dValue0)) {
        return;
    }

    // Y1
    double java2dValue1 = getJava2dValue(dataset.getStartValue(row, column), rangeAxis, dataArea, rangeAxisLocation);
    if (Double.isNaN(java2dValue1)) {
        return;
    }

    double[] values = correctValues(java2dValue0, java2dValue1);
    java2dValue0 = values[0];
    java2dValue1 = values[1];

    Rectangle2D bar = calculateBar(orientation, java2dValue0, java2dValue1, calculateBarW0(plot, orientation, dataArea, domainAxis, state, row, column), state.getBarWidth());

    Rectangle2D[] taskBars = calculateTaskBars(orientation, java2dValue0, java2dValue1, state.getBarWidth(), dataset.getPercentComplete(row, column), getStartPercent(), getEndPercent());

    drawBars(g2, bar, taskBars, row, column, isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD, getItemOutlineStroke(row, column), getItemOutlinePaint(row, column));

    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, false);
    }

    int datasetIndex = plot.indexOf(dataset);
    updateCrosshairValues(state, dataset, row, column, java2dValue1, domainAxis, dataArea, plot.getDomainAxisEdge(), orientation, datasetIndex);

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private double getJava2dValue(Number value, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge rangeAxisLocation) {
    if (value == null) {
        return Double.NaN;
    }
    return rangeAxis.valueToJava2D(value.doubleValue(), dataArea, rangeAxisLocation);
}

private double[] correctValues(double value0, double value1) {
    if (value1 < value0) {
        return new double[]{value1, value0};
    } else {
        return new double[]{value0, value1};
    }
}

private void updateCrosshairValues(CategoryItemRendererState state, GanttCategoryDataset dataset, int row, int column, double value1, CategoryAxis domainAxis, Rectangle2D dataArea, RectangleEdge domainAxisEdge, PlotOrientation orientation, int datasetIndex) {
    Comparable columnKey = dataset.getColumnKey(column);
    Comparable rowKey = dataset.getRowKey(row);
    double xx = domainAxis.getCategorySeriesMiddle(columnKey, rowKey, dataset, getItemMargin(), dataArea, domainAxisEdge);
    updateCrosshairValues(state.getCrosshairState(), dataset.getRowKey(row), dataset.getColumnKey(column), value1, datasetIndex, xx, value1, orientation);
}