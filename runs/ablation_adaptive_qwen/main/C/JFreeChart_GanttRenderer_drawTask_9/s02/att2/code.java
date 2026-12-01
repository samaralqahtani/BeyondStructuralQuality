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
    if (value0 == null) {
        return;
    }
    double java2dValue0 = rangeAxis.valueToJava2D(value0.doubleValue(),
            dataArea, rangeAxisLocation);

    Number value1 = dataset.getStartValue(row, column);
    if (value1 == null) {
        return;
    }
    double java2dValue1 = rangeAxis.valueToJava2D(value1.doubleValue(),
            dataArea, rangeAxisLocation);

    // Ensure correct ordering
    if (java2dValue1 < java2dValue0) {
        double temp = java2dValue1;
        java2dValue1 = java2dValue0;
        java2dValue0 = temp;
    }

    // Calculate bar dimensions
    double rectStart = calculateBarW0(plot, orientation, dataArea,
            domainAxis, state, row, column);
    double rectBreadth = state.getBarWidth();
    double rectLength = Math.abs(java2dValue1 - java2dValue0);

    // Create main bar rectangle
    Rectangle2D bar = null;
    RectangleEdge barBase = null;
    if (orientation == PlotOrientation.HORIZONTAL) {
        bar = new Rectangle2D.Double(java2dValue0, rectStart, rectLength,
                rectBreadth);
        barBase = RectangleEdge.LEFT;
    }
    else if (orientation == PlotOrientation.VERTICAL) {
        bar = new Rectangle2D.Double(rectStart, java2dValue1, rectBreadth,
                rectLength);
        barBase = RectangleEdge.BOTTOM;
    }

    // Draw main bar
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, row, column, bar,
                barBase, true);
    }
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);

    // Draw completion bars
    Number percent = dataset.getPercentComplete(row, column);
    if (percent != null) {
        drawCompletionBars(g2, dataset, orientation, row, column, 
                          java2dValue0, java2dValue1, rectStart, 
                          rectBreadth, rectLength, percent.doubleValue());
    }

    // Draw outline
    if (isDrawBarOutline()
            && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        Stroke stroke = getItemOutlineStroke(row, column);
        Paint paint = getItemOutlinePaint(row, column);
        if (stroke != null && paint != null) {
            g2.setStroke(stroke);
            g2.setPaint(paint);
            g2.draw(bar);
        }
    }

    // Draw item labels
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row,
            column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                false);
    }

    // Update crosshair values
    int datasetIndex = plot.indexOf(dataset);
    double xx = domainAxis.getCategorySeriesMiddle(dataset.getColumnKey(column), 
            dataset.getRowKey(row), dataset, getItemMargin(), dataArea, 
            plot.getDomainAxisEdge());
    updateCrosshairValues(state.getCrosshairState(),
            dataset.getRowKey(row), dataset.getColumnKey(column),
            value1.doubleValue(), datasetIndex, xx, java2dValue1,
            orientation);

    // Collect entities
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private void drawCompletionBars(Graphics2D g2,
                               GanttCategoryDataset dataset,
                               PlotOrientation orientation,
                               int row,
                               int column,
                               double java2dValue0,
                               double java2dValue1,
                               double rectStart,
                               double rectBreadth,
                               double rectLength,
                               double percent) {
                                   
    double start = getStartPercent();
    double end = getEndPercent();
    
    Rectangle2D completeBar = null;
    Rectangle2D incompleteBar = null;
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        completeBar = new Rectangle2D.Double(java2dValue0,
                rectStart + start * rectBreadth, rectLength * percent,
                rectBreadth * (end - start));
        incompleteBar = new Rectangle2D.Double(java2dValue0
                + rectLength * percent, rectStart + start * rectBreadth,
                rectLength * (1 - percent), rectBreadth * (end - start));
    }
    else if (orientation == PlotOrientation.VERTICAL) {
        completeBar = new Rectangle2D.Double(rectStart + start
                * rectBreadth, java2dValue1 + rectLength * (1 - percent),
                rectBreadth * (end - start), rectLength * percent);
        incompleteBar = new Rectangle2D.Double(rectStart + start
                * rectBreadth, java2dValue1, rectBreadth * (end
                - start), rectLength * (1 - percent));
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