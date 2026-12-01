protected void drawTask(Graphics2D g2,
                        CategoryItemRendererState state,
                        Rectangle2D dataArea,
                        CategoryPlot plot,
                        CategoryAxis domainAxis,
                        ValueAxis rangeAxis,
                        GanttCategoryDataset dataset,
                        int row,
                        int column) {

    Number endValue = dataset.getEndValue(row, column);
    Number startValue = dataset.getStartValue(row, column);
    if (endValue == null || startValue == null) {
        return;
    }

    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();

    double java2dValue0 = rangeAxis.valueToJava2D(
            endValue.doubleValue(), dataArea, rangeAxisLocation);
    double java2dValue1 = rangeAxis.valueToJava2D(
            startValue.doubleValue(), dataArea, rangeAxisLocation);

    Number crosshairValue = startValue;
    if (java2dValue1 < java2dValue0) {
        double temporaryValue = java2dValue1;
        java2dValue1 = java2dValue0;
        java2dValue0 = temporaryValue;
        crosshairValue = endValue;
    }

    TaskBars taskBars = createTaskBars(
            plot, orientation, dataArea, domainAxis, state, dataset,
            row, column, java2dValue0, java2dValue1);

    paintTaskBars(g2, taskBars, row, column);
    drawTaskOutline(g2, state, taskBars.bar, row, column);
    drawTaskLabel(g2, dataset, plot, taskBars.bar, row, column);
    updateTaskCrosshair(state, dataArea, plot, domainAxis, dataset,
            row, column, crosshairValue, java2dValue1, orientation);
    addTaskEntity(state, dataset, taskBars.bar, row, column);
}

private TaskBars createTaskBars(CategoryPlot plot,
                                PlotOrientation orientation,
                                Rectangle2D dataArea,
                                CategoryAxis domainAxis,
                                CategoryItemRendererState state,
                                GanttCategoryDataset dataset,
                                int row,
                                int column,
                                double java2dValue0,
                                double java2dValue1) {

    double barStart = calculateBarW0(
            plot, orientation, dataArea, domainAxis, state, row, column);
    double barWidth = state.getBarWidth();
    double barLength = Math.abs(java2dValue1 - java2dValue0);

    Rectangle2D bar;
    RectangleEdge barBase;

    if (orientation == PlotOrientation.HORIZONTAL) {
        bar = new Rectangle2D.Double(
                java2dValue0, barStart, barLength, barWidth);
        barBase = RectangleEdge.LEFT;
    }
    else {
        bar = new Rectangle2D.Double(
                barStart, java2dValue1, barWidth, barLength);
        barBase = RectangleEdge.BOTTOM;
    }

    Rectangle2D completeBar = null;
    Rectangle2D incompleteBar = null;
    Number percentComplete = dataset.getPercentComplete(row, column);

    if (percentComplete != null) {
        double percent = percentComplete.doubleValue();
        double progressStart = getStartPercent();
        double progressWidth = getEndPercent() - progressStart;

        if (orientation == PlotOrientation.HORIZONTAL) {
            completeBar = new Rectangle2D.Double(
                    java2dValue0,
                    barStart + progressStart * barWidth,
                    barLength * percent,
                    barWidth * progressWidth);
            incompleteBar = new Rectangle2D.Double(
                    java2dValue0 + barLength * percent,
                    barStart + progressStart * barWidth,
                    barLength * (1.0 - percent),
                    barWidth * progressWidth);
        }
        else {
            completeBar = new Rectangle2D.Double(
                    barStart + progressStart * barWidth,
                    java2dValue1 + barLength * (1.0 - percent),
                    barWidth * progressWidth,
                    barLength * percent);
            incompleteBar = new Rectangle2D.Double(
                    barStart + progressStart * barWidth,
                    java2dValue1,
                    barWidth * progressWidth,
                    barLength * (1.0 - percent));
        }
    }

    return new TaskBars(bar, barBase, completeBar, incompleteBar);
}

private void paintTaskBars(Graphics2D g2,
                           TaskBars taskBars,
                           int row,
                           int column) {

    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(
                g2, this, row, column, taskBars.bar,
                taskBars.barBase, true);
    }

    getBarPainter().paintBar(
            g2, this, row, column, taskBars.bar, taskBars.barBase);

    fillTaskProgress(g2, taskBars.completeBar, getCompletePaint());
    fillTaskProgress(g2, taskBars.incompleteBar, getIncompletePaint());
}

private void fillTaskProgress(Graphics2D g2,
                              Rectangle2D progressBar,
                              Paint paint) {
    if (progressBar != null) {
        g2.setPaint(paint);
        g2.fill(progressBar);
    }
}

private void drawTaskOutline(Graphics2D g2,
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

private void drawTaskLabel(Graphics2D g2,
                           GanttCategoryDataset dataset,
                           CategoryPlot plot,
                           Rectangle2D bar,
                           int row,
                           int column) {

    CategoryItemLabelGenerator generator =
            getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(
                g2, dataset, row, column, plot, generator, bar, false);
    }
}

private void updateTaskCrosshair(CategoryItemRendererState state,
                                 Rectangle2D dataArea,
                                 CategoryPlot plot,
                                 CategoryAxis domainAxis,
                                 GanttCategoryDataset dataset,
                                 int row,
                                 int column,
                                 Number value,
                                 double java2dValue,
                                 PlotOrientation orientation) {

    Comparable columnKey = dataset.getColumnKey(column);
    Comparable rowKey = dataset.getRowKey(row);
    double categoryMiddle = domainAxis.getCategorySeriesMiddle(
            columnKey, rowKey, dataset, getItemMargin(), dataArea,
            plot.getDomainAxisEdge());

    updateCrosshairValues(
            state.getCrosshairState(), rowKey, columnKey,
            value.doubleValue(), plot.indexOf(dataset),
            categoryMiddle, java2dValue, orientation);
}

private void addTaskEntity(CategoryItemRendererState state,
                           GanttCategoryDataset dataset,
                           Rectangle2D bar,
                           int row,
                           int column) {

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private static class TaskBars {

    private final Rectangle2D bar;
    private final RectangleEdge barBase;
    private final Rectangle2D completeBar;
    private final Rectangle2D incompleteBar;

    private TaskBars(Rectangle2D bar,
                     RectangleEdge barBase,
                     Rectangle2D completeBar,
                     Rectangle2D incompleteBar) {
        this.bar = bar;
        this.barBase = barBase;
        this.completeBar = completeBar;
        this.incompleteBar = incompleteBar;
    }
}