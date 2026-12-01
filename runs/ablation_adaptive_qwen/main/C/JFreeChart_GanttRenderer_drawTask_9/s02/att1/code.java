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
    ValueCoordinatePair coordinates = getValueCoordinates(dataset, rangeAxis, dataArea, rangeAxisLocation, row, column);
    if (coordinates == null) {
        return;
    }

    double rectStart = calculateBarW0(plot, orientation, dataArea, domainAxis, state, row, column);
    double rectBreadth = state.getBarWidth();
    double rectLength = Math.abs(coordinates.java2dValue1 - coordinates.java2dValue0);

    Rectangle2D bar = createBarRectangle(orientation, coordinates.java2dValue0, coordinates.java2dValue1, rectStart, rectBreadth, rectLength);
    RectangleEdge barBase = getBarBase(orientation);

    // Create complete/incomplete bars
    BarComponents bars = createCompletionBars(dataset, orientation, row, column, 
                                             coordinates.java2dValue0, coordinates.java2dValue1, 
                                             rectStart, rectBreadth, rectLength);
    
    // Draw the bars
    drawMainBar(g2, plot, bar, barBase, row, column, state);
    drawCompletionBars(g2, bars);

    // Draw outline
    drawBarOutline(g2, state, row, column, bar);

    // Handle labels
    handleItemLabels(g2, dataset, plot, row, column, bar);

    // Update crosshairs
    updateCrosshair(dataset, plot, domainAxis, state, dataArea, row, column, 
                   coordinates.value1, rectStart, coordinates.java2dValue1, orientation);

    // Collect entities
    collectEntities(state, dataset, row, column, bar);
}

private ValueCoordinatePair getValueCoordinates(GanttCategoryDataset dataset,
                                               ValueAxis rangeAxis,
                                               Rectangle2D dataArea,
                                               RectangleEdge rangeAxisLocation,
                                               int row, int column) {
    Number value0 = dataset.getEndValue(row, column);
    if (value0 == null) {
        return null;
    }
    double java2dValue0 = rangeAxis.valueToJava2D(value0.doubleValue(), dataArea, rangeAxisLocation);

    Number value1 = dataset.getStartValue(row, column);
    if (value1 == null) {
        return null;
    }
    double java2dValue1 = rangeAxis.valueToJava2D(value1.doubleValue(), dataArea, rangeAxisLocation);

    // Ensure proper ordering
    if (java2dValue1 < java2dValue0) {
        double temp = java2dValue1;
        java2dValue1 = java2dValue0;
        java2dValue0 = temp;
    }

    return new ValueCoordinatePair(value0, value1, java2dValue0, java2dValue1);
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
    if (orientation == PlotOrientation.HORIZONTAL) {
        return RectangleEdge.LEFT;
    } else {
        return RectangleEdge.BOTTOM;
    }
}

private BarComponents createCompletionBars(GanttCategoryDataset dataset,
                                          PlotOrientation orientation,
                                          int row, int column,
                                          double java2dValue0,
                                          double java2dValue1,
                                          double rectStart,
                                          double rectBreadth,
                                          double rectLength) {
    Rectangle2D completeBar = null;
    Rectangle2D incompleteBar = null;
    
    Number percent = dataset.getPercentComplete(row, column);
    double start = getStartPercent();
    double end = getEndPercent();
    
    if (percent != null) {
        double p = percent.doubleValue();
        if (orientation == PlotOrientation.HORIZONTAL) {
            completeBar = new Rectangle2D.Double(java2dValue0,
                    rectStart + start * rectBreadth, rectLength * p,
                    rectBreadth * (end - start));
            incompleteBar = new Rectangle2D.Double(java2dValue0
                    + rectLength * p, rectStart + start * rectBreadth,
                    rectLength * (1 - p), rectBreadth * (end - start));
        }
        else if (orientation == PlotOrientation.VERTICAL) {
            completeBar = new Rectangle2D.Double(rectStart + start
                    * rectBreadth, java2dValue1 + rectLength * (1 - p),
                    rectBreadth * (end - start), rectLength * p);
            incompleteBar = new Rectangle2D.Double(rectStart + start
                    * rectBreadth, java2dValue1, rectBreadth * (end
                    - start), rectLength * (1 - p));
        }
    }
    
    return new BarComponents(completeBar, incompleteBar);
}

private void drawMainBar(Graphics2D g2, CategoryPlot plot, Rectangle2D bar,
                        RectangleEdge barBase, int row, int column,
                        CategoryItemRendererState state) {
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, row, column, bar, barBase, true);
    }
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);
}

private void drawCompletionBars(Graphics2D g2, BarComponents bars) {
    if (bars.completeBar != null) {
        g2.setPaint(getCompletePaint());
        g2.fill(bars.completeBar);
    }
    if (bars.incompleteBar != null) {
        g2.setPaint(getIncompletePaint());
        g2.fill(bars.incompleteBar);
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

private void handleItemLabels(Graphics2D g2, CategoryDataset dataset,
                             CategoryPlot plot, int row, int column,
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
                            int row, int column,
                            Number value1,
                            double rectStart,
                            double java2dValue1,
                            PlotOrientation orientation) {
    int datasetIndex = plot.indexOf(dataset);
    Comparable columnKey = dataset.getColumnKey(column);
    Comparable rowKey = dataset.getRowKey(row);
    double xx = domainAxis.getCategorySeriesMiddle(columnKey, rowKey,
            dataset, getItemMargin(), dataArea, plot.getDomainAxisEdge());
    updateCrosshairValues(state.getCrosshairState(),
            dataset.getRowKey(row), dataset.getColumnKey(column),
            value1.doubleValue(), datasetIndex, xx, java2dValue1, orientation);
}

private void collectEntities(CategoryItemRendererState state,
                             CategoryDataset dataset,
                             int row, int column,
                             Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private static class ValueCoordinatePair {
    final Number value0;
    final Number value1;
    final double java2dValue0;
    final double java2dValue1;
    
    ValueCoordinatePair(Number value0, Number value1, double java2dValue0, double java2dValue1) {
        this.value0 = value0;
        this.value1 = value1;
        this.java2dValue0 = java2dValue0;
        this.java2dValue1 = java2dValue1;
    }
}

private static class BarComponents {
    final Rectangle2D completeBar;
    final Rectangle2D incompleteBar;
    
    BarComponents(Rectangle2D completeBar, Rectangle2D incompleteBar) {
        this.completeBar = completeBar;
        this.incompleteBar = incompleteBar;
    }
}