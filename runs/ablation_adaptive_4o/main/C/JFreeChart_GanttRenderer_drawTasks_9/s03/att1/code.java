protected void drawTasks(Graphics2D g2,
                         CategoryItemRendererState state,
                         Rectangle2D dataArea,
                         CategoryPlot plot,
                         CategoryAxis domainAxis,
                         ValueAxis rangeAxis,
                         GanttCategoryDataset dataset,
                         int row,
                         int column) {

    int subIntervalCount = dataset.getSubIntervalCount(row, column);
    if (subIntervalCount == 0) {
        drawTask(g2, state, dataArea, plot, domainAxis, rangeAxis, dataset, row, column);
        return;
    }

    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();

    for (int subInterval = 0; subInterval < subIntervalCount; subInterval++) {
        Double[] intervalValues = getIntervalValues(dataset, row, column, subInterval, rangeAxis, dataArea, rangeAxisLocation);
        if (intervalValues == null) {
            return;
        }

        double translatedValue0 = intervalValues[0];
        double translatedValue1 = intervalValues[1];
        if (translatedValue1 < translatedValue0) {
            double temp = translatedValue1;
            translatedValue1 = translatedValue0;
            translatedValue0 = temp;
        }

        double rectStart = calculateBarW0(plot, orientation, dataArea, domainAxis, state, row, column);
        double rectLength = Math.abs(translatedValue1 - translatedValue0);
        double rectBreadth = state.getBarWidth();

        Rectangle2D bar = createBarRectangle(plot, orientation, translatedValue0, rectStart, rectLength, rectBreadth);
        RectangleEdge barBase = getBarBase(plot, orientation);

        Rectangle2D[] taskBars = createTaskBars(dataset, row, column, subInterval, orientation, translatedValue0, rectStart, rectLength, rectBreadth);
        Rectangle2D completeBar = taskBars[0];
        Rectangle2D incompleteBar = taskBars[1];

        drawBar(g2, bar, barBase, completeBar, incompleteBar, row, column, state);

        if (subInterval == subIntervalCount - 1) {
            updateCrosshair(plot, dataset, domainAxis, state, row, column, dataArea, translatedValue1, orientation);
        }

        collectEntityInfo(state, dataset, row, column, bar);
    }
}

private Double[] getIntervalValues(GanttCategoryDataset dataset, int row, int column, int subInterval, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge rangeAxisLocation) {
    Number startValue = dataset.getStartValue(row, column, subInterval);
    Number endValue = dataset.getEndValue(row, column, subInterval);

    if (startValue == null || endValue == null) {
        return null;
    }

    double translatedValue0 = rangeAxis.valueToJava2D(startValue.doubleValue(), dataArea, rangeAxisLocation);
    double translatedValue1 = rangeAxis.valueToJava2D(endValue.doubleValue(), dataArea, rangeAxisLocation);

    return new Double[]{translatedValue0, translatedValue1};
}

private Rectangle2D createBarRectangle(CategoryPlot plot, PlotOrientation orientation, double translatedValue0, double rectStart, double rectLength, double rectBreadth) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(translatedValue0, rectStart, rectLength, rectBreadth);
    } else {
        return new Rectangle2D.Double(rectStart, translatedValue0, rectBreadth, rectLength);
    }
}

private RectangleEdge getBarBase(CategoryPlot plot, PlotOrientation orientation) {
    return (orientation == PlotOrientation.HORIZONTAL) ? RectangleEdge.LEFT : RectangleEdge.BOTTOM;
}

private Rectangle2D[] createTaskBars(GanttCategoryDataset dataset, int row, int column, int subInterval, PlotOrientation orientation, double translatedValue0, double rectStart, double rectLength, double rectBreadth) {
    Number percent = dataset.getPercentComplete(row, column, subInterval);
    if (percent == null) {
        return new Rectangle2D[]{null, null};
    }

    double p = percent.doubleValue();
    double start = getStartPercent();
    double end = getEndPercent();

    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D[]{
                new Rectangle2D.Double(translatedValue0, rectStart + start * rectBreadth, rectLength * p, rectBreadth * (end - start)),
                new Rectangle2D.Double(translatedValue0 + rectLength * p, rectStart + start * rectBreadth, rectLength * (1 - p), rectBreadth * (end - start))
        };
    } else {
        return new Rectangle2D[]{
                new Rectangle2D.Double(rectStart + start * rectBreadth, translatedValue0 + rectLength * (1 - p), rectBreadth * (end - start), rectLength * p),
                new Rectangle2D.Double(rectStart + start * rectBreadth, translatedValue0, rectBreadth * (end - start), rectLength * (1 - p))
        };
    }
}

private void drawBar(Graphics2D g2, Rectangle2D bar, RectangleEdge barBase, Rectangle2D completeBar, Rectangle2D incompleteBar, int row, int column, CategoryItemRendererState state) {
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, row, column, bar, barBase, true);
    }
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);

    if (completeBar != null) {
        g2.setPaint(getCompletePaint());
        g2.fill(completeBar);
    }
    if (incompleteBar != null) {
        g2.setPaint(getIncompletePaint());
        g2.fill(incompleteBar);
    }

    if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        g2.setStroke(getItemStroke(row, column));
        g2.setPaint(getItemOutlinePaint(row, column));
        g2.draw(bar);
    }
}

private void updateCrosshair(CategoryPlot plot, GanttCategoryDataset dataset, CategoryAxis domainAxis, CategoryItemRendererState state, int row, int column, Rectangle2D dataArea, double translatedValue1, PlotOrientation orientation) {
    int datasetIndex = plot.indexOf(dataset);
    Comparable columnKey = dataset.getColumnKey(column);
    Comparable rowKey = dataset.getRowKey(row);
    double xx = domainAxis.getCategorySeriesMiddle(columnKey, rowKey, dataset, getItemMargin(), dataArea, plot.getDomainAxisEdge());
    updateCrosshairValues(state.getCrosshairState(), rowKey, columnKey, translatedValue1, datasetIndex, xx, translatedValue1, orientation);
}

private void collectEntityInfo(CategoryItemRendererState state, GanttCategoryDataset dataset, int row, int column, Rectangle2D bar) {
    if (state.getInfo() != null) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, bar);
        }
    }
}