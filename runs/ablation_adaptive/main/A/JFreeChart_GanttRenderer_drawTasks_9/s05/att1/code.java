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
        double[] translatedValues = getTranslatedValues(dataset, dataArea, rangeAxis, rangeAxisLocation, row, column, subinterval);
        if (translatedValues == null) {
            return;
        }

        double rectStart = calculateBarW0(plot, orientation, dataArea, domainAxis, state, row, column);
        double rectLength = Math.abs(translatedValues[1] - translatedValues[0]);
        double rectBreadth = state.getBarWidth();

        Rectangle2D bar = getBar(orientation, translatedValues[0], rectStart, rectLength, rectBreadth);
        RectangleEdge barBase = orientation == PlotOrientation.HORIZONTAL ? RectangleEdge.LEFT : RectangleEdge.BOTTOM;

        drawBars(g2, dataset, row, column, subinterval, orientation, translatedValues[0], rectStart, rectLength, rectBreadth, bar, barBase);

        if (subinterval == count - 1) {
            updateCrosshair(state, dataset, plot, domainAxis, dataArea, value1, translatedValues[1], orientation);
        }

        if (state.getInfo() != null) {
            EntityCollection entities = state.getEntityCollection();
            if (entities != null) {
                addItemEntity(entities, dataset, row, column, bar);
            }
        }
    }
}

private double[] getTranslatedValues(GanttCategoryDataset dataset, Rectangle2D dataArea, ValueAxis rangeAxis, RectangleEdge rangeAxisLocation, int row, int column, int subinterval) {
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

    return new double[]{translatedValue0, translatedValue1};
}

private Rectangle2D getBar(PlotOrientation orientation, double translatedValue0, double rectStart, double rectLength, double rectBreadth) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(translatedValue0, rectStart, rectLength, rectBreadth);
    } else {
        return new Rectangle2D.Double(rectStart, translatedValue0, rectBreadth, rectLength);
    }
}

private void drawBars(Graphics2D g2, GanttCategoryDataset dataset, int row, int column, int subinterval, PlotOrientation orientation, double translatedValue0, double rectStart, double rectLength, double rectBreadth, Rectangle2D bar, RectangleEdge barBase) {
    Number percent = dataset.getPercentComplete(row, column, subinterval);
    double start = getStartPercent();
    double end = getEndPercent();
    if (percent != null) {
        double p = percent.doubleValue();
        Rectangle2D completeBar = getCompleteBar(orientation, translatedValue0, rectStart, rectLength, rectBreadth, p, start, end);
        Rectangle2D incompleteBar = getIncompleteBar(orientation, translatedValue0, rectStart, rectLength, rectBreadth, p, start, end);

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
        if (isDrawBarOutline() && rectBreadth > BAR_OUTLINE_WIDTH_THRESHOLD) {
            g2.setStroke(getItemStroke(row, column));
            g2.setPaint(getItemOutlinePaint(row, column));
            g2.draw(bar);
        }
    }
}

private void updateCrosshair(CategoryItemRendererState state, GanttCategoryDataset dataset, CategoryPlot plot, CategoryAxis domainAxis, Rectangle2D dataArea, Number value1, double translatedValue1, PlotOrientation orientation) {
    int datasetIndex = plot.indexOf(dataset);
    Comparable columnKey = dataset.getColumnKey(column);
    Comparable rowKey = dataset.getRowKey(row);
    double xx = domainAxis.getCategorySeriesMiddle(columnKey, rowKey, dataset, getItemMargin(), dataArea, plot.getDomainAxisEdge());
    updateCrosshairValues(state.getCrosshairState(), rowKey, columnKey, value1.doubleValue(), datasetIndex, xx, translatedValue1, orientation);
}