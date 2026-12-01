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

    // Get values and validate
    NumberValuePair values = getValidatedValues(dataset, row, column, rangeAxis, dataArea, rangeAxisLocation);
    if (values == null) {
        return;
    }

    double rectStart = calculateBarW0(plot, orientation, dataArea,
            domainAxis, state, row, column);
    double rectBreadth = state.getBarWidth();
    double rectLength = Math.abs(values.java2dValue1 - values.java2dValue0);

    Rectangle2D bar = createBarRectangle(orientation, values.java2dValue0, 
            values.java2dValue1, rectStart, rectBreadth, rectLength);
    RectangleEdge barBase = getBarBase(orientation);

    // Handle completion bars
    CompletionBars completionBars = createCompletionBars(dataset, row, column,
            orientation, values.java2dValue0, values.java2dValue1, 
            rectStart, rectBreadth, rectLength);

    // Draw the bars
    drawBars(g2, state, bar, barBase, row, column);
    
    if (completionBars.completeBar != null) {
        g2.setPaint(getCompletePaint());
        g2.fill(completionBars.completeBar);
    }
    if (completionBars.incompleteBar != null) {
        g2.setPaint(getIncompletePaint());
        g2.fill(completionBars.incompleteBar);
    }

    // Draw outline
    drawBarOutline(g2, state, bar, row, column);

    // Handle labels
    drawTaskLabel(g2, dataset, plot, row, column, bar);

    // Update crosshairs
    updateCrosshairForTask(plot, dataset, state, domainAxis, dataArea, 
            row, column, values.value1, values.java2dValue1, orientation);

    // Collect entities
    collectTaskEntity(state, dataset, row, column, bar);
}

private NumberValuePair getValidatedValues(GanttCategoryDataset dataset,
                                          int row, int column,
                                          ValueAxis rangeAxis,
                                          Rectangle2D dataArea,
                                          RectangleEdge rangeAxisLocation) {
    Number value0 = dataset.getEndValue(row, column);
    if (value0 == null) {
        return null;
    }
    double java2dValue0 = rangeAxis.valueToJava2D(value0.doubleValue(),
            dataArea, rangeAxisLocation);

    Number value1 = dataset.getStartValue(row, column);
    if (value1 == null) {
        return null;
    }
    double java2dValue1 = rangeAxis.valueToJava2D(value1.doubleValue(),
            dataArea, rangeAxisLocation);

    // Ensure proper ordering
    if (java2dValue1 < java2dValue0) {
        double temp = java2dValue1;
        java2dValue1 = java2dValue0;
        java2dValue0 = temp;
        Number tempNum = value1;
        value1 = value0;
        value0 = tempNum;
    }

    return new NumberValuePair(value0, value1, java2dValue0, java2dValue1);
}

private Rectangle2D createBarRectangle(PlotOrientation orientation,
                                       double java2dValue0,
                                       double java2dValue1,
                                       double rectStart,
                                       double rectBreadth,
                                       double rectLength) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(java2dValue0, rectStart, rectLength, rectBreadth);
    } else {
        return new Rectangle2D.Double(rectStart, java2dValue1, rectBreadth, rectLength);
    }
}

private RectangleEdge getBarBase(PlotOrientation orientation) {
    return (orientation == PlotOrientation.HORIZONTAL) ? 
           RectangleEdge.LEFT : RectangleEdge.BOTTOM;
}

private CompletionBars createCompletionBars(GanttCategoryDataset dataset,
                                           int row, int column,
                                           PlotOrientation orientation,
                                           double java2dValue0,
                                           double java2dValue1,
                                           double rectStart,
                                           double rectBreadth,
                                           double rectLength) {
    Rectangle2D completeBar = null;
    Rectangle2D incompleteBar = null;
    
    Number percent = dataset.getPercentComplete(row, column);
    if (percent != null) {
        double p = percent.doubleValue();
        double start = getStartPercent();
        double end = getEndPercent();
        
        if (orientation == PlotOrientation.HORIZONTAL) {
            completeBar = new Rectangle2D.Double(java2dValue0,
                    rectStart + start * rectBreadth, rectLength * p,
                    rectBreadth * (end - start));
            incompleteBar = new Rectangle2D.Double(java2dValue0
                    + rectLength * p, rectStart + start * rectBreadth,
                    rectLength * (1 - p), rectBreadth * (end - start));
        } else {
            completeBar = new Rectangle2D.Double(rectStart + start
                    * rectBreadth, java2dValue1 + rectLength * (1 - p),
                    rectBreadth * (end - start), rectLength * p);
            incompleteBar = new Rectangle2D.Double(rectStart + start
                    * rectBreadth, java2dValue1, rectBreadth * (end
                    - start), rectLength * (1 - p));
        }
    }
    
    return new CompletionBars(completeBar, incompleteBar);
}

private void drawBars(Graphics2D g2, CategoryItemRendererState state,
                     Rectangle2D bar, RectangleEdge barBase,
                     int row, int column) {
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, row, column, bar,
                barBase, true);
    }
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);
}

private void drawBarOutline(Graphics2D g2, CategoryItemRendererState state,
                           Rectangle2D bar, int row, int column) {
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
}

private void drawTaskLabel(Graphics2D g2, CategoryDataset dataset,
                          CategoryPlot plot, int row, int column,
                          Rectangle2D bar) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, false);
    }
}

private void updateCrosshairForTask(CategoryPlot plot,
                                   GanttCategoryDataset dataset,
                                   CategoryItemRendererState state,
                                   CategoryAxis domainAxis,
                                   Rectangle2D dataArea,
                                   int row, int column,
                                   Number value1,
                                   double java2dValue1,
                                   PlotOrientation orientation) {
    int datasetIndex = plot.indexOf(dataset);
    Comparable columnKey = dataset.getColumnKey(column);
    Comparable rowKey = dataset.getRowKey(row);
    double xx = domainAxis.getCategorySeriesMiddle(columnKey, rowKey,
            dataset, getItemMargin(), dataArea, plot.getDomainAxisEdge());
    updateCrosshairValues(state.getCrosshairState(),
            dataset.getRowKey(row), dataset.getColumnKey(column),
            value1.doubleValue(), datasetIndex, xx, java2dValue1,
            orientation);
}

private void collectTaskEntity(CategoryItemRendererState state,
                              CategoryDataset dataset,
                              int row, int column,
                              Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

// Helper classes
private static class NumberValuePair {
    final Number value0;
    final Number value1;
    final double java2dValue0;
    final double java2dValue1;
    
    NumberValuePair(Number value0, Number value1, 
                   double java2dValue0, double java2dValue1) {
        this.value0 = value0;
        this.value1 = value1;
        this.java2dValue0 = java2dValue0;
        this.java2dValue1 = java2dValue1;
    }
}

private static class CompletionBars {
    final Rectangle2D completeBar;
    final Rectangle2D incompleteBar;
    
    CompletionBars(Rectangle2D completeBar, Rectangle2D incompleteBar) {
        this.completeBar = completeBar;
        this.incompleteBar = incompleteBar;
    }
}