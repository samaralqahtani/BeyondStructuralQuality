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
        Number startValue = dataset.getStartValue(row, column, subinterval);
        Number endValue = dataset.getEndValue(row, column, subinterval);

        if (startValue == null || endValue == null) {
            continue;
        }

        double translatedStart = rangeAxis.valueToJava2D(startValue.doubleValue(), dataArea, rangeAxisLocation);
        double translatedEnd = rangeAxis.valueToJava2D(endValue.doubleValue(), dataArea, rangeAxisLocation);

        if (translatedEnd < translatedStart) {
            double temp = translatedEnd;
            translatedEnd = translatedStart;
            translatedStart = temp;
        }

        double rectStart = calculateBarW0(plot, orientation, dataArea, domainAxis, state, row, column);
        double rectLength = Math.abs(translatedEnd - translatedStart);
        double rectBreadth = state.getBarWidth();

        Rectangle2D bar = createBarRectangle(orientation, translatedStart, rectStart, rectLength, rectBreadth);
        RectangleEdge barBase = (orientation == PlotOrientation.HORIZONTAL) ? RectangleEdge.LEFT : RectangleEdge.BOTTOM;

        Rectangle2D[] taskBars = createTaskBars(dataset, row, column, subinterval, orientation, translatedStart, rectStart, rectLength, rectBreadth);
        Rectangle2D completeBar = taskBars[0];
        Rectangle2D incompleteBar = taskBars[1];

        drawBarShadow(g2, plot, bar, barBase, row, column);
        drawBar(g2, bar, barBase, row, column);

        fillTaskBars(g2, completeBar, incompleteBar);

        if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
            drawBarOutline(g2, bar, row, column);
        }

        if (subinterval == subIntervalCount - 1) {
            updateCrosshair(state, dataset, row, column, endValue, domainAxis, dataArea, plot, translatedEnd);
        }

        collectEntityInfo(state, dataset, row, column, bar);
    }
}

private Rectangle2D createBarRectangle(PlotOrientation orientation, double translatedStart, double rectStart, double rectLength, double rectBreadth) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(translatedStart, rectStart, rectLength, rectBreadth);
    } else {
        return new Rectangle2D.Double(rectStart, translatedStart, rectBreadth, rectLength);
    }
}

private Rectangle2D[] createTaskBars(GanttCategoryDataset dataset, int row, int column, int subinterval, PlotOrientation orientation,
                                     double translatedStart, double rectStart, double rectLength, double rectBreadth) {
    Number percent = dataset.getPercentComplete(row, column, subinterval);
    if (percent == null) {
        return new Rectangle2D[]{null, null};
    }

    double p = percent.doubleValue();
    double start = getStartPercent();
    double end = getEndPercent();

    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D[]{
                new Rectangle2D.Double(translatedStart, rectStart + start * rectBreadth, rectLength * p, rectBreadth * (end - start)),
                new Rectangle2D.Double(translatedStart + rectLength * p, rectStart + start * rectBreadth, rectLength * (1 - p), rectBreadth * (end - start))
        };
    } else {
        return new Rectangle2D[]{
                new Rectangle2D.Double(rectStart + start * rectBreadth, translatedStart + rectLength * (1 - p), rectBreadth * (end - start), rectLength * p),
                new Rectangle2D.Double(rectStart + start * rectBreadth, translatedStart, rectBreadth * (end - start), rectLength * (1 - p))
        };
    }
}

private void drawBarShadow(Graphics2D g2, CategoryPlot plot, Rectangle2D bar, RectangleEdge barBase, int row, int column) {
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, row, column, bar, barBase, true);
    }
}

private void drawBar(Graphics2D g2, Rectangle2D bar, RectangleEdge barBase, int row, int column) {
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);
}

private void fillTaskBars(Graphics2D g2, Rectangle2D completeBar, Rectangle2D incompleteBar) {
    if (completeBar != null) {
        g2.setPaint(getCompletePaint());
        g2.fill(completeBar);
    }
    if (incompleteBar != null) {
        g2.setPaint(getIncompletePaint());
        g2.fill(incompleteBar);
    }
}

private void drawBarOutline(Graphics2D g2, Rectangle2D bar, int row, int column) {
    g2.setStroke(getItemStroke(row, column));
    g2.setPaint(getItemOutlinePaint(row, column));
    g2.draw(bar);
}

private void updateCrosshair(CategoryItemRendererState state, GanttCategoryDataset dataset, int row, int column, Number endValue,
                             CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, double translatedEnd) {
    int datasetIndex = plot.indexOf(dataset);
    Comparable columnKey = dataset.getColumnKey(column);
    Comparable rowKey = dataset.getRowKey(row);
    double xx = domainAxis.getCategorySeriesMiddle(columnKey, rowKey, dataset, getItemMargin(), dataArea, plot.getDomainAxisEdge());
    updateCrosshairValues(state.getCrosshairState(), rowKey, columnKey, endValue.doubleValue(), datasetIndex, xx, translatedEnd, plot.getOrientation());
}

private void collectEntityInfo(CategoryItemRendererState state, GanttCategoryDataset dataset, int row, int column, Rectangle2D bar) {
    if (state.getInfo() != null) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, bar);
        }
    }
}