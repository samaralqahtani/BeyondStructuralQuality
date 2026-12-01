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
    boolean horizontal = orientation == PlotOrientation.HORIZONTAL;
    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    double barStart = calculateBarW0(plot, orientation, dataArea,
            domainAxis, state, row, column);
    double barWidth = state.getBarWidth();
    RectangleEdge barBase = horizontal
            ? RectangleEdge.LEFT : RectangleEdge.BOTTOM;

    for (int subinterval = 0;
         subinterval < subintervalCount;
         subinterval++) {

        Number startValue = dataset.getStartValue(
                row, column, subinterval);
        Number endValue = dataset.getEndValue(row, column, subinterval);
        if (startValue == null || endValue == null) {
            return;
        }

        double translatedStart = rangeAxis.valueToJava2D(
                startValue.doubleValue(), dataArea, rangeAxisEdge);
        double translatedEnd = rangeAxis.valueToJava2D(
                endValue.doubleValue(), dataArea, rangeAxisEdge);

        if (translatedEnd < translatedStart) {
            double temporaryValue = translatedStart;
            translatedStart = translatedEnd;
            translatedEnd = temporaryValue;
        }

        double barLength = Math.abs(translatedEnd - translatedStart);
        Rectangle2D bar = createTaskBar(horizontal, translatedStart,
                barStart, barLength, barWidth);

        drawTaskBar(g2, state, dataset, row, column, subinterval,
                horizontal, bar, barBase, translatedStart, barStart,
                barLength, barWidth);

        if (subinterval == subintervalCount - 1) {
            updateTaskCrosshair(state, plot, domainAxis, dataArea, dataset,
                    row, column, endValue.doubleValue(), translatedEnd,
                    orientation);
        }

        addTaskEntity(state, dataset, row, column, bar);
    }
}

private Rectangle2D createTaskBar(boolean horizontal,
                                  double translatedStart,
                                  double barStart,
                                  double barLength,
                                  double barWidth) {
    if (horizontal) {
        return new Rectangle2D.Double(translatedStart, barStart,
                barLength, barWidth);
    }
    return new Rectangle2D.Double(barStart, translatedStart,
            barWidth, barLength);
}

private void drawTaskBar(Graphics2D g2,
                         CategoryItemRendererState state,
                         GanttCategoryDataset dataset,
                         int row,
                         int column,
                         int subinterval,
                         boolean horizontal,
                         Rectangle2D bar,
                         RectangleEdge barBase,
                         double translatedStart,
                         double barStart,
                         double barLength,
                         double barWidth) {

    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(
                g2, this, row, column, bar, barBase, true);
    }
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);

    Number percentComplete = dataset.getPercentComplete(
            row, column, subinterval);
    if (percentComplete != null) {
        drawTaskProgress(g2, horizontal, translatedStart, barStart,
                barLength, barWidth, percentComplete.doubleValue());
    }

    if (isDrawBarOutline()
            && barWidth > BAR_OUTLINE_WIDTH_THRESHOLD) {
        g2.setStroke(getItemStroke(row, column));
        g2.setPaint(getItemOutlinePaint(row, column));
        g2.draw(bar);
    }
}

private void drawTaskProgress(Graphics2D g2,
                              boolean horizontal,
                              double translatedStart,
                              double barStart,
                              double barLength,
                              double barWidth,
                              double percentComplete) {

    double progressStart = getStartPercent();
    double progressBreadth = barWidth
            * (getEndPercent() - progressStart);
    Rectangle2D completeBar;
    Rectangle2D incompleteBar;

    if (horizontal) {
        double progressY = barStart + progressStart * barWidth;
        completeBar = new Rectangle2D.Double(
                translatedStart,
                progressY,
                barLength * percentComplete,
                progressBreadth);
        incompleteBar = new Rectangle2D.Double(
                translatedStart + barLength * percentComplete,
                progressY,
                barLength * (1.0 - percentComplete),
                progressBreadth);
    }
    else {
        double progressX = barStart + progressStart * barWidth;
        completeBar = new Rectangle2D.Double(
                progressX,
                translatedStart + barLength * (1.0 - percentComplete),
                progressBreadth,
                barLength * percentComplete);
        incompleteBar = new Rectangle2D.Double(
                progressX,
                translatedStart,
                progressBreadth,
                barLength * (1.0 - percentComplete));
    }

    g2.setPaint(getCompletePaint());
    g2.fill(completeBar);
    g2.setPaint(getIncompletePaint());
    g2.fill(incompleteBar);
}

private void updateTaskCrosshair(CategoryItemRendererState state,
                                 CategoryPlot plot,
                                 CategoryAxis domainAxis,
                                 Rectangle2D dataArea,
                                 GanttCategoryDataset dataset,
                                 int row,
                                 int column,
                                 double endValue,
                                 double translatedEnd,
                                 PlotOrientation orientation) {

    Comparable rowKey = dataset.getRowKey(row);
    Comparable columnKey = dataset.getColumnKey(column);
    double categoryMiddle = domainAxis.getCategorySeriesMiddle(
            columnKey, rowKey, dataset, getItemMargin(), dataArea,
            plot.getDomainAxisEdge());

    updateCrosshairValues(state.getCrosshairState(), rowKey, columnKey,
            endValue, plot.indexOf(dataset), categoryMiddle,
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