protected void drawTask(Graphics2D g2,
                        CategoryItemRendererState state,
                        Rectangle2D dataArea,
                        CategoryPlot plot,
                        CategoryAxis domainAxis,
                        ValueAxis rangeAxis,
                        GanttCategoryDataset dataset,
                        int row,
                        int column) {

    double[] java2dValues = calculateJava2DValues(rangeAxis, dataArea, plot.getRangeAxisEdge(), dataset, row, column);
    if (java2dValues == null) {
        return;
    }

    double rectStart = calculateBarW0(plot, plot.getOrientation(), dataArea, domainAxis, state, row, column);
    double rectBreadth = state.getBarWidth();
    double rectLength = Math.abs(java2dValues[1] - java2dValues[0]);

    Rectangle2D bar = createBar(plot.getOrientation(), java2dValues, rectStart, rectLength, rectBreadth);
    RectangleEdge barBase = plot.getOrientation() == PlotOrientation.HORIZONTAL ? RectangleEdge.LEFT : RectangleEdge.BOTTOM;

    Rectangle2D[] taskBars = createTaskBars(dataset, row, column, plot.getOrientation(), java2dValues, rectStart, rectBreadth, rectLength);
    Rectangle2D completeBar = taskBars[0];
    Rectangle2D incompleteBar = taskBars[1];

    drawBars(g2, row, column, bar, barBase, completeBar, incompleteBar);

    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, false);
    }

    updateCrosshairValues(state, dataset, row, column, java2dValues[1], domainAxis, dataArea, plot.getDomainAxisEdge());

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private double[] calculateJava2DValues(ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge rangeAxisLocation, GanttCategoryDataset dataset, int row, int column) {
    Number value0 = dataset.getEndValue(row, column);
    Number value1 = dataset.getStartValue(row, column);
    if (value0 == null || value1 == null) {
        return null;
    }
    double java2dValue0 = rangeAxis.valueToJava2D(value0.doubleValue(), dataArea, rangeAxisLocation);
    double java2dValue1 = rangeAxis.valueToJava2D(value1.doubleValue(), dataArea, rangeAxisLocation);
    if (java2dValue1 < java2dValue0) {
        return new double[]{java2dValue1, java2dValue0};
    }
    return new double[]{java2dValue0, java2dValue1};
}

private Rectangle2D createBar(PlotOrientation orientation, double[] java2dValues, double rectStart, double rectLength, double rectBreadth) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(java2dValues[0], rectStart, rectLength, rectBreadth);
    } else {
        return new Rectangle2D.Double(rectStart, java2dValues[1], rectBreadth, rectLength);
    }
}

private Rectangle2D[] createTaskBars(GanttCategoryDataset dataset, int row, int column, PlotOrientation orientation, double[] java2dValues, double rectStart, double rectBreadth, double rectLength) {
    Number percent = dataset.getPercentComplete(row, column);
    double start = getStartPercent();
    double end = getEndPercent();
    if (percent != null) {
        double p = percent.doubleValue();
        if (orientation == PlotOrientation.HORIZONTAL) {
            return new Rectangle2D[]{
                    new Rectangle2D.Double(java2dValues[0], rectStart + start * rectBreadth, rectLength * p, rectBreadth * (end - start)),
                    new Rectangle2D.Double(java2dValues[0] + rectLength * p, rectStart + start * rectBreadth, rectLength * (1 - p), rectBreadth * (end - start))
            };
        } else {
            return new Rectangle2D[]{
                    new Rectangle2D.Double(rectStart + start * rectBreadth, java2dValues[1] + rectLength * (1 - p), rectBreadth * (end - start), rectLength * p),
                    new Rectangle2D.Double(rectStart + start * rectBreadth, java2dValues[1], rectBreadth * (end - start), rectLength * (1 - p))
            };
        }
    }
    return new Rectangle2D[]{null, null};
}

private void drawBars(Graphics2D g2, int row, int column, Rectangle2D bar, RectangleEdge barBase, Rectangle2D completeBar, Rectangle2D incompleteBar) {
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
        Stroke stroke = getItemOutlineStroke(row, column);
        Paint paint = getItemOutlinePaint(row, column);
        if (stroke != null && paint != null) {
            g2.setStroke(stroke);
            g2.setPaint(paint);
            g2.draw(bar);
        }
    }
}

private void updateCrosshairValues(CategoryItemRendererState state, GanttCategoryDataset dataset, int row, int column, double java2dValue1, CategoryAxis domainAxis, Rectangle2D dataArea, RectangleEdge domainAxisEdge) {
    int datasetIndex = plot.indexOf(dataset);
    Comparable columnKey = dataset.getColumnKey(column);
    Comparable rowKey = dataset.getRowKey(row);
    double xx = domainAxis.getCategorySeriesMiddle(columnKey, rowKey, dataset, getItemMargin(), dataArea, domainAxisEdge);
    updateCrosshairValues(state.getCrosshairState(), dataset.getRowKey(row), dataset.getColumnKey(column), value1.doubleValue(), datasetIndex, xx, java2dValue1, orientation);
}