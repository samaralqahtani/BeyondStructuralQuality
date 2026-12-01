protected void drawTask(Graphics2D g2,
                        CategoryItemRendererState state,
                        Rectangle2D dataArea,
                        CategoryPlot plot,
                        CategoryAxis domainAxis,
                        ValueAxis rangeAxis,
                        GanttCategoryDataset dataset,
                        int row,
                        int column) {

    TaskInterval interval = createTaskInterval(
            dataset, row, column, rangeAxis, dataArea, plot.getRangeAxisEdge());
    if (interval == null) {
        return;
    }

    PlotOrientation orientation = plot.getOrientation();
    double barStart = calculateBarW0(
            plot, orientation, dataArea, domainAxis, state, row, column);
    double barWidth = state.getBarWidth();

    TaskBars bars = createTaskBars(
            dataset, row, column, orientation, interval, barStart, barWidth);

    paintTaskBar(g2, row, column, bars);
    paintTaskProgress(g2, bars);
    drawTaskOutline(g2, state, row, column, bars.bar);
    drawTaskLabel(g2, dataset, plot, row, column, bars.bar);
    updateTaskCrosshair(
            state, dataArea, plot, domainAxis, dataset, row, column,
            interval, orientation);
    addTaskEntity(state, dataset, row, column, bars.bar);
}

private TaskInterval createTaskInterval(GanttCategoryDataset dataset,
                                        int row,
                                        int column,
                                        ValueAxis rangeAxis,
                                        Rectangle2D dataArea,
                                        RectangleEdge rangeAxisEdge) {

    Number endValue = dataset.getEndValue(row, column);
    if (endValue == null) {
        return null;
    }

    Number startValue = dataset.getStartValue(row, column);
    if (startValue == null) {
        return null;
    }

    double end = rangeAxis.valueToJava2D(
            endValue.doubleValue(), dataArea, rangeAxisEdge);
    double start = rangeAxis.valueToJava2D(
            startValue.doubleValue(), dataArea, rangeAxisEdge);

    if (start < end) {
        return new TaskInterval(start, end, endValue);
    }
    return new TaskInterval(end, start, startValue);
}

private TaskBars createTaskBars(GanttCategoryDataset dataset,
                                int row,
                                int column,
                                PlotOrientation orientation,
                                TaskInterval interval,
                                double barStart,
                                double barWidth) {

    double barLength = interval.upper - interval.lower;
    Rectangle2D bar = createBar(
            orientation, interval, barStart, barWidth, barLength);

    Number percentComplete = dataset.getPercentComplete(row, column);
    if (percentComplete == null) {
        return new TaskBars(bar, null, null, getBarBase(orientation));
    }

    double percent = percentComplete.doubleValue();
    double progressStart = getStartPercent();
    double progressSize = getEndPercent() - progressStart;

    Rectangle2D completeBar = createProgressBar(
            orientation, interval, barStart, barWidth, barLength,
            progressStart, progressSize, percent, true);
    Rectangle2D incompleteBar = createProgressBar(
            orientation, interval, barStart, barWidth, barLength,
            progressStart, progressSize, percent, false);

    return new TaskBars(
            bar, completeBar, incompleteBar, getBarBase(orientation));
}

private Rectangle2D createBar(PlotOrientation orientation,
                              TaskInterval interval,
                              double barStart,
                              double barWidth,
                              double barLength) {

    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                interval.lower, barStart, barLength, barWidth);
    }

    return new Rectangle2D.Double(
            barStart, interval.upper, barWidth, barLength);
}

private Rectangle2D createProgressBar(PlotOrientation orientation,
                                      TaskInterval interval,
                                      double barStart,
                                      double barWidth,
                                      double barLength,
                                      double progressStart,
                                      double progressSize,
                                      double percent,
                                      boolean complete) {

    double completedLength = barLength * percent;
    double incompleteLength = barLength * (1.0 - percent);
    double progressOffset = barStart + progressStart * barWidth;
    double progressWidth = progressSize * barWidth;

    if (orientation == PlotOrientation.HORIZONTAL) {
        double x = complete
                ? interval.lower
                : interval.lower + completedLength;
        double width = complete ? completedLength : incompleteLength;
        return new Rectangle2D.Double(
                x, progressOffset, width, progressWidth);
    }

    double y = complete
            ? interval.upper + incompleteLength
            : interval.upper;
    double height = complete ? completedLength : incompleteLength;
    return new Rectangle2D.Double(
            progressOffset, y, progressWidth, height);
}

private RectangleEdge getBarBase(PlotOrientation orientation) {
    return orientation == PlotOrientation.HORIZONTAL
            ? RectangleEdge.LEFT
            : RectangleEdge.BOTTOM;
}

private void paintTaskBar(Graphics2D g2,
                          int row,
                          int column,
                          TaskBars bars) {

    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(
                g2, this, row, column, bars.bar, bars.base, true);
    }
    getBarPainter().paintBar(
            g2, this, row, column, bars.bar, bars.base);
}

private void paintTaskProgress(Graphics2D g2, TaskBars bars) {
    if (bars.complete != null) {
        g2.setPaint(getCompletePaint());
        g2.fill(bars.complete);
    }

    if (bars.incomplete != null) {
        g2.setPaint(getIncompletePaint());
        g2.fill(bars.incomplete);
    }
}

private void drawTaskOutline(Graphics2D g2,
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

private void drawTaskLabel(Graphics2D g2,
                           GanttCategoryDataset dataset,
                           CategoryPlot plot,
                           int row,
                           int column,
                           Rectangle2D bar) {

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
                                 TaskInterval interval,
                                 PlotOrientation orientation) {

    Comparable rowKey = dataset.getRowKey(row);
    Comparable columnKey = dataset.getColumnKey(column);
    int datasetIndex = plot.indexOf(dataset);

    double domainValue = domainAxis.getCategorySeriesMiddle(
            columnKey,
            rowKey,
            dataset,
            getItemMargin(),
            dataArea,
            plot.getDomainAxisEdge());

    updateCrosshairValues(
            state.getCrosshairState(),
            rowKey,
            columnKey,
            interval.crosshairValue.doubleValue(),
            datasetIndex,
            domainValue,
            interval.upper,
            orientation);
}

private void addTaskEntity(CategoryItemRendererState state,
                           GanttCategoryDataset dataset,
                           int row,
                           int column,
                           Rectangle2D bar) {

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private static final class TaskInterval {

    private final double lower;
    private final double upper;
    private final Number crosshairValue;

    private TaskInterval(double lower,
                         double upper,
                         Number crosshairValue) {
        this.lower = lower;
        this.upper = upper;
        this.crosshairValue = crosshairValue;
    }
}

private static final class TaskBars {

    private final Rectangle2D bar;
    private final Rectangle2D complete;
    private final Rectangle2D incomplete;
    private final RectangleEdge base;

    private TaskBars(Rectangle2D bar,
                     Rectangle2D complete,
                     Rectangle2D incomplete,
                     RectangleEdge base) {
        this.bar = bar;
        this.complete = complete;
        this.incomplete = incomplete;
        this.base = base;
    }
}