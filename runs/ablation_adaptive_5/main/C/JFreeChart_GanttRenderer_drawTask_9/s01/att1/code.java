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

    double java2dValue0 = rangeAxis.valueToJava2D(
            endValue.doubleValue(), dataArea, rangeAxisEdge);
    double java2dValue1 = rangeAxis.valueToJava2D(
            startValue.doubleValue(), dataArea, rangeAxisEdge);

    if (java2dValue1 < java2dValue0) {
        double temporaryValue = java2dValue1;
        java2dValue1 = java2dValue0;
        java2dValue0 = temporaryValue;

        Number temporaryNumber = startValue;
        startValue = endValue;
        endValue = temporaryNumber;
    }

    double barStart = calculateBarW0(plot, orientation, dataArea,
            domainAxis, state, row, column);
    double barBreadth = state.getBarWidth();
    double barLength = Math.abs(java2dValue1 - java2dValue0);

    Rectangle2D bar = createTaskBar(orientation, java2dValue0,
            java2dValue1, barStart, barBreadth, barLength);
    RectangleEdge barBase = getTaskBarBase(orientation);

    paintTaskBar(g2, bar, barBase, row, column);
    paintTaskProgress(g2, dataset, row, column, orientation,
            java2dValue0, java2dValue1, barStart, barBreadth, barLength);
    drawTaskBarOutline(g2, state, bar, row, column);
    drawTaskLabel(g2, dataset, plot, bar, row, column);
    updateTaskCrosshair(state, dataArea, plot, domainAxis, dataset,
            row, column, startValue.doubleValue(), java2dValue1,
            orientation);
    addTaskEntity(state, dataset, row, column, bar);
}

private Rectangle2D createTaskBar(PlotOrientation orientation,
                                  double java2dValue0,
                                  double java2dValue1,
                                  double barStart,
                                  double barBreadth,
                                  double barLength) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(java2dValue0, barStart,
                barLength, barBreadth);
    }
    if (orientation == PlotOrientation.VERTICAL) {
        return new Rectangle2D.Double(barStart, java2dValue1,
                barBreadth, barLength);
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
                          Rectangle2D bar,
                          RectangleEdge barBase,
                          int row,
                          int column) {
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, row, column, bar,
                barBase, true);
    }
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);
}

private void paintTaskProgress(Graphics2D g2,
                               GanttCategoryDataset dataset,
                               int row,
                               int column,
                               PlotOrientation orientation,
                               double java2dValue0,
                               double java2dValue1,
                               double barStart,
                               double barBreadth,
                               double barLength) {
    Number percentComplete = dataset.getPercentComplete(row, column);
    if (percentComplete == null) {
        return;
    }

    double percent = percentComplete.doubleValue();
    double progressStart = getStartPercent();
    double progressEnd = getEndPercent();
    Rectangle2D completeBar = null;
    Rectangle2D incompleteBar = null;

    if (orientation == PlotOrientation.HORIZONTAL) {
        completeBar = new Rectangle2D.Double(
                java2dValue0,
                barStart + progressStart * barBreadth,
                barLength * percent,
                barBreadth * (progressEnd - progressStart));
        incompleteBar = new Rectangle2D.Double(
                java2dValue0 + barLength * percent,
                barStart + progressStart * barBreadth,
                barLength * (1.0 - percent),
                barBreadth * (progressEnd - progressStart));
    }
    else if (orientation == PlotOrientation.VERTICAL) {
        completeBar = new Rectangle2D.Double(
                barStart + progressStart * barBreadth,
                java2dValue1 + barLength * (1.0 - percent),
                barBreadth * (progressEnd - progressStart),
                barLength * percent);
        incompleteBar = new Rectangle2D.Double(
                barStart + progressStart * barBreadth,
                java2dValue1,
                barBreadth * (progressEnd - progressStart),
                barLength * (1.0 - percent));
    }

    if (completeBar != null) {
        g2.setPaint(getCompletePaint());
        g2.fill(completeBar);
    }
    if (incompleteBar != null) {
        g2.setPaint(getIncompletePaint());
        g2.fill(incompleteBar);
    }
}

private void drawTaskBarOutline(Graphics2D g2,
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
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                false);
    }
}

private void updateTaskCrosshair(CategoryItemRendererState state,
                                 Rectangle2D dataArea,
                                 CategoryPlot plot,
                                 CategoryAxis domainAxis,
                                 GanttCategoryDataset dataset,
                                 int row,
                                 int column,
                                 double rangeValue,
                                 double java2dRangeValue,
                                 PlotOrientation orientation) {
    Comparable columnKey = dataset.getColumnKey(column);
    Comparable rowKey = dataset.getRowKey(row);
    double domainValue = domainAxis.getCategorySeriesMiddle(
            columnKey, rowKey, dataset, getItemMargin(), dataArea,
            plot.getDomainAxisEdge());

    updateCrosshairValues(state.getCrosshairState(), rowKey, columnKey,
            rangeValue, plot.indexOf(dataset), domainValue,
            java2dRangeValue, orientation);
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