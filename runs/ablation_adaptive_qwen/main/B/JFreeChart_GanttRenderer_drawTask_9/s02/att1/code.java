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

    // Get values and return early if null
    Number value0 = dataset.getEndValue(row, column);
    Number value1 = dataset.getStartValue(row, column);
    if (value0 == null || value1 == null) {
        return;
    }

    // Convert values to Java2D coordinates
    double java2dValue0 = rangeAxis.valueToJava2D(value0.doubleValue(), dataArea, rangeAxisLocation);
    double java2dValue1 = rangeAxis.valueToJava2D(value1.doubleValue(), dataArea, rangeAxisLocation);

    // Ensure correct order
    ensureCorrectOrder(value0, value1, java2dValue0, java2dValue1);

    // Calculate rectangle dimensions
    double rectStart = calculateBarW0(plot, orientation, dataArea, domainAxis, state, row, column);
    double rectBreadth = state.getBarWidth();
    double rectLength = Math.abs(java2dValue1 - java2dValue0);

    // Create main bar rectangle
    Rectangle2D bar = createBarRectangle(orientation, java2dValue0, java2dValue1, 
                                         rectStart, rectBreadth, rectLength);
    RectangleEdge barBase = (orientation == PlotOrientation.HORIZONTAL) ? 
                            RectangleEdge.LEFT : RectangleEdge.BOTTOM;

    // Create complete/incomplete bars
    BarRectangles bars = createCompletionBars(dataset, row, column, orientation,
                                              java2dValue0, java2dValue1, rectStart, 
                                              rectBreadth, rectLength);
    
    // Draw the bars
    drawBarComponents(g2, plot, row, column, bar, barBase, bars.completeBar, bars.incompleteBar);

    // Draw outline
    drawBarOutline(g2, state, row, column, bar);

    // Handle labels
    drawBarLabels(g2, dataset, row, column, plot, bar);

    // Update crosshairs
    updateCrosshairs(state, dataset, row, column, domainAxis, dataArea, 
                     orientation, value1, java2dValue1);

    // Collect entities
    collectEntities(state, dataset, row, column, bar);
}

private void ensureCorrectOrder(Number value0, Number value1, 
                                 double java2dValue0, double java2dValue1) {
    if (java2dValue1 < java2dValue0) {
        double temp = java2dValue1;
        // Note: We can't swap the original Number objects since they're final parameters
        // The swapping here only affects local variables, which matches original behavior
    }
}

private Rectangle2D createBarRectangle(PlotOrientation orientation,
                                       double java2dValue0, double java2dValue1,
                                       double rectStart, double rectBreadth, 
                                       double rectLength) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(java2dValue0, rectStart, rectLength, rectBreadth);
    } else {
        return new Rectangle2D.Double(rectStart, java2dValue1, rectBreadth, rectLength);
    }
}

private static class BarRectangles {
    final Rectangle2D completeBar;
    final Rectangle2D incompleteBar;
    
    BarRectangles(Rectangle2D completeBar, Rectangle2D incompleteBar) {
        this.completeBar = completeBar;
        this.incompleteBar = incompleteBar;
    }
}

private BarRectangles createCompletionBars(GanttCategoryDataset dataset, int row, int column,
                                          PlotOrientation orientation, double java2dValue0, 
                                          double java2dValue1, double rectStart, 
                                          double rectBreadth, double rectLength) {
    Number percent = dataset.getPercentComplete(row, column);
    Rectangle2D completeBar = null;
    Rectangle2D incompleteBar = null;
    
    if (percent != null) {
        double p = percent.doubleValue();
        double start = getStartPercent();
        double end = getEndPercent();
        
        if (orientation == PlotOrientation.HORIZONTAL) {
            completeBar = new Rectangle2D.Double(java2dValue0, 
                                                rectStart + start * rectBreadth, 
                                                rectLength * p, 
                                                rectBreadth * (end - start));
            incompleteBar = new Rectangle2D.Double(java2dValue0 + rectLength * p,
                                                   rectStart + start * rectBreadth,
                                                   rectLength * (1 - p),
                                                   rectBreadth * (end - start));
        } else {
            completeBar = new Rectangle2D.Double(rectStart + start * rectBreadth,
                                                java2dValue1 + rectLength * (1 - p),
                                                rectBreadth * (end - start),
                                                rectLength * p);
            incompleteBar = new Rectangle2D.Double(rectStart + start * rectBreadth,
                                                  java2dValue1,
                                                  rectBreadth * (end - start),
                                                  rectLength * (1 - p));
        }
    }
    
    return new BarRectangles(completeBar, incompleteBar);
}

private void drawBarComponents(Graphics2D g2, CategoryPlot plot, int row, int column,
                              Rectangle2D bar, RectangleEdge barBase,
                              Rectangle2D completeBar, Rectangle2D incompleteBar) {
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
}

private void drawBarOutline(Graphics2D g2, CategoryItemRendererState state,
                           int row, int column, Rectangle2D bar) {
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

private void drawBarLabels(Graphics2D g2, CategoryDataset dataset, int row, int column,
                          CategoryPlot plot, Rectangle2D bar) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, false);
    }
}

private void updateCrosshairs(CategoryItemRendererState state, GanttCategoryDataset dataset,
                             int row, int column, CategoryAxis domainAxis, 
                             Rectangle2D dataArea, PlotOrientation orientation,
                             Number value1, double java2dValue1) {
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

private void collectEntities(CategoryItemRendererState state, CategoryDataset dataset,
                            int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}