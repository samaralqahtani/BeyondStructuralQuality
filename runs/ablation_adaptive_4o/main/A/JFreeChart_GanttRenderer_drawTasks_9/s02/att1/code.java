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

    for (int subinterval = 0; subinterval < subIntervalCount; subinterval++) {
        Double[] intervalValues = getIntervalValues(dataset, row, column, subinterval, rangeAxis, dataArea, rangeAxisLocation);
        if (intervalValues == null) {
            return;
        }

        double translatedValue0 = intervalValues[0];
        double translatedValue1 = intervalValues[1];

        double rectStart = calculateBarW0(plot, orientation, dataArea, domainAxis, state, row, column);
        double rectLength = Math.abs(translatedValue1 - translatedValue0);
        double rectBreadth = state.getBarWidth();

        Rectangle2D bar = createBarRectangle(orientation, translatedValue0, rectStart, rectLength, rectBreadth);
        RectangleEdge barBase = getBarBase(orientation);

        drawBar(g2, state, row, column, bar, barBase);

        Rectangle2D[] completionBars = createCompletionBars(dataset, row, column, subinterval, orientation, translatedValue0, rectStart, rectLength, rectBreadth);
        drawCompletionBars(g2, completionBars);

        drawBarOutline(g2, state, row, column, bar);

        if (subinterval == subIntervalCount - 1) {
            updateCrosshair(state, dataset, row, column, domainAxis, dataArea, plot, translatedValue1, orientation);
        }

        collectEntityInfo(state, dataset, row, column, bar);
    }
}

private Double[] getIntervalValues(GanttCategoryDataset dataset, int row, int column, int subinterval, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge rangeAxisLocation) {
    Number value0 = dataset.getStartValue(row, column, subinterval);
    Number value1 = dataset.getEndValue(row, column, subinterval);

    if (value0 == null || value1 == null) {
        return null;
    }

    double translatedValue0 = rangeAxis.valueToJava2D(value0.doubleValue(), dataArea, rangeAxisLocation);
    double translatedValue1 = rangeAxis.valueToJava2D(value1.doubleValue(), dataArea, rangeAxisLocation);

    if (translatedValue1 < translatedValue0) {
        double temp = translatedValue1;
        translatedValue1 = translatedValue0;
        translatedValue0 = temp;
    }

    return new Double[]{translatedValue0, translatedValue1};
}

private Rectangle2D createBarRectangle(PlotOrientation orientation, double translatedValue0, double rectStart, double rectLength, double rectBreadth) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(translatedValue0, rectStart, rectLength, rectBreadth);
    } else {
        return new Rectangle2D.Double(rectStart, translatedValue0, rectBreadth, rectLength);
    }
}

private RectangleEdge getBarBase(PlotOrientation orientation) {
    return (orientation == PlotOrientation.HORIZONTAL) ? RectangleEdge.LEFT : RectangleEdge.BOTTOM;
}

private void drawBar(Graphics2D g2, CategoryItemRendererState state, int row, int column, Rectangle2D bar, RectangleEdge barBase) {
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, row, column, bar, barBase, true);
    }
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);
}

private Rectangle2D[] createCompletionBars(GanttCategoryDataset dataset, int row, int column, int subinterval, PlotOrientation orientation, double translatedValue0, double rectStart, double rectLength, double rectBreadth) {
    Number percent = dataset.getPercentComplete(row, column, subinterval);
    if (percent == null) {
        return null;
    }

    double p = percent.doubleValue();
    double start = getStartPercent();
    double end = getEndPercent();

    Rectangle2D completeBar;
    Rectangle2D incompleteBar;

    if (orientation == PlotOrientation.HORIZONTAL) {
        completeBar = new Rectangle2D.Double(translatedValue0, rectStart + start * rectBreadth, rectLength * p, rectBreadth * (end - start));
        incompleteBar = new Rectangle2D.Double(translatedValue0 + rectLength * p, rectStart + start * rectBreadth, rectLength * (1 - p), rectBreadth * (end - start));
    } else {
        completeBar = new Rectangle2D.Double(rectStart + start * rectBreadth, translatedValue0 + rectLength * (1 - p), rectBreadth * (end - start), rectLength * p);
        incompleteBar = new Rectangle2D.Double(rectStart + start * rectBreadth, translatedValue0, rectBreadth * (end - start), rectLength * (1 - p));
    }

    return new Rectangle2D[]{completeBar, incompleteBar};
}

private void drawCompletionBars(Graphics2D g2, Rectangle2D[] completionBars) {
    if (completionBars == null) {
        return;
    }

    Rectangle2D completeBar = completionBars[0];
    Rectangle2D incompleteBar = completionBars[1];

    if (completeBar != null) {
        g2.setPaint(getCompletePaint());
        g2.fill(completeBar);
    }
    if (incompleteBar != null) {
        g2.setPaint(getIncompletePaint());
        g2.fill(incompleteBar);
    }
}

private void drawBarOutline(Graphics2D g2, CategoryItemRendererState state, int row, int column, Rectangle2D bar) {
    if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        g2.setStroke(getItemStroke(row, column));
        g2.setPaint(getItemOutlinePaint(row, column));
        g2.draw(bar);
    }
}

private void updateCrosshair(CategoryItemRendererState state, GanttCategoryDataset dataset, int row, int column, CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, double translatedValue1, PlotOrientation orientation) {
    int datasetIndex = plot.indexOf(dataset);
    Comparable columnKey = dataset.getColumnKey(column);
    Comparable rowKey = dataset.getRowKey(row);
    double xx = domainAxis.getCategorySeriesMiddle(columnKey, rowKey, dataset, getItemMargin(), dataArea, plot.getDomainAxisEdge());
    updateCrosshairValues(state.getCrosshairState(), rowKey, columnKey, dataset.getEndValue(row, column, dataset.getSubIntervalCount(row, column) - 1).doubleValue(), datasetIndex, xx, translatedValue1, orientation);
}

private void collectEntityInfo(CategoryItemRendererState state, GanttCategoryDataset dataset, int row, int column, Rectangle2D bar) {
    if (state.getInfo() != null) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, bar);
        }
    }
}