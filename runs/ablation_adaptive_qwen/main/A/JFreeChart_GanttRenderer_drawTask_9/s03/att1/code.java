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

    ValuePair values = getValidatedValues(dataset, row, column);
    if (values == null) {
        return;
    }

    ValueCoordinates coordinates = calculateValueCoordinates(rangeAxis, dataArea, rangeAxisLocation, values);
    
    if (coordinates.java2dValue1 < coordinates.java2dValue0) {
        swapValues(coordinates, values);
    }

    BarDimensions barDims = calculateBarDimensions(plot, orientation, dataArea, domainAxis, state, row, column);
    
    BarRectangle barRect = createBarRectangle(orientation, coordinates, barDims);
    
    CompletionBars completionBars = createCompletionBars(dataset, row, column, orientation, 
                                                         coordinates, barDims, barRect.bar);

    renderBar(g2, state, row, column, barRect, completionBars);

    drawBarOutline(g2, state, row, column, barRect.bar);

    drawItemLabels(g2, dataset, row, column, plot, barRect.bar);

    updateCrosshairs(state, plot, dataset, domainAxis, dataArea, row, column, 
                     values.value1, coordinates.java2dValue1, orientation);

    collectEntities(state, dataset, row, column, barRect.bar);
}

private ValuePair getValidatedValues(GanttCategoryDataset dataset, int row, int column) {
    Number value0 = dataset.getEndValue(row, column);
    if (value0 == null) {
        return null;
    }
    Number value1 = dataset.getStartValue(row, column);
    if (value1 == null) {
        return null;
    }
    return new ValuePair(value0, value1);
}

private ValueCoordinates calculateValueCoordinates(ValueAxis rangeAxis, Rectangle2D dataArea, 
                                                   RectangleEdge rangeAxisLocation, ValuePair values) {
    double java2dValue0 = rangeAxis.valueToJava2D(values.value0.doubleValue(), dataArea, rangeAxisLocation);
    double java2dValue1 = rangeAxis.valueToJava2D(values.value1.doubleValue(), dataArea, rangeAxisLocation);
    return new ValueCoordinates(java2dValue0, java2dValue1);
}

private void swapValues(ValueCoordinates coordinates, ValuePair values) {
    double tempCoord = coordinates.java2dValue1;
    coordinates.java2dValue1 = coordinates.java2dValue0;
    coordinates.java2dValue0 = tempCoord;
    
    Number tempVal = values.value1;
    values.value1 = values.value0;
    values.value0 = tempVal;
}

private BarDimensions calculateBarDimensions(CategoryPlot plot, PlotOrientation orientation, 
                                            Rectangle2D dataArea, CategoryAxis domainAxis,
                                            CategoryItemRendererState state, int row, int column) {
    double rectStart = calculateBarW0(plot, orientation, dataArea, domainAxis, state, row, column);
    double rectBreadth = state.getBarWidth();
    return new BarDimensions(rectStart, rectBreadth);
}

private BarRectangle createBarRectangle(PlotOrientation orientation, ValueCoordinates coordinates, 
                                       BarDimensions dims) {
    Rectangle2D bar;
    RectangleEdge barBase;
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        double rectLength = Math.abs(coordinates.java2dValue1 - coordinates.java2dValue0);
        bar = new Rectangle2D.Double(coordinates.java2dValue0, dims.rectStart, rectLength, dims.rectBreadth);
        barBase = RectangleEdge.LEFT;
    } else {
        double rectLength = Math.abs(coordinates.java2dValue1 - coordinates.java2dValue0);
        bar = new Rectangle2D.Double(dims.rectStart, coordinates.java2dValue1, dims.rectBreadth, rectLength);
        barBase = RectangleEdge.BOTTOM;
    }
    
    return new BarRectangle(bar, barBase);
}

private CompletionBars createCompletionBars(GanttCategoryDataset dataset, int row, int column,
                                           PlotOrientation orientation, ValueCoordinates coordinates,
                                           BarDimensions dims, Rectangle2D bar) {
    Number percent = dataset.getPercentComplete(row, column);
    if (percent == null) {
        return new CompletionBars(null, null);
    }

    double p = percent.doubleValue();
    double start = getStartPercent();
    double end = getEndPercent();
    
    Rectangle2D completeBar = null;
    Rectangle2D incompleteBar = null;

    if (orientation == PlotOrientation.HORIZONTAL) {
        double rectLength = bar.getWidth();
        completeBar = new Rectangle2D.Double(coordinates.java2dValue0,
                dims.rectStart + start * dims.rectBreadth, rectLength * p,
                dims.rectBreadth * (end - start));
        incompleteBar = new Rectangle2D.Double(coordinates.java2dValue0 + rectLength * p,
                dims.rectStart + start * dims.rectBreadth, rectLength * (1 - p),
                dims.rectBreadth * (end - start));
    } else {
        double rectLength = bar.getHeight();
        completeBar = new Rectangle2D.Double(dims.rectStart + start * dims.rectBreadth,
                coordinates.java2dValue1 + rectLength * (1 - p),
                dims.rectBreadth * (end - start), rectLength * p);
        incompleteBar = new Rectangle2D.Double(dims.rectStart + start * dims.rectBreadth,
                coordinates.java2dValue1, dims.rectBreadth * (end - start),
                rectLength * (1 - p));
    }

    return new CompletionBars(completeBar, incompleteBar);
}

private void renderBar(Graphics2D g2, CategoryItemRendererState state, int row, int column,
                      BarRectangle barRect, CompletionBars completionBars) {
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, row, column, barRect.bar, barRect.barBase, true);
    }
    getBarPainter().paintBar(g2, this, row, column, barRect.bar, barRect.barBase);

    if (completionBars.completeBar != null) {
        g2.setPaint(getCompletePaint());
        g2.fill(completionBars.completeBar);
    }
    if (completionBars.incompleteBar != null) {
        g2.setPaint(getIncompletePaint());
        g2.fill(completionBars.incompleteBar);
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

private void drawItemLabels(Graphics2D g2, GanttCategoryDataset dataset, int row, int column,
                           CategoryPlot plot, Rectangle2D bar) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, false);
    }
}

private void updateCrosshairs(CategoryItemRendererState state, CategoryPlot plot, GanttCategoryDataset dataset,
                             CategoryAxis domainAxis, Rectangle2D dataArea, int row, int column,
                             Number value, double java2dValue, PlotOrientation orientation) {
    int datasetIndex = plot.indexOf(dataset);
    Comparable columnKey = dataset.getColumnKey(column);
    Comparable rowKey = dataset.getRowKey(row);
    double xx = domainAxis.getCategorySeriesMiddle(columnKey, rowKey, dataset, 
                                                   getItemMargin(), dataArea, plot.getDomainAxisEdge());
    updateCrosshairValues(state.getCrosshairState(), dataset.getRowKey(row), 
                         dataset.getColumnKey(column), value.doubleValue(), 
                         datasetIndex, xx, java2dValue, orientation);
}

private void collectEntities(CategoryItemRendererState state, GanttCategoryDataset dataset,
                            int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

// Helper classes
private static class ValuePair {
    final Number value0;
    final Number value1;
    
    ValuePair(Number value0, Number value1) {
        this.value0 = value0;
        this.value1 = value1;
    }
}

private static class ValueCoordinates {
    double java2dValue0;
    double java2dValue1;
    
    ValueCoordinates(double java2dValue0, double java2dValue1) {
        this.java2dValue0 = java2dValue0;
        this.java2dValue1 = java2dValue1;
    }
}

private static class BarDimensions {
    final double rectStart;
    final double rectBreadth;
    
    BarDimensions(double rectStart, double rectBreadth) {
        this.rectStart = rectStart;
        this.rectBreadth = rectBreadth;
    }
}

private static class BarRectangle {
    final Rectangle2D bar;
    final RectangleEdge barBase;
    
    BarRectangle(Rectangle2D bar, RectangleEdge barBase) {
        this.bar = bar;
        this.barBase = barBase;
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