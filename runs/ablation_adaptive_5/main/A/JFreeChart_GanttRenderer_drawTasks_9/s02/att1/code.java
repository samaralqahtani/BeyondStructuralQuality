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

    for (int subinterval = 0;
         subinterval < subintervalCount;
         subinterval++) {

        Number startValue = dataset.getStartValue(row, column, subinterval);
        Number endValue = dataset.getEndValue(row, column, subinterval);
        if (startValue == null || endValue == null) {
            return;
        }

        double translatedStart = rangeAxis.valueToJava2D(
                startValue.doubleValue(), dataArea, rangeAxisEdge);
        double translatedEnd = rangeAxis.valueToJava2D(
                endValue.doubleValue(), dataArea, rangeAxisEdge);

        double lower = Math.min(translatedStart, translatedEnd);
        double upper = Math.max(translatedStart, translatedEnd);
        double barLength = upper - lower;
        double barBreadth = state.getBarWidth();
        double barStart = calculateBarW0(
                plot, orientation, dataArea, domainAxis, state, row, column);

        Rectangle2D bar = createBar(
                orientation, lower, barStart, barLength, barBreadth);
        RectangleEdge barBase = getBarBase(orientation);

        Rectangle2D[] progressBars = createProgressBars(
                orientation,
                lower,
                barStart,
                barLength,
                barBreadth,
                dataset.getPercentComplete(row, column, subinterval));

        paintTaskBar(g2, state, row, column, bar, barBase, progressBars);
        addTaskEntity(state, dataset, row, column, bar);

        if (subinterval == subintervalCount - 1) {
            updateTaskCrosshair(
                    state,
                    dataArea,
                    plot,
                    domainAxis,
                    dataset,
                    row,
                    column,
                    endValue.doubleValue(),
                    upper,
                    orientation);
        }
    }
}

private Rectangle2D createBar(PlotOrientation orientation,
                              double translatedStart,
                              double barStart,
                              double barLength,
                              double barBreadth) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                translatedStart, barStart, barLength, barBreadth);
    }
    return new Rectangle2D.Double(
            barStart, translatedStart, barBreadth, barLength);
}

private RectangleEdge getBarBase(PlotOrientation orientation) {
    return orientation == PlotOrientation.HORIZONTAL
            ? RectangleEdge.LEFT
            : RectangleEdge.BOTTOM;
}

private Rectangle2D[] createProgressBars(PlotOrientation orientation,
                                         double translatedStart,
                                         double barStart,
                                         double barLength,
                                         double barBreadth,
                                         Number percentComplete) {
    Rectangle2D[] progressBars = new Rectangle2D[2];
    if (percentComplete == null) {
        return progressBars;
    }

    double percent = percentComplete.doubleValue();
    double progressStart = getStartPercent();
    double progressEnd = getEndPercent();
    double progressBreadth = barBreadth * (progressEnd - progressStart);
    double progressOffset = barStart + progressStart * barBreadth;

    if (orientation == PlotOrientation.HORIZONTAL) {
        progressBars[0] = new Rectangle2D.Double(
                translatedStart,
                progressOffset,
                barLength * percent,
                progressBreadth);
        progressBars[1] = new Rectangle2D.Double(
                translatedStart + barLength * percent,
                progressOffset,
                barLength * (1.0 - percent),
                progressBreadth);
    } else {
        progressBars[0] = new Rectangle2D.Double(
                progressOffset,
                translatedStart + barLength * (1.0 - percent),
                progressBreadth,
                barLength * percent);
        progressBars[1] = new Rectangle2D.Double(
                progressOffset,
                translatedStart,
                progressBreadth,
                barLength * (1.0 - percent));
    }

    return progressBars;
}

private void paintTaskBar(Graphics2D g2,
                          CategoryItemRendererState state,
                          int row,
                          int column,
                          Rectangle2D bar,
                          RectangleEdge barBase,
                          Rectangle2D[] progressBars) {
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(
                g2, this, row, column, bar, barBase, true);
    }

    getBarPainter().paintBar(g2, this, row, column, bar, barBase);
    fillProgressBar(g2, progressBars[0], getCompletePaint());
    fillProgressBar(g2, progressBars[1], getIncompletePaint());

    if (isDrawBarOutline()
            && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        g2.setStroke(getItemStroke(row, column));
        g2.setPaint(getItemOutlinePaint(row, column));
        g2.draw(bar);
    }
}

private void fillProgressBar(Graphics2D g2,
                             Rectangle2D progressBar,
                             Paint paint) {
    if (progressBar != null) {
        g2.setPaint(paint);
        g2.fill(progressBar);
    }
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

private void updateTaskCrosshair(CategoryItemRendererState state,
                                 Rectangle2D dataArea,
                                 CategoryPlot plot,
                                 CategoryAxis domainAxis,
                                 GanttCategoryDataset dataset,
                                 int row,
                                 int column,
                                 double endValue,
                                 double translatedEnd,
                                 PlotOrientation orientation) {
    Comparable columnKey = dataset.getColumnKey(column);
    Comparable rowKey = dataset.getRowKey(row);
    double categoryMiddle = domainAxis.getCategorySeriesMiddle(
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
            endValue,
            plot.indexOf(dataset),
            categoryMiddle,
            translatedEnd,
            orientation);
}