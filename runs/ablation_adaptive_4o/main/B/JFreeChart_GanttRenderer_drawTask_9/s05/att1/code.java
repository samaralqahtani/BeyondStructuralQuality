protected void drawTask(Graphics2D g2,
                        CategoryItemRendererState state,
                        Rectangle2D dataArea,
                        CategoryPlot plot,
                        CategoryAxis domainAxis,
                        ValueAxis rangeAxis,
                        GanttCategoryDataset dataset,
                        int row,
                        int column) {

    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();

    // Get start and end values
    Number value0 = dataset.getEndValue(row, column);
    Number value1 = dataset.getStartValue(row, column);
    if (value0 == null || value1 == null) {
        return;
    }

    double java2dValue0 = rangeAxis.valueToJava2D(value0.doubleValue(), dataArea, rangeAxisLocation);
    double java2dValue1 = rangeAxis.valueToJava2D(value1.doubleValue(), dataArea, rangeAxisLocation);

    // Ensure java2dValue0 is less than java2dValue1
    if (java2dValue1 < java2dValue0) {
        double temp = java2dValue1;
        java2dValue1 = java2dValue0;
        java2dValue0 = temp;
    }

    // Calculate bar dimensions
    double rectStart = calculateBarW0(plot, orientation, dataArea, domainAxis, state, row, column);
    double rectBreadth = state.getBarWidth();
    double rectLength = Math.abs(java2dValue1 - java2dValue0);

    Rectangle2D bar = createBar(orientation, java2dValue0, java2dValue1, rectStart, rectBreadth, rectLength);
    RectangleEdge barBase = (orientation == PlotOrientation.HORIZONTAL) ? RectangleEdge.LEFT : RectangleEdge.BOTTOM;

    // Draw task completion bars
    drawCompletionBars(g2, plot, dataset, row, column, orientation, java2dValue0, java2dValue1, rectStart, rectBreadth, rectLength);

    // Draw bar shadow and main bar
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, row, column, bar, barBase, true);
    }
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);

    // Draw bar outline
    drawBarOutline(g2, state, row, column, bar);

    // Draw item label
    drawItemLabelIfVisible(g2, dataset, row, column, plot, bar);

    // Update crosshair values
    updateCrosshair(state, dataset, row, column, value1, domainAxis, dataArea, plot, java2dValue1, orientation);

    // Collect entity and tooltip information
    collectEntityInfo(state, dataset, row, column, bar);
}

private Rectangle2D createBar(PlotOrientation orientation, double java2dValue0, double java2dValue1,
                              double rectStart, double rectBreadth, double rectLength) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(java2dValue0, rectStart, rectLength, rectBreadth);
    } else {
        return new Rectangle2D.Double(rectStart, java2dValue1, rectBreadth, rectLength);
    }
}

private void drawCompletionBars(Graphics2D g2, CategoryPlot plot, GanttCategoryDataset dataset, int row, int column,
                                PlotOrientation orientation, double java2dValue0, double java2dValue1,
                                double rectStart, double rectBreadth, double rectLength) {
    Number percent = dataset.getPercentComplete(row, column);
    if (percent == null) {
        return;
    }

    double p = percent.doubleValue();
    double start = getStartPercent();
    double end = getEndPercent();

    Rectangle2D completeBar = null;
    Rectangle2D incompleteBar = null;

    if (orientation == PlotOrientation.HORIZONTAL) {
        completeBar = new Rectangle2D.Double(java2dValue0, rectStart + start * rectBreadth, rectLength * p, rectBreadth * (end - start));
        incompleteBar = new Rectangle2D.Double(java2dValue0 + rectLength * p, rectStart + start * rectBreadth, rectLength * (1 - p), rectBreadth * (end - start));
    } else {
        completeBar = new Rectangle2D.Double(rectStart + start * rectBreadth, java2dValue1 + rectLength * (1 - p), rectBreadth * (end - start), rectLength * p);
        incompleteBar = new Rectangle2D.Double(rectStart + start * rectBreadth, java2dValue1, rectBreadth * (end - start), rectLength * (1 - p));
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

private void drawBarOutline(Graphics2D g2, CategoryItemRendererState state, int row, int column, Rectangle2D bar) {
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

private void drawItemLabelIfVisible(Graphics2D g2, GanttCategoryDataset dataset, int row, int column,
                                    CategoryPlot plot, Rectangle2D bar) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, false);
    }
}

private void updateCrosshair(CategoryItemRendererState state, GanttCategoryDataset dataset, int row, int column,
                             Number value1, CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot,
                             double java2dValue1, PlotOrientation orientation) {
    int datasetIndex = plot.indexOf(dataset);
    Comparable columnKey = dataset.getColumnKey(column);
    Comparable rowKey = dataset.getRowKey(row);
    double xx = domainAxis.getCategorySeriesMiddle(columnKey, rowKey, dataset, getItemMargin(), dataArea, plot.getDomainAxisEdge());
    updateCrosshairValues(state.getCrosshairState(), rowKey, columnKey, value1.doubleValue(), datasetIndex, xx, java2dValue1, orientation);
}

private void collectEntityInfo(CategoryItemRendererState state, GanttCategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}