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
        Number startValue = dataset.getStartValue(row, column, subInterval);
        Number endValue = dataset.getEndValue(row, column, subInterval);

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

        drawBar(g2, bar, barBase, row, column);

        Number percentComplete = dataset.getPercentComplete(row, column, subInterval);
        if (percentComplete != null) {
            drawCompletionBars(g2, orientation, percentComplete.doubleValue(), translatedStart, rectStart, rectLength, rectBreadth);
        }

        if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
            drawBarOutline(g2, bar, row, column);
        }

        if (subInterval == subIntervalCount - 1) {
            updateCrosshair(state, dataset, row, column, endValue, domainAxis, dataArea, plot, orientation);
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

private void drawBar(Graphics2D g2, Rectangle2D bar, RectangleEdge barBase, int row, int column) {
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, row, column, bar, barBase, true);
    }
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);
}

private void drawCompletionBars(Graphics2D g2, PlotOrientation orientation, double percent, double translatedStart, double rectStart, double rectLength, double rectBreadth) {
    double start = getStartPercent();
    double end = getEndPercent();

    Rectangle2D completeBar = null;
    Rectangle2D incompleteBar = null;

    if (orientation == PlotOrientation.HORIZONTAL) {
        completeBar = new Rectangle2D.Double(translatedStart, rectStart + start * rectBreadth, rectLength * percent, rectBreadth * (end - start));
        incompleteBar = new Rectangle2D.Double(translatedStart + rectLength * percent, rectStart + start * rectBreadth, rectLength * (1 - percent), rectBreadth * (end - start));
    } else {
        completeBar = new Rectangle2D.Double(rectStart + start * rectBreadth, translatedStart + rectLength * (1 - percent), rectBreadth * (end - start), rectLength * percent);
        incompleteBar = new Rectangle2D.Double(rectStart + start * rectBreadth, translatedStart, rectBreadth * (end - start), rectLength * (1 - percent));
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

private void drawBarOutline(Graphics2D g2, Rectangle2D bar, int row, int column) {
    g2.setStroke(getItemStroke(row, column));
    g2.setPaint(getItemOutlinePaint(row, column));
    g2.draw(bar);
}

private void updateCrosshair(CategoryItemRendererState state, GanttCategoryDataset dataset, int row, int column, Number endValue, CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, PlotOrientation orientation) {
    int datasetIndex = plot.indexOf(dataset);
    Comparable columnKey = dataset.getColumnKey(column);
    Comparable rowKey = dataset.getRowKey(row);
    double xx = domainAxis.getCategorySeriesMiddle(columnKey, rowKey, dataset, getItemMargin(), dataArea, plot.getDomainAxisEdge());
    state.getCrosshairState().updateCrosshair(rowKey, columnKey, endValue.doubleValue(), datasetIndex, xx, orientation);
}

private void collectEntityInfo(CategoryItemRendererState state, GanttCategoryDataset dataset, int row, int column, Rectangle2D bar) {
    if (state.getInfo() != null) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, bar);
        }
    }
}