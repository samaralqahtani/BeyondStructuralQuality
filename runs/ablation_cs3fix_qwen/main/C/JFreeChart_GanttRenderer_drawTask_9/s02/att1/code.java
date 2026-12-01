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

    double java2dValue0 = rangeAxis.valueToJava2D(value0.doubleValue(),
            dataArea, rangeAxisLocation);
    double java2dValue1 = rangeAxis.valueToJava2D(value1.doubleValue(),
            dataArea, rangeAxisLocation);

    // Ensure correct order
    if (java2dValue1 < java2dValue0) {
        double temp = java2dValue1;
        java2dValue1 = java2dValue0;
        java2dValue0 = temp;
        Number tempNum = value1;
        value1 = value0;
        value0 = tempNum;
    }

    double rectStart = calculateBarW0(plot, orientation, dataArea,
            domainAxis, state, row, column);
    double rectBreadth = state.getBarWidth();
    double rectLength = Math.abs(java2dValue1 - java2dValue0);

    Rectangle2D bar = createBarRectangle(orientation, java2dValue0, 
            java2dValue1, rectStart, rectBreadth, rectLength);
    RectangleEdge barBase = getBarBase(orientation);

    // Create complete and incomplete bars
    Rectangle2D[] completionBars = createCompletionBars(dataset, row, column,
            orientation, java2dValue0, java2dValue1, rectStart, 
            rectBreadth, rectLength);
    Rectangle2D completeBar = completionBars[0];
    Rectangle2D incompleteBar = completionBars[1];

    // Draw the bars
    drawBars(g2, state, row, column, bar, barBase, completeBar, incompleteBar);

    // Draw outline
    drawBarOutline(g2, state, row, column, bar);

    // Draw label
    drawBarLabel(g2, dataset, row, column, plot, bar);

    // Update crosshair values
    updateCrosshair(dataset, state, domainAxis, dataArea, plot, row, column, 
            value1, java2dValue1, orientation);

    // Add entity
    addBarEntity(state, dataset, row, column, bar);
}

private Rectangle2D createBarRectangle(PlotOrientation orientation,
        double java2dValue0, double java2dValue1, double rectStart,
        double rectBreadth, double rectLength) {
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(java2dValue0, rectStart, rectLength,
                rectBreadth);
    } else {
        return new Rectangle2D.Double(rectStart, java2dValue1, rectBreadth,
                rectLength);
    }
}

private RectangleEdge getBarBase(PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return RectangleEdge.LEFT;
    } else {
        return RectangleEdge.BOTTOM;
    }
}

private Rectangle2D[] createCompletionBars(GanttCategoryDataset dataset,
        int row, int column, PlotOrientation orientation,
        double java2dValue0, double java2dValue1, double rectStart,
        double rectBreadth, double rectLength) {
    
    Rectangle2D[] result = new Rectangle2D[2]; // completeBar, incompleteBar
    Number percent = dataset.getPercentComplete(row, column);
    
    if (percent != null) {
        double p = percent.doubleValue();
        double start = getStartPercent();
        double end = getEndPercent();
        
        if (orientation == PlotOrientation.HORIZONTAL) {
            result[0] = new Rectangle2D.Double(java2dValue0,
                    rectStart + start * rectBreadth, rectLength * p,
                    rectBreadth * (end - start));
            result[1] = new Rectangle2D.Double(java2dValue0
                    + rectLength * p, rectStart + start * rectBreadth,
                    rectLength * (1 - p), rectBreadth * (end - start));
        } else {
            result[0] = new Rectangle2D.Double(rectStart + start
                    * rectBreadth, java2dValue1 + rectLength * (1 - p),
                    rectBreadth * (end - start), rectLength * p);
            result[1] = new Rectangle2D.Double(rectStart + start
                    * rectBreadth, java2dValue1, rectBreadth * (end
                    - start), rectLength * (1 - p));
        }
    }
    
    return result;
}

private void drawBars(Graphics2D g2, CategoryItemRendererState state,
        int row, int column, Rectangle2D bar, RectangleEdge barBase,
        Rectangle2D completeBar, Rectangle2D incompleteBar) {
    
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, row, column, bar,
                barBase, true);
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

private void drawBarLabel(Graphics2D g2, CategoryDataset dataset,
        int row, int column, CategoryPlot plot, Rectangle2D bar) {
    
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row,
            column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                false);
    }
}

private void updateCrosshair(GanttCategoryDataset dataset,
        CategoryItemRendererState state, CategoryAxis domainAxis,
        Rectangle2D dataArea, CategoryPlot plot, int row, int column,
        Number value1, double java2dValue1, PlotOrientation orientation) {
    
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

private void addBarEntity(CategoryItemRendererState state,
        CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}