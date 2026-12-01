protected void drawTasks(Graphics2D g2,
                         CategoryItemRendererState state,
                         Rectangle2D dataArea,
                         CategoryPlot plot,
                         CategoryAxis domainAxis,
                         ValueAxis rangeAxis,
                         GanttCategoryDataset dataset,
                         int row,
                         int column) {

    int count = dataset.getSubIntervalCount(row, column);
    if (count == 0) {
        drawTask(g2, state, dataArea, plot, domainAxis, rangeAxis,
                dataset, row, column);
        return;
    }

    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();

    for (int subinterval = 0; subinterval < count; subinterval++) {
        Number startValue = dataset.getStartValue(
                row, column, subinterval);
        Number endValue = dataset.getEndValue(
                row, column, subinterval);

        if (startValue == null || endValue == null) {
            return;
        }

        double translatedStart = rangeAxis.valueToJava2D(
                startValue.doubleValue(), dataArea, rangeAxisEdge);
        double translatedEnd = rangeAxis.valueToJava2D(
                endValue.doubleValue(), dataArea, rangeAxisEdge);

        double lower = Math.min(translatedStart, translatedEnd);
        double upper = Math.max(translatedStart, translatedEnd);
        double barStart = calculateBarW0(plot, orientation, dataArea,
                domainAxis, state, row, column);
        double barLength = upper - lower;
        double barWidth = state.getBarWidth();

        Rectangle2D bar = createTaskBar(
                orientation, lower, barStart, barLength, barWidth);
        RectangleEdge barBase = getTaskBarBase(orientation);

        paintTaskBar(g2, state, dataset, row, column, subinterval,
                orientation, lower, barStart, barLength, barWidth,
                bar, barBase);

        if (subinterval == count - 1) {
            updateTaskCrosshair(state, dataArea, plot, domainAxis, dataset,
                    row, column, endValue, translatedEnd, orientation);
        }

        addTaskEntity(state, dataset, row, column, bar);
    }
}

private Rectangle2D createTaskBar(PlotOrientation orientation,
                                  double value,
                                  double barStart,
                                  double barLength,
                                  double barWidth) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                value, barStart, barLength, barWidth);
    }
    if (orientation == PlotOrientation.VERTICAL) {
        return new Rectangle2D.Double(
                barStart, value, barWidth, barLength);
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
                          int subinterval,
                          PlotOrientation orientation,
                          double value,
                          double barStart,
                          double barLength,
                          double barWidth,
                          Rectangle2D bar,
                          RectangleEdge barBase) {

    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(
                g2, this, row, column, bar, barBase, true);
    }
    getBarPainter().paintBar(
            g2, this, row, column, bar, barBase);

    Number percent = dataset.getPercentComplete(
            row, column, subinterval);
    if (percent != null) {
        paintTaskProgress(g2, orientation, value, barStart, barLength,
                barWidth, percent.doubleValue());
    }

    if (isDrawBarOutline()
            && barWidth > BAR_OUTLINE_WIDTH_THRESHOLD) {
        g2.setStroke(getItemStroke(row, column));
        g2.setPaint(getItemOutlinePaint(row, column));
        g2.draw(bar);
    }
}

private void paintTaskProgress(Graphics2D g2,
                               PlotOrientation orientation,
                               double value,
                               double barStart,
                               double barLength,
                               double barWidth,
                               double percent) {

    Rectangle2D completeBar = createProgressBar(
            orientation, value, barStart, barLength, barWidth,
            percent, true);
    Rectangle2D incompleteBar = createProgressBar(
            orientation, value, barStart, barLength, barWidth,
            percent, false);

    if (completeBar != null) {
        g2.setPaint(getCompletePaint());
        g2.fill(completeBar);
    }
    if (incompleteBar != null) {
        g2.setPaint(getIncompletePaint());
        g2.fill(incompleteBar);
    }
}

private Rectangle2D createProgressBar(PlotOrientation orientation,
                                      double value,
                                      double barStart,
                                      double barLength,
                                      double barWidth,
                                      double percent,
                                      boolean complete) {

    double progressStart = barStart + getStartPercent() * barWidth;
    double progressWidth =
            barWidth * (getEndPercent() - getStartPercent());

    if (orientation == PlotOrientation.HORIZONTAL) {
        double length = complete
                ? barLength * percent
                : barLength * (1.0 - percent);
        double start = complete
                ? value
                : value + barLength * percent;
        return new Rectangle2D.Double(
                start, progressStart, length, progressWidth);
    }

    if (orientation == PlotOrientation.VERTICAL) {
        double length = complete
                ? barLength * percent
                : barLength * (1.0 - percent);
        double start = complete
                ? value + barLength * (1.0 - percent)
                : value;
        return new Rectangle2D.Double(
                progressStart, start, progressWidth, length);
    }

    return null;
}

private void updateTaskCrosshair(CategoryItemRendererState state,
                                 Rectangle2D dataArea,
                                 CategoryPlot plot,
                                 CategoryAxis domainAxis,
                                 GanttCategoryDataset dataset,
                                 int row,
                                 int column,
                                 Number endValue,
                                 double translatedEnd,
                                 PlotOrientation orientation) {

    Comparable columnKey = dataset.getColumnKey(column);
    Comparable rowKey = dataset.getRowKey(row);
    double categoryMiddle = domainAxis.getCategorySeriesMiddle(
            columnKey, rowKey, dataset, getItemMargin(), dataArea,
            plot.getDomainAxisEdge());

    updateCrosshairValues(state.getCrosshairState(), rowKey, columnKey,
            endValue.doubleValue(), plot.indexOf(dataset), categoryMiddle,
            translatedEnd, orientation);
}

private void addTaskEntity(CategoryItemRendererState state,
                           GanttCategoryDataset dataset,
                           int row,
                           int column,
                           Rectangle2D bar) {
    if (state.getInfo() == null) {
        return;
    }

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}