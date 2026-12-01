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

    double endPosition = rangeAxis.valueToJava2D(
            endValue.doubleValue(), dataArea, rangeAxisEdge);
    double startPosition = rangeAxis.valueToJava2D(
            startValue.doubleValue(), dataArea, rangeAxisEdge);

    Number crosshairValue = startValue;
    if (startPosition < endPosition) {
        double temporaryPosition = startPosition;
        startPosition = endPosition;
        endPosition = temporaryPosition;
        crosshairValue = endValue;
    }

    double barStart = calculateBarW0(
            plot, orientation, dataArea, domainAxis, state, row, column);
    double barBreadth = state.getBarWidth();
    double barLength = startPosition - endPosition;

    Rectangle2D bar = createTaskBar(
            orientation, endPosition, startPosition,
            barStart, barBreadth, barLength);
    RectangleEdge barBase = orientation == PlotOrientation.HORIZONTAL
            ? RectangleEdge.LEFT
            : RectangleEdge.BOTTOM;

    paintTaskBar(g2, row, column, bar, barBase);
    paintTaskProgress(g2, dataset.getPercentComplete(row, column),
            orientation, endPosition, startPosition,
            barStart, barBreadth, barLength);
    drawTaskOutline(g2, state, row, column, bar);
    drawTaskLabelIfVisible(g2, dataset, plot, row, column, bar);

    updateTaskCrosshair(state, dataArea, plot, domainAxis, dataset,
            row, column, crosshairValue, startPosition, orientation);

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private Rectangle2D createTaskBar(PlotOrientation orientation,
                                  double endPosition,
                                  double startPosition,
                                  double barStart,
                                  double barBreadth,
                                  double barLength) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(
                endPosition, barStart, barLength, barBreadth);
    }

    return new Rectangle2D.Double(
            barStart, startPosition, barBreadth, barLength);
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
                               Number percentComplete,
                               PlotOrientation orientation,
                               double endPosition,
                               double startPosition,
                               double barStart,
                               double barBreadth,
                               double barLength) {
    if (percentComplete == null) {
        return;
    }

    double percent = percentComplete.doubleValue();
    double progressStart = getStartPercent();
    double progressEnd = getEndPercent();
    double progressBreadth = barBreadth * (progressEnd - progressStart);
    double progressOffset = barStart + progressStart * barBreadth;

    Rectangle2D completeBar;
    Rectangle2D incompleteBar;

    if (orientation == PlotOrientation.HORIZONTAL) {
        completeBar = new Rectangle2D.Double(
                endPosition,
                progressOffset,
                barLength * percent,
                progressBreadth);

        incompleteBar = new Rectangle2D.Double(
                endPosition + barLength * percent,
                progressOffset,
                barLength * (1.0 - percent),
                progressBreadth);
    } else {
        completeBar = new Rectangle2D.Double(
                progressOffset,
                startPosition + barLength * (1.0 - percent),
                progressBreadth,
                barLength * percent);

        incompleteBar = new Rectangle2D.Double(
                progressOffset,
                startPosition,
                progressBreadth,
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

private void drawTaskLabelIfVisible(Graphics2D g2,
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
                                 Number rangeValue,
                                 double java2dRangeValue,
                                 PlotOrientation orientation) {
    Comparable columnKey = dataset.getColumnKey(column);
    Comparable rowKey = dataset.getRowKey(row);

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
            rangeValue.doubleValue(),
            plot.indexOf(dataset),
            domainValue,
            java2dRangeValue,
            orientation);
}