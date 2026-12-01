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

    Number crosshairValue = startValue;
    if (start < end) {
        double temporary = start;
        start = end;
        end = temporary;
        crosshairValue = endValue;
    }

    double barStart = calculateBarW0(plot, orientation, dataArea,
            domainAxis, state, row, column);
    double barBreadth = state.getBarWidth();
    double barLength = Math.abs(start - end);

    Rectangle2D bar = createTaskBar(orientation, end, start, barStart,
            barBreadth, barLength);
    RectangleEdge barBase = getTaskBarBase(orientation);

    paintTaskBar(g2, state, dataset, row, column, orientation, bar,
            barBase, end, start, barStart, barBreadth, barLength);
    drawTaskLabel(g2, plot, dataset, row, column, bar);
    updateTaskCrosshair(state, dataArea, plot, domainAxis, dataset, row,
            column, crosshairValue, start, orientation);
    addTaskEntity(state, dataset, row, column, bar);
}

private Rectangle2D createTaskBar(PlotOrientation orientation,
                                  double end,
                                  double start,
                                  double barStart,
                                  double barBreadth,
                                  double barLength) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                end, barStart, barLength, barBreadth);
    }
    if (orientation == PlotOrientation.VERTICAL) {
        return new Rectangle2D.Double(
                barStart, start, barBreadth, barLength);
    }
    return null;
}

private RectangleEdge getTaskBarBase(PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return RectangleEdge.LEFT;
    }
    if (orientation == PlotOrientation.VERTICAL) {
        return RectangleEdge.BOTTOM;
    }
    return null;
}

private void paintTaskBar(Graphics2D g2,
                          CategoryItemRendererState state,
                          GanttCategoryDataset dataset,
                          int row,
                          int column,
                          PlotOrientation orientation,
                          Rectangle2D bar,
                          RectangleEdge barBase,
                          double end,
                          double start,
                          double barStart,
                          double barBreadth,
                          double barLength) {

    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(
                g2, this, row, column, bar, barBase, true);
    }
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);

    paintTaskCompletion(g2, dataset, row, column, orientation, end, start,
            barStart, barBreadth, barLength);
    drawTaskOutline(g2, state, row, column, bar);
}

private void paintTaskCompletion(Graphics2D g2,
                                 GanttCategoryDataset dataset,
                                 int row,
                                 int column,
                                 PlotOrientation orientation,
                                 double end,
                                 double start,
                                 double barStart,
                                 double barBreadth,
                                 double barLength) {

    Number percentComplete = dataset.getPercentComplete(row, column);
    if (percentComplete == null) {
        return;
    }

    double percent = percentComplete.doubleValue();
    double completionStart = getStartPercent();
    double completionBreadth =
            barBreadth * (getEndPercent() - completionStart);

    Rectangle2D completeBar = null;
    Rectangle2D incompleteBar = null;

    if (orientation == PlotOrientation.HORIZONTAL) {
        double completionY = barStart + completionStart * barBreadth;
        completeBar = new Rectangle2D.Double(
                end, completionY, barLength * percent, completionBreadth);
        incompleteBar = new Rectangle2D.Double(
                end + barLength * percent, completionY,
                barLength * (1.0 - percent), completionBreadth);
    }
    else if (orientation == PlotOrientation.VERTICAL) {
        double completionX = barStart + completionStart * barBreadth;
        completeBar = new Rectangle2D.Double(
                completionX, start + barLength * (1.0 - percent),
                completionBreadth, barLength * percent);
        incompleteBar = new Rectangle2D.Double(
                completionX, start, completionBreadth,
                barLength * (1.0 - percent));
    }

    fillTaskCompletion(g2, completeBar, incompleteBar);
}

private void fillTaskCompletion(Graphics2D g2,
                                Rectangle2D completeBar,
                                Rectangle2D incompleteBar) {
    if (completeBar != null) {
        g2.setPaint(getCompletePaint());
        g2.fill(completeBar);
    }
    if (incompleteBar != null) {
        g2.setPaint(getIncompletePaint());
        g2.fill(incompleteBar);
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
    if (stroke != null && paint != null) {
        g2.setStroke(stroke);
        g2.setPaint(paint);
        g2.draw(bar);
    }
}

private void drawTaskLabel(Graphics2D g2,
                           CategoryPlot plot,
                           GanttCategoryDataset dataset,
                           int row,
                           int column,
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
                                 Number value,
                                 double java2DValue,
                                 PlotOrientation orientation) {

    Comparable rowKey = dataset.getRowKey(row);
    Comparable columnKey = dataset.getColumnKey(column);
    double categoryMiddle = domainAxis.getCategorySeriesMiddle(
            columnKey, rowKey, dataset, getItemMargin(), dataArea,
            plot.getDomainAxisEdge());

    updateCrosshairValues(state.getCrosshairState(), rowKey, columnKey,
            value.doubleValue(), plot.indexOf(dataset), categoryMiddle,
            java2DValue, orientation);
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