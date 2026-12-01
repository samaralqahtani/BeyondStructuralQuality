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
    RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();

    for (int subinterval = 0; subinterval < count; subinterval++) {
        Number startValue = dataset.getStartValue(
                row, column, subinterval);
        Number endValue = dataset.getEndValue(
                row, column, subinterval);

        if (startValue == null || endValue == null) {
            return;
        }

        double translatedStart = rangeAxis.valueToJava2D(
                startValue.doubleValue(), dataArea, rangeAxisLocation);
        double translatedEnd = rangeAxis.valueToJava2D(
                endValue.doubleValue(), dataArea, rangeAxisLocation);

        double lower = Math.min(translatedStart, translatedEnd);
        double upper = Math.max(translatedStart, translatedEnd);
        double rectStart = calculateBarW0(plot, orientation, dataArea,
                domainAxis, state, row, column);
        double rectLength = upper - lower;
        double rectBreadth = state.getBarWidth();

        Rectangle2D bar = createTaskBar(orientation, lower, rectStart,
                rectLength, rectBreadth);
        RectangleEdge barBase = getTaskBarBase(orientation);

        paintTaskBar(g2, state, row, column, bar, barBase);

        Number percentComplete = dataset.getPercentComplete(
                row, column, subinterval);
        paintProgressBars(g2, orientation, percentComplete, lower,
                rectStart, rectLength, rectBreadth);

        if (subinterval == count - 1) {
            updateTaskCrosshair(state, dataArea, plot, domainAxis, dataset,
                    row, column, endValue, upper, orientation);
        }

        addTaskEntity(state, dataset, row, column, bar);
    }
}

private Rectangle2D createTaskBar(PlotOrientation orientation,
                                  double translatedStart,
                                  double rectStart,
                                  double rectLength,
                                  double rectBreadth) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(translatedStart, rectStart,
                rectLength, rectBreadth);
    }
    return new Rectangle2D.Double(rectStart, translatedStart,
            rectBreadth, rectLength);
}

private RectangleEdge getTaskBarBase(PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return RectangleEdge.LEFT;
    }
    return RectangleEdge.BOTTOM;
}

private void paintTaskBar(Graphics2D g2,
                          CategoryItemRendererState state,
                          int row,
                          int column,
                          Rectangle2D bar,
                          RectangleEdge barBase) {
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, row, column, bar,
                barBase, true);
    }

    getBarPainter().paintBar(g2, this, row, column, bar, barBase);

    if (isDrawBarOutline()
            && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        g2.setStroke(getItemStroke(row, column));
        g2.setPaint(getItemOutlinePaint(row, column));
        g2.draw(bar);
    }
}

private void paintProgressBars(Graphics2D g2,
                               PlotOrientation orientation,
                               Number percentComplete,
                               double translatedStart,
                               double rectStart,
                               double rectLength,
                               double rectBreadth) {
    if (percentComplete == null) {
        return;
    }

    Rectangle2D[] progressBars = createProgressBars(
            orientation, percentComplete.doubleValue(), translatedStart,
            rectStart, rectLength, rectBreadth);

    g2.setPaint(getCompletePaint());
    g2.fill(progressBars[0]);

    g2.setPaint(getIncompletePaint());
    g2.fill(progressBars[1]);
}

private Rectangle2D[] createProgressBars(PlotOrientation orientation,
                                         double percentComplete,
                                         double translatedStart,
                                         double rectStart,
                                         double rectLength,
                                         double rectBreadth) {
    double progressStart = getStartPercent();
    double progressBreadth = rectBreadth
            * (getEndPercent() - progressStart);
    double progressOffset = rectStart + progressStart * rectBreadth;

    Rectangle2D completeBar;
    Rectangle2D incompleteBar;

    if (orientation == PlotOrientation.HORIZONTAL) {
        completeBar = new Rectangle2D.Double(
                translatedStart,
                progressOffset,
                rectLength * percentComplete,
                progressBreadth);
        incompleteBar = new Rectangle2D.Double(
                translatedStart + rectLength * percentComplete,
                progressOffset,
                rectLength * (1.0 - percentComplete),
                progressBreadth);
    }
    else {
        completeBar = new Rectangle2D.Double(
                progressOffset,
                translatedStart + rectLength * (1.0 - percentComplete),
                progressBreadth,
                rectLength * percentComplete);
        incompleteBar = new Rectangle2D.Double(
                progressOffset,
                translatedStart,
                progressBreadth,
                rectLength * (1.0 - percentComplete));
    }

    return new Rectangle2D[] {completeBar, incompleteBar};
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
    Comparable rowKey = dataset.getRowKey(row);
    Comparable columnKey = dataset.getColumnKey(column);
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