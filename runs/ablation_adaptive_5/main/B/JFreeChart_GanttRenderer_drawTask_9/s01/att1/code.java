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
    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    double end = rangeAxis.valueToJava2D(
            endValue.doubleValue(), dataArea, rangeAxisEdge);
    double start = rangeAxis.valueToJava2D(
            startValue.doubleValue(), dataArea, rangeAxisEdge);

    if (start < end) {
        double coordinate = start;
        start = end;
        end = coordinate;

        Number value = startValue;
        startValue = endValue;
        endValue = value;
    }

    double barStart = calculateBarW0(plot, orientation, dataArea,
            domainAxis, state, row, column);
    double barWidth = state.getBarWidth();
    double barLength = Math.abs(start - end);

    Rectangle2D bar = createTaskBar(
            orientation, end, start, barStart, barWidth, barLength);
    RectangleEdge barBase = getTaskBarBase(orientation);

    paintTaskBar(g2, row, column, bar, barBase);
    paintTaskProgress(g2, dataset, row, column, orientation,
            end, start, barStart, barWidth, barLength);
    drawTaskOutline(g2, state, row, column, bar);
    drawTaskLabel(g2, dataset, row, column, plot, bar);
    updateTaskCrosshair(state, dataArea, plot, domainAxis, dataset,
            row, column, startValue, start, orientation);
    addTaskEntity(state, dataset, row, column, bar);
}

private Rectangle2D createTaskBar(PlotOrientation orientation,
                                  double end,
                                  double start,
                                  double barStart,
                                  double barWidth,
                                  double barLength) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                end, barStart, barLength, barWidth);
    }
    return new Rectangle2D.Double(
            barStart, start, barWidth, barLength);
}

private RectangleEdge getTaskBarBase(PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return RectangleEdge.LEFT;
    }
    return RectangleEdge.BOTTOM;
}

private void paintTaskBar(Graphics2D g2,
                          int row,
                          int column,
                          Rectangle2D bar,
                          RectangleEdge barBase) {
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(
                g2, this, row, column, bar, barBase, true);
    }
    getBarPainter().paintBar(
            g2, this, row, column, bar, barBase);
}

private void paintTaskProgress(Graphics2D g2,
                               GanttCategoryDataset dataset,
                               int row,
                               int column,
                               PlotOrientation orientation,
                               double end,
                               double start,
                               double barStart,
                               double barWidth,
                               double barLength) {
    Number percentComplete = dataset.getPercentComplete(row, column);
    if (percentComplete == null) {
        return;
    }

    double percent = percentComplete.doubleValue();
    double progressStart = getStartPercent();
    double progressWidth = getEndPercent() - progressStart;

    Rectangle2D completeBar;
    Rectangle2D incompleteBar;

    if (orientation == PlotOrientation.HORIZONTAL) {
        completeBar = new Rectangle2D.Double(
                end,
                barStart + progressStart * barWidth,
                barLength * percent,
                barWidth * progressWidth);
        incompleteBar = new Rectangle2D.Double(
                end + barLength * percent,
                barStart + progressStart * barWidth,
                barLength * (1.0 - percent),
                barWidth * progressWidth);
    }
    else {
        completeBar = new Rectangle2D.Double(
                barStart + progressStart * barWidth,
                start + barLength * (1.0 - percent),
                barWidth * progressWidth,
                barLength * percent);
        incompleteBar = new Rectangle2D.Double(
                barStart + progressStart * barWidth,
                start,
                barWidth * progressWidth,
                barLength * (1.0 - percent));
    }

    g2.setPaint(getCompletePaint());
    g2.fill(completeBar);
    g2.setPaint(getIncompletePaint());
    g2.fill(incompleteBar);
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
                           int row,
                           int column,
                           CategoryPlot plot,
                           Rectangle2D bar) {
    CategoryItemLabelGenerator generator =
            getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, false);
    }
}

private void updateTaskCrosshair(CategoryItemRendererState state,
                                 Rectangle2D dataArea,
                                 CategoryPlot plot,
                                 CategoryAxis domainAxis,
                                 GanttCategoryDataset dataset,
                                 int row,
                                 int column,
                                 Number startValue,
                                 double java2DStart,
                                 PlotOrientation orientation) {
    Comparable columnKey = dataset.getColumnKey(column);
    Comparable rowKey = dataset.getRowKey(row);
    double categoryMiddle = domainAxis.getCategorySeriesMiddle(
            columnKey, rowKey, dataset, getItemMargin(), dataArea,
            plot.getDomainAxisEdge());

    updateCrosshairValues(
            state.getCrosshairState(),
            rowKey,
            columnKey,
            startValue.doubleValue(),
            plot.indexOf(dataset),
            categoryMiddle,
            java2DStart,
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