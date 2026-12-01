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
    double rectStart = calculateBarW0(plot, orientation, dataArea,
            domainAxis, state, row, column);
    double rectBreadth = state.getBarWidth();
    RectangleEdge barBase = getBarBase(orientation);

    for (int subinterval = 0; subinterval < count; subinterval++) {
        Number startValue = dataset.getStartValue(
                row, column, subinterval);
        Number endValue = dataset.getEndValue(row, column, subinterval);

        if (startValue == null || endValue == null) {
            return;
        }

        double translatedStart = rangeAxis.valueToJava2D(
                startValue.doubleValue(), dataArea, rangeAxisLocation);
        double translatedEnd = rangeAxis.valueToJava2D(
                endValue.doubleValue(), dataArea, rangeAxisLocation);

        if (translatedEnd < translatedStart) {
            double temporaryValue = translatedStart;
            translatedStart = translatedEnd;
            translatedEnd = temporaryValue;
        }

        double rectLength = translatedEnd - translatedStart;
        Rectangle2D bar = createTaskBar(orientation, translatedStart,
                rectStart, rectLength, rectBreadth);
        Rectangle2D[] progressBars = createProgressBars(
                orientation, dataset.getPercentComplete(
                        row, column, subinterval),
                translatedStart, rectStart, rectLength, rectBreadth);

        paintTaskBars(g2, state, row, column, bar, barBase, progressBars);

        if (subinterval == count - 1) {
            updateTaskCrosshair(state, dataArea, plot, domainAxis, dataset,
                    row, column, endValue, translatedEnd, orientation);
        }

        addTaskEntity(state, dataset, row, column, bar);
    }
}

private RectangleEdge getBarBase(PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return RectangleEdge.LEFT;
    }
    if (orientation == PlotOrientation.VERTICAL) {
        return RectangleEdge.BOTTOM;
    }
    return null;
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
    if (orientation == PlotOrientation.VERTICAL) {
        return new Rectangle2D.Double(rectStart, translatedStart,
                rectBreadth, rectLength);
    }
    return null;
}

private Rectangle2D[] createProgressBars(PlotOrientation orientation,
                                         Number percentComplete,
                                         double translatedStart,
                                         double rectStart,
                                         double rectLength,
                                         double rectBreadth) {
    Rectangle2D[] bars = new Rectangle2D[2];
    if (percentComplete == null) {
        return bars;
    }

    double percent = percentComplete.doubleValue();
    double start = getStartPercent();
    double breadth = rectBreadth * (getEndPercent() - start);
    double progressStart = rectStart + start * rectBreadth;

    if (orientation == PlotOrientation.HORIZONTAL) {
        bars[0] = new Rectangle2D.Double(
                translatedStart, progressStart,
                rectLength * percent, breadth);
        bars[1] = new Rectangle2D.Double(
                translatedStart + rectLength * percent, progressStart,
                rectLength * (1.0 - percent), breadth);
    }
    else if (orientation == PlotOrientation.VERTICAL) {
        bars[0] = new Rectangle2D.Double(
                progressStart,
                translatedStart + rectLength * (1.0 - percent),
                breadth, rectLength * percent);
        bars[1] = new Rectangle2D.Double(
                progressStart, translatedStart,
                breadth, rectLength * (1.0 - percent));
    }

    return bars;
}

private void paintTaskBars(Graphics2D g2,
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
                             Rectangle2D bar,
                             Paint paint) {
    if (bar != null) {
        g2.setPaint(paint);
        g2.fill(bar);
    }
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
    double domainValue = domainAxis.getCategorySeriesMiddle(
            columnKey, rowKey, dataset, getItemMargin(), dataArea,
            plot.getDomainAxisEdge());

    updateCrosshairValues(state.getCrosshairState(), rowKey, columnKey,
            endValue.doubleValue(), plot.indexOf(dataset), domainValue,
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