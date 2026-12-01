protected void drawTasks(Graphics2D g2,
                         CategoryItemRendererState state,
                         Rectangle2D dataArea,
                         CategoryPlot plot,
                         CategoryAxis domainAxis,
                         ValueAxis rangeAxis,
                         GanttCategoryDataset dataset,
                         int row,
                         int column) {

    int subintervalCount = dataset.getSubIntervalCount(row, column);
    if (subintervalCount == 0) {
        drawTask(g2, state, dataArea, plot, domainAxis, rangeAxis,
                dataset, row, column);
        return;
    }

    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();

    for (int subinterval = 0; subinterval < subintervalCount; subinterval++) {
        Number startValue = dataset.getStartValue(row, column, subinterval);
        Number endValue = dataset.getEndValue(row, column, subinterval);
        if (startValue == null || endValue == null) {
            return;
        }

        double translatedStart = rangeAxis.valueToJava2D(
                startValue.doubleValue(), dataArea, rangeAxisEdge);
        double translatedEnd = rangeAxis.valueToJava2D(
                endValue.doubleValue(), dataArea, rangeAxisEdge);

        double lowerValue = Math.min(translatedStart, translatedEnd);
        double upperValue = Math.max(translatedStart, translatedEnd);
        double barStart = calculateBarW0(
                plot, orientation, dataArea, domainAxis, state, row, column);
        double barLength = upperValue - lowerValue;
        double barBreadth = state.getBarWidth();

        Rectangle2D bar = createTaskBar(
                orientation, lowerValue, barStart, barLength, barBreadth);
        RectangleEdge barBase = getTaskBarBase(orientation);

        paintTaskBar(g2, state, row, column, bar, barBase);
        paintTaskProgress(g2, dataset, row, column, subinterval, orientation,
                lowerValue, barStart, barLength, barBreadth);
        drawTaskBarOutline(g2, state, row, column, bar);

        if (subinterval == subintervalCount - 1) {
            updateTaskCrosshair(state, dataArea, plot, domainAxis, dataset,
                    row, column, endValue, upperValue, orientation);
        }

        addTaskEntity(state, dataset, row, column, bar);
    }
}

private Rectangle2D createTaskBar(PlotOrientation orientation,
                                  double value,
                                  double barStart,
                                  double barLength,
                                  double barBreadth) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                value, barStart, barLength, barBreadth);
    }
    if (orientation == PlotOrientation.VERTICAL) {
        return new Rectangle2D.Double(
                barStart, value, barBreadth, barLength);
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
                          int row,
                          int column,
                          Rectangle2D bar,
                          RectangleEdge barBase) {
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(
                g2, this, row, column, bar, barBase, true);
    }
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);
}

private void paintTaskProgress(Graphics2D g2,
                               GanttCategoryDataset dataset,
                               int row,
                               int column,
                               int subinterval,
                               PlotOrientation orientation,
                               double value,
                               double barStart,
                               double barLength,
                               double barBreadth) {
    Number percentComplete = dataset.getPercentComplete(
            row, column, subinterval);
    if (percentComplete == null) {
        return;
    }

    double percent = percentComplete.doubleValue();
    double progressStart = getStartPercent();
    double progressBreadth = barBreadth
            * (getEndPercent() - progressStart);

    Rectangle2D completeBar = createCompleteBar(
            orientation, value, barStart, barLength, barBreadth,
            progressStart, progressBreadth, percent);
    Rectangle2D incompleteBar = createIncompleteBar(
            orientation, value, barStart, barLength, barBreadth,
            progressStart, progressBreadth, percent);

    if (completeBar != null) {
        g2.setPaint(getCompletePaint());
        g2.fill(completeBar);
    }
    if (incompleteBar != null) {
        g2.setPaint(getIncompletePaint());
        g2.fill(incompleteBar);
    }
}

private Rectangle2D createCompleteBar(PlotOrientation orientation,
                                      double value,
                                      double barStart,
                                      double barLength,
                                      double barBreadth,
                                      double progressStart,
                                      double progressBreadth,
                                      double percent) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                value,
                barStart + progressStart * barBreadth,
                barLength * percent,
                progressBreadth);
    }
    if (orientation == PlotOrientation.VERTICAL) {
        return new Rectangle2D.Double(
                barStart + progressStart * barBreadth,
                value + barLength * (1.0 - percent),
                progressBreadth,
                barLength * percent);
    }
    return null;
}

private Rectangle2D createIncompleteBar(PlotOrientation orientation,
                                        double value,
                                        double barStart,
                                        double barLength,
                                        double barBreadth,
                                        double progressStart,
                                        double progressBreadth,
                                        double percent) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                value + barLength * percent,
                barStart + progressStart * barBreadth,
                barLength * (1.0 - percent),
                progressBreadth);
    }
    if (orientation == PlotOrientation.VERTICAL) {
        return new Rectangle2D.Double(
                barStart + progressStart * barBreadth,
                value,
                progressBreadth,
                barLength * (1.0 - percent));
    }
    return null;
}

private void drawTaskBarOutline(Graphics2D g2,
                                CategoryItemRendererState state,
                                int row,
                                int column,
                                Rectangle2D bar) {
    if (!isDrawBarOutline()
            || state.getBarWidth() <= BAR_OUTLINE_WIDTH_THRESHOLD) {
        return;
    }

    g2.setStroke(getItemStroke(row, column));
    g2.setPaint(getItemOutlinePaint(row, column));
    g2.draw(bar);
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

    updateCrosshairValues(
            state.getCrosshairState(),
            rowKey,
            columnKey,
            endValue.doubleValue(),
            plot.indexOf(dataset),
            categoryMiddle,
            translatedEnd,
            orientation);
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