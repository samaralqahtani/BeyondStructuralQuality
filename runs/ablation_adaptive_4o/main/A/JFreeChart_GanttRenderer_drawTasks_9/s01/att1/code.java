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
        Double[] translatedValues = getTranslatedValues(dataset, rangeAxis, dataArea, rangeAxisLocation, row, column, subInterval);
        if (translatedValues == null) {
            return;
        }

        double translatedValue0 = translatedValues[0];
        double translatedValue1 = translatedValues[1];

        double rectStart = calculateBarW0(plot, orientation, dataArea, domainAxis, state, row, column);
        double rectLength = Math.abs(translatedValue1 - translatedValue0);
        double rectBreadth = state.getBarWidth();

        Rectangle2D bar = createBar(plot, orientation, translatedValue0, rectStart, rectLength, rectBreadth);
        RectangleEdge barBase = (orientation == PlotOrientation.HORIZONTAL) ? RectangleEdge.LEFT : RectangleEdge.BOTTOM;

        Rectangle2D[] completionBars = createCompletionBars(dataset, orientation, rectStart, rectBreadth, translatedValue0, rectLength, row, column, subInterval);

        drawBar(g2, bar, barBase, completionBars);

        if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
            drawBarOutline(g2, bar, row, column);
        }

        if (subInterval == subIntervalCount - 1) {
            updateCrosshair(state, dataset, domainAxis, plot, row, column, translatedValue1, orientation);
        }

        collectEntityInfo(state, dataset, row, column, bar);
    }
}

private Double[] getTranslatedValues(GanttCategoryDataset dataset, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge rangeAxisLocation, int row, int column, int subInterval) {
    Number startValue = dataset.getStartValue(row, column, subInterval);
    Number endValue = dataset.getEndValue(row, column, subInterval);

    if (startValue == null || endValue == null) {
        return null;
    }

    double translatedValue0 = rangeAxis.valueToJava2D(startValue.doubleValue(), dataArea, rangeAxisLocation);
    double translatedValue1 = rangeAxis.valueToJava2D(endValue.doubleValue(), dataArea, rangeAxisLocation);

    if (translatedValue1 < translatedValue0) {
        double temp = translatedValue1;
        translatedValue1 = translatedValue0;
        translatedValue0 = temp;
    }

    return new Double[]{translatedValue0, translatedValue1};
}

private Rectangle2D createBar(CategoryPlot plot, PlotOrientation orientation, double translatedValue0, double rectStart, double rectLength, double rectBreadth) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(translatedValue0, rectStart, rectLength, rectBreadth);
    } else {
        return new Rectangle2D.Double(rectStart, translatedValue0, rectBreadth, rectLength);
    }
}

private Rectangle2D[] createCompletionBars(GanttCategoryDataset dataset, PlotOrientation orientation, double rectStart, double rectBreadth, double translatedValue0, double rectLength, int row, int column, int subInterval) {
    Number percent = dataset.getPercentComplete(row, column, subInterval);
    if (percent == null) {
        return new Rectangle2D[]{null, null};
    }

    double p = percent.doubleValue();
    double start = getStartPercent();
    double end = getEndPercent();

    if (orientation == PlotOrientation.HORIZONTAL) {
        Rectangle2D completeBar = new Rectangle2D.Double(translatedValue0, rectStart + start * rectBreadth, rectLength * p, rectBreadth * (end - start));
        Rectangle2D incompleteBar = new Rectangle2D.Double(translatedValue0 + rectLength * p, rectStart + start * rectBreadth, rectLength * (1 - p), rectBreadth * (end - start));
        return new Rectangle2D[]{completeBar, incompleteBar};
    } else {
        Rectangle2D completeBar = new Rectangle2D.Double(rectStart + start * rectBreadth, translatedValue0 + rectLength * (1 - p), rectBreadth * (end - start), rectLength * p);
        Rectangle2D incompleteBar = new Rectangle2D.Double(rectStart + start * rectBreadth, translatedValue0, rectBreadth * (end - start), rectLength * (1 - p));
        return new Rectangle2D[]{completeBar, incompleteBar};
    }
}

private void drawBar(Graphics2D g2, Rectangle2D bar, RectangleEdge barBase, Rectangle2D[] completionBars) {
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, 0, 0, bar, barBase, true);
    }
    getBarPainter().paintBar(g2, this, 0, 0, bar, barBase);

    if (completionBars[0] != null) {
        g2.setPaint(getCompletePaint());
        g2.fill(completionBars[0]);
    }
    if (completionBars[1] != null) {
        g2.setPaint(getIncompletePaint());
        g2.fill(completionBars[1]);
    }
}

private void drawBarOutline(Graphics2D g2, Rectangle2D bar, int row, int column) {
    g2.setStroke(getItemStroke(row, column));
    g2.setPaint(getItemOutlinePaint(row, column));
    g2.draw(bar);
}

private void updateCrosshair(CategoryItemRendererState state, GanttCategoryDataset dataset, CategoryAxis domainAxis, CategoryPlot plot, int row, int column, double translatedValue1, PlotOrientation orientation) {
    int datasetIndex = plot.indexOf(dataset);
    Comparable columnKey = dataset.getColumnKey(column);
    Comparable rowKey = dataset.getRowKey(row);
    double xx = domainAxis.getCategorySeriesMiddle(columnKey, rowKey, dataset, getItemMargin(), state.getDataArea(), plot.getDomainAxisEdge());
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