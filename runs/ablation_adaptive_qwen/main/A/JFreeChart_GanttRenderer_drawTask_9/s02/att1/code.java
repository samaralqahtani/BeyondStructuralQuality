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

    double[] java2dValues = convertValuesToJava2D(values, rangeAxis, dataArea, rangeAxisLocation);
    ValuePair sortedValues = ensureProperOrder(values.value0, values.value1, java2dValues[0], java2dValues[1]);

    double rectStart = calculateBarW0(plot, orientation, dataArea, domainAxis, state, row, column);
    double rectBreadth = state.getBarWidth();
    double rectLength = Math.abs(java2dValues[1] - java2dValues[0]);

    BarGeometry barGeometry = createBarGeometry(orientation, rectStart, rectBreadth, rectLength, 
                                                 sortedValues.java2dValue0, sortedValues.java2dValue1);

    ProgressBars progressBars = createProgressBars(dataset, row, column, orientation, rectStart, 
                                                   rectBreadth, rectLength, sortedValues);

    renderBar(g2, state, row, column, barGeometry.bar, barGeometry.barBase);

    if (progressBars.completeBar != null) {
        g2.setPaint(getCompletePaint());
        g2.fill(progressBars.completeBar);
    }
    if (progressBars.incompleteBar != null) {
        g2.setPaint(getIncompletePaint());
        g2.fill(progressBars.incompleteBar);
    }

    drawBarOutline(g2, state, row, column, barGeometry.bar);

    drawItemLabels(g2, dataset, row, column, plot, barGeometry.bar);

    updateCrosshairs(dataset, row, column, plot, domainAxis, dataArea, orientation, 
                     sortedValues.value1, rectStart, java2dValues[1]);

    addEntityIfRequired(state, dataset, row, column, barGeometry.bar);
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

private double[] convertValuesToJava2D(ValuePair values, ValueAxis rangeAxis, 
                                      Rectangle2D dataArea, RectangleEdge rangeAxisLocation) {
    double java2dValue0 = rangeAxis.valueToJava2D(values.value0.doubleValue(), dataArea, rangeAxisLocation);
    double java2dValue1 = rangeAxis.valueToJava2D(values.value1.doubleValue(), dataArea, rangeAxisLocation);
    return new double[]{java2dValue0, java2dValue1};
}

private ValuePair ensureProperOrder(Number value0, Number value1, double java2dValue0, double java2dValue1) {
    if (java2dValue1 < java2dValue0) {
        return new ValuePair(value1, value0, java2dValue1, java2dValue0);
    }
    return new ValuePair(value0, value1, java2dValue0, java2dValue1);
}

private BarGeometry createBarGeometry(PlotOrientation orientation, double rectStart, double rectBreadth, 
                                     double rectLength, double java2dValue0, double java2dValue1) {
    Rectangle2D bar = null;
    RectangleEdge barBase = null;
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        bar = new Rectangle2D.Double(java2dValue0, rectStart, rectLength, rectBreadth);
        barBase = RectangleEdge.LEFT;
    } else {
        bar = new Rectangle2D.Double(rectStart, java2dValue1, rectBreadth, rectLength);
        barBase = RectangleEdge.BOTTOM;
    }
    
    return new BarGeometry(bar, barBase);
}

private ProgressBars createProgressBars(GanttCategoryDataset dataset, int row, int column,
                                       PlotOrientation orientation, double rectStart, double rectBreadth,
                                       double rectLength, ValuePair values) {
    Number percent = dataset.getPercentComplete(row, column);
    if (percent == null) {
        return new ProgressBars(null, null);
    }

    double p = percent.doubleValue();
    double start = getStartPercent();
    double end = getEndPercent();

    Rectangle2D completeBar = null;
    Rectangle2D incompleteBar = null;

    if (orientation == PlotOrientation.HORIZONTAL) {
        completeBar = new Rectangle2D.Double(values.java2dValue0, 
                                           rectStart + start * rectBreadth, 
                                           rectLength * p, 
                                           rectBreadth * (end - start));
        incompleteBar = new Rectangle2D.Double(values.java2dValue0 + rectLength * p, 
                                               rectStart + start * rectBreadth, 
                                               rectLength * (1 - p), 
                                               rectBreadth * (end - start));
    } else {
        completeBar = new Rectangle2D.Double(rectStart + start * rectBreadth, 
                                             values.java2dValue1 + rectLength * (1 - p), 
                                             rectBreadth * (end - start), 
                                             rectLength * p);
        incompleteBar = new Rectangle2D.Double(rectStart + start * rectBreadth, 
                                              values.java2dValue1, 
                                              rectBreadth * (end - start), 
                                              rectLength * (1 - p));
    }

    return new ProgressBars(completeBar, incompleteBar);
}

private void renderBar(Graphics2D g2, CategoryItemRendererState state, int row, int column, 
                      Rectangle2D bar, RectangleEdge barBase) {
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, row, column, bar, barBase, true);
    }
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);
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

private void updateCrosshairs(GanttCategoryDataset dataset, int row, int column, CategoryPlot plot, 
                             CategoryAxis domainAxis, Rectangle2D dataArea, PlotOrientation orientation, 
                             Number value1, double rectStart, double java2dValue1) {
    int datasetIndex = plot.indexOf(dataset);
    Comparable columnKey = dataset.getColumnKey(column);
    Comparable rowKey = dataset.getRowKey(row);
    double xx = domainAxis.getCategorySeriesMiddle(columnKey, rowKey, dataset, getItemMargin(), 
                                                  dataArea, plot.getDomainAxisEdge());
    updateCrosshairValues(state.getCrosshairState(), dataset.getRowKey(row), dataset.getColumnKey(column),
                         value1.doubleValue(), datasetIndex, xx, java2dValue1, orientation);
}

private void addEntityIfRequired(CategoryItemRendererState state, GanttCategoryDataset dataset, 
                                int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private static class ValuePair {
    final Number value0;
    final Number value1;
    final double java2dValue0;
    final double java2dValue1;

    ValuePair(Number value0, Number value1) {
        this(value0, value1, 0, 0);
    }

    ValuePair(Number value0, Number value1, double java2dValue0, double java2dValue1) {
        this.value0 = value0;
        this.value1 = value1;
        this.java2dValue0 = java2dValue0;
        this.java2dValue1 = java2dValue1;
    }
}

private static class BarGeometry {
    final Rectangle2D bar;
    final RectangleEdge barBase;

    BarGeometry(Rectangle2D bar, RectangleEdge barBase) {
        this.bar = bar;
        this.barBase = barBase;
    }
}

private static class ProgressBars {
    final Rectangle2D completeBar;
    final Rectangle2D incompleteBar;

    ProgressBars(Rectangle2D completeBar, Rectangle2D incompleteBar) {
        this.completeBar = completeBar;
        this.incompleteBar = incompleteBar;
    }
}