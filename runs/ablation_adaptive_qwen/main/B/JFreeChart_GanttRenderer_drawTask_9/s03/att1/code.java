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

    // Get values and convert to Java2D coordinates
    ValueCoordinate coordinates = getValueCoordinates(dataset, rangeAxis, dataArea, rangeAxisLocation, row, column);
    if (coordinates == null) {
        return;
    }

    // Calculate rectangle dimensions
    RectangleDimensions rectDims = calculateRectangleDimensions(plot, orientation, dataArea, domainAxis, state, row, column, coordinates);

    // Create main bar rectangle
    Rectangle2D bar = createBarRectangle(orientation, coordinates, rectDims);
    RectangleEdge barBase = getBarBaseEdge(orientation);

    // Create completion bars
    CompletionBars completionBars = createCompletionBars(dataset, orientation, row, column, coordinates, rectDims);

    // Draw the bars
    drawBars(g2, plot, state, bar, barBase, completionBars);

    // Draw outline if needed
    drawBarOutline(g2, state, row, column, bar);

    // Handle labels
    handleLabels(g2, plot, dataset, row, column, bar);

    // Update crosshair values
    updateCrosshair(dataset, plot, domainAxis, state, dataArea, row, column, coordinates, rectDims.seriesMiddle);

    // Collect entities
    collectEntities(state, dataset, row, column, bar);
}

private ValueCoordinate getValueCoordinates(GanttCategoryDataset dataset,
                                           ValueAxis rangeAxis,
                                           Rectangle2D dataArea,
                                           RectangleEdge rangeAxisLocation,
                                           int row,
                                           int column) {
    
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

    return new ValueCoordinate(value0, value1, java2dValue0, java2dValue1);
}

private RectangleDimensions calculateRectangleDimensions(CategoryPlot plot,
                                                        PlotOrientation orientation,
                                                        Rectangle2D dataArea,
                                                        CategoryAxis domainAxis,
                                                        CategoryItemRendererState state,
                                                        int row,
                                                        int column,
                                                        ValueCoordinate coordinates) {
    
    double rectStart = calculateBarW0(plot, orientation, dataArea,
            domainAxis, state, row, column);
    double rectBreadth = state.getBarWidth();
    double rectLength = Math.abs(coordinates.java2dValue1 - coordinates.java2dValue0);
    
    Comparable columnKey = dataset.getColumnKey(column);
    Comparable rowKey = dataset.getRowKey(row);
    double seriesMiddle = domainAxis.getCategorySeriesMiddle(columnKey, rowKey,
            dataset, getItemMargin(), dataArea, plot.getDomainAxisEdge());

    return new RectangleDimensions(rectStart, rectBreadth, rectLength, seriesMiddle);
}

private Rectangle2D createBarRectangle(PlotOrientation orientation,
                                     ValueCoordinate coordinates,
                                     RectangleDimensions rectDims) {
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(coordinates.java2dValue0, rectDims.rectStart, 
                rectDims.rectLength, rectDims.rectBreadth);
    } else {
        return new Rectangle2D.Double(rectDims.rectStart, coordinates.java2dValue1, 
                rectDims.rectBreadth, rectDims.rectLength);
    }
}

private RectangleEdge getBarBaseEdge(PlotOrientation orientation) {
    return (orientation == PlotOrientation.HORIZONTAL) ? 
            RectangleEdge.LEFT : RectangleEdge.BOTTOM;
}

private CompletionBars createCompletionBars(GanttCategoryDataset dataset,
                                           PlotOrientation orientation,
                                           int row,
                                           int column,
                                           ValueCoordinate coordinates,
                                           RectangleDimensions rectDims) {
    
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
        completeBar = new Rectangle2D.Double(coordinates.java2dValue0,
                rectDims.rectStart + start * rectDims.rectBreadth, 
                rectDims.rectLength * p, rectDims.rectBreadth * (end - start));
        incompleteBar = new Rectangle2D.Double(coordinates.java2dValue0 + rectDims.rectLength * p,
                rectDims.rectStart + start * rectDims.rectBreadth,
                rectDims.rectLength * (1 - p), rectDims.rectBreadth * (end - start));
    } else {
        completeBar = new Rectangle2D.Double(rectDims.rectStart + start * rectDims.rectBreadth,
                coordinates.java2dValue1 + rectDims.rectLength * (1 - p),
                rectDims.rectBreadth * (end - start), rectDims.rectLength * p);
        incompleteBar = new Rectangle2D.Double(rectDims.rectStart + start * rectDims.rectBreadth,
                coordinates.java2dValue1, rectDims.rectBreadth * (end - start), 
                rectDims.rectLength * (1 - p));
    }

    return new CompletionBars(completeBar, incompleteBar);
}

private void drawBars(Graphics2D g2,
                     CategoryPlot plot,
                     CategoryItemRendererState state,
                     Rectangle2D bar,
                     RectangleEdge barBase,
                     CompletionBars completionBars) {
    
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, row, column, bar, barBase, true);
    }
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);

    if (completionBars.completeBar != null) {
        g2.setPaint(getCompletePaint());
        g2.fill(completionBars.completeBar);
    }
    if (completionBars.incompleteBar != null) {
        g2.setPaint(getIncompletePaint());
        g2.fill(completionBars.incompleteBar);
    }
}

private void drawBarOutline(Graphics2D g2,
                           CategoryItemRendererState state,
                           int row,
                           int column,
                           Rectangle2D bar) {
    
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

private void handleLabels(Graphics2D g2,
                         CategoryPlot plot,
                         GanttCategoryDataset dataset,
                         int row,
                         int column,
                         Rectangle2D bar) {
    
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, false);
    }
}

private void updateCrosshair(GanttCategoryDataset dataset,
                            CategoryPlot plot,
                            CategoryAxis domainAxis,
                            CategoryItemRendererState state,
                            Rectangle2D dataArea,
                            int row,
                            int column,
                            ValueCoordinate coordinates,
                            double seriesMiddle) {
    
    int datasetIndex = plot.indexOf(dataset);
    updateCrosshairValues(state.getCrosshairState(),
            dataset.getRowKey(row), dataset.getColumnKey(column),
            coordinates.value1.doubleValue(), datasetIndex, seriesMiddle, 
            coordinates.java2dValue1, plot.getOrientation());
}

private void collectEntities(CategoryItemRendererState state,
                            GanttCategoryDataset dataset,
                            int row,
                            int column,
                            Rectangle2D bar) {
    
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

// Helper classes for cleaner code structure
private static class ValueCoordinate {
    final Number value0;
    final Number value1;
    final double java2dValue0;
    final double java2dValue1;

    ValueCoordinate(Number value0, Number value1, double java2dValue0, double java2dValue1) {
        this.value0 = value0;
        this.value1 = value1;
        this.java2dValue0 = java2dValue0;
        this.java2dValue1 = java2dValue1;
    }
}

private static class RectangleDimensions {
    final double rectStart;
    final double rectBreadth;
    final double rectLength;
    final double seriesMiddle;

    RectangleDimensions(double rectStart, double rectBreadth, double rectLength, double seriesMiddle) {
        this.rectStart = rectStart;
        this.rectBreadth = rectBreadth;
        this.rectLength = rectLength;
        this.seriesMiddle = seriesMiddle;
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