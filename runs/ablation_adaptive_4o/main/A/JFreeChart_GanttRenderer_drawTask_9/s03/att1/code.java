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

    // Calculate start and end values
    Double[] java2dValues = calculateJava2DValues(dataset, rangeAxis, dataArea, rangeAxisLocation, row, column);
    if (java2dValues == null) {
        return;
    }
    double java2dValue0 = java2dValues[0];
    double java2dValue1 = java2dValues[1];

    // Calculate bar dimensions
    double rectStart = calculateBarW0(plot, orientation, dataArea, domainAxis, state, row, column);
    double rectBreadth = state.getBarWidth();
    double rectLength = Math.abs(java2dValue1 - java2dValue0);

    // Create bar rectangle
    Rectangle2D bar = createBarRectangle(orientation, java2dValue0, java2dValue1, rectStart, rectBreadth, rectLength);
    RectangleEdge barBase = (orientation == PlotOrientation.HORIZONTAL) ? RectangleEdge.LEFT : RectangleEdge.BOTTOM;

    // Create complete and incomplete bars
    Rectangle2D[] bars = createCompleteAndIncompleteBars(dataset, plot, orientation, java2dValue0, java2dValue1, rectStart, rectBreadth, rectLength, row, column);
    Rectangle2D completeBar = bars[0];
    Rectangle2D incompleteBar = bars[1];

    // Draw bar and shadows
    drawBarAndShadows(g2, bar, barBase, row, column);

    // Fill complete and incomplete bars
    fillBars(g2, completeBar, incompleteBar);

    // Draw bar outline
    drawBarOutline(g2, state, bar, row, column);

    // Draw item label
    drawItemLabelIfVisible(g2, dataset, row, column, plot, bar);

    // Update crosshair values
    updateCrosshair(state, dataset, domainAxis, plot, row, column, java2dValue1);

    // Collect entity and tooltip information
    collectEntityInfo(state, dataset, row, column, bar);
}

private Double[] calculateJava2DValues(GanttCategoryDataset dataset, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge rangeAxisLocation, int row, int column) {
    Number value0 = dataset.getEndValue(row, column);
    Number value1 = dataset.getStartValue(row, column);
    if (value0 == null || value1 == null) {
        return null;
    }
    double java2dValue0 = rangeAxis.valueToJava2D(value0.doubleValue(), dataArea, rangeAxisLocation);
    double java2dValue1 = rangeAxis.valueToJava2D(value1.doubleValue(), dataArea, rangeAxisLocation);

    if (java2dValue1 < java2dValue0) {
        return new Double[]{java2dValue1, java2dValue0};
    }
    return new Double[]{java2dValue0, java2dValue1};
}

private Rectangle2D createBarRectangle(PlotOrientation orientation, double java2dValue0, double java2dValue1, double rectStart, double rectBreadth, double rectLength) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(java2dValue0, rectStart, rectLength, rectBreadth);
    } else {
        return new Rectangle2D.Double(rectStart, java2dValue1, rectBreadth, rectLength);
    }
}

private Rectangle2D[] createCompleteAndIncompleteBars(GanttCategoryDataset dataset, CategoryPlot plot, PlotOrientation orientation, double java2dValue0, double java2dValue1, double rectStart, double rectBreadth, double rectLength, int row, int column) {
    Number percent = dataset.getPercentComplete(row, column);
    if (percent == null) {
        return new Rectangle2D[]{null, null};
    }
    double p = percent.doubleValue();
    double start = getStartPercent();
    double end = getEndPercent();

    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D[]{
                new Rectangle2D.Double(java2dValue0, rectStart + start * rectBreadth, rectLength * p, rectBreadth * (end - start)),
                new Rectangle2D.Double(java2dValue0 + rectLength * p, rectStart + start * rectBreadth, rectLength * (1 - p), rectBreadth * (end - start))
        };
    } else {
        return new Rectangle2D[]{
                new Rectangle2D.Double(rectStart + start * rectBreadth, java2dValue1 + rectLength * (1 - p), rectBreadth * (end - start), rectLength * p),
                new Rectangle2D.Double(rectStart + start * rectBreadth, java2dValue1, rectBreadth * (end - start), rectLength * (1 - p))
        };
    }
}

private void drawBarAndShadows(Graphics2D g2, Rectangle2D bar, RectangleEdge barBase, int row, int column) {
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, row, column, bar, barBase, true);
    }
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);
}

private void fillBars(Graphics2D g2, Rectangle2D completeBar, Rectangle2D incompleteBar) {
    if (completeBar != null) {
        g2.setPaint(getCompletePaint());
        g2.fill(completeBar);
    }
    if (incompleteBar != null) {
        g2.setPaint(getIncompletePaint());
        g2.fill(incompleteBar);
    }
}

private void drawBarOutline(Graphics2D g2, CategoryItemRendererState state, Rectangle2D bar, int row, int column) {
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

private void drawItemLabelIfVisible(Graphics2D g2, GanttCategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, false);
    }
}

private void updateCrosshair(CategoryItemRendererState state, GanttCategoryDataset dataset, CategoryAxis domainAxis, CategoryPlot plot, int row, int column, double java2dValue1) {
    int datasetIndex = plot.indexOf(dataset);
    Comparable columnKey = dataset.getColumnKey(column);
    Comparable rowKey = dataset.getRowKey(row);
    double xx = domainAxis.getCategorySeriesMiddle(columnKey, rowKey, dataset, getItemMargin(), dataArea, plot.getDomainAxisEdge());
    updateCrosshairValues(state.getCrosshairState(), rowKey, columnKey, java2dValue1, datasetIndex, xx, java2dValue1, plot.getOrientation());
}

private void collectEntityInfo(CategoryItemRendererState state, GanttCategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}