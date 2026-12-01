protected void drawTasks(Graphics2D g2,
                         CategoryItemRendererState state,
                         Rectangle2D dataArea,
                         CategoryPlot plot,
                         CategoryAxis domainAxis,
                         ValueAxis rangeAxis,
                         GanttCategoryDataset dataset,
                         int row,
                         int column) {

    int count = dataset.getSubIntervalCount(row, column);
    if (count == 0) {
        drawTask(g2, state, dataArea, plot, domainAxis, rangeAxis,
                dataset, row, column);
        return;
    }

    PlotOrientation orientation = plot.getOrientation();
    RectangleEdge rangeAxisLocation = plot.getRangeAxisEdge();
    
    for (int subinterval = 0; subinterval < count; subinterval++) {
        drawSubInterval(g2, state, dataArea, plot, domainAxis, rangeAxis, 
                       dataset, row, column, subinterval, orientation, rangeAxisLocation);
    }
}

private void drawSubInterval(Graphics2D g2, CategoryItemRendererState state,
                           Rectangle2D dataArea, CategoryPlot plot,
                           CategoryAxis domainAxis, ValueAxis rangeAxis,
                           GanttCategoryDataset dataset, int row, int column,
                           int subinterval, PlotOrientation orientation,
                           RectangleEdge rangeAxisLocation) {
    
    DoubleValuePair translatedValues = getTranslatedValues(rangeAxis, dataArea, 
                                                          rangeAxisLocation, dataset, 
                                                          row, column, subinterval);
    if (translatedValues == null) {
        return;
    }

    double rectStart = calculateBarW0(plot, orientation, dataArea, domainAxis, 
                                      state, row, column);
    double rectLength = Math.abs(translatedValues.second - translatedValues.first);
    double rectBreadth = state.getBarWidth();

    Rectangle2D bar = createBarRectangle(rectStart, translatedValues, rectLength, 
                                       rectBreadth, orientation);
    RectangleEdge barBase = getBarBase(orientation);

    BarCompletionInfo completionInfo = createCompletionBars(dataset, row, column, 
                                                           subinterval, orientation,
                                                           rectStart, rectBreadth, 
                                                           translatedValues, rectLength);

    renderBar(g2, state, plot, row, column, bar, barBase, completionInfo);

    if (subinterval == dataset.getSubIntervalCount(row, column) - 1) {
        updateCrosshair(g2, state, dataArea, plot, domainAxis, dataset, 
                       row, column, translatedValues.second);
    }

    collectEntityInfo(state, dataset, row, column, bar);
}

private DoubleValuePair getTranslatedValues(ValueAxis rangeAxis, Rectangle2D dataArea,
                                           RectangleEdge rangeAxisLocation,
                                           GanttCategoryDataset dataset,
                                           int row, int column, int subinterval) {
    Number value0 = dataset.getStartValue(row, column, subinterval);
    if (value0 == null) {
        return null;
    }
    double translatedValue0 = rangeAxis.valueToJava2D(
            value0.doubleValue(), dataArea, rangeAxisLocation);

    Number value1 = dataset.getEndValue(row, column, subinterval);
    if (value1 == null) {
        return null;
    }
    double translatedValue1 = rangeAxis.valueToJava2D(
            value1.doubleValue(), dataArea, rangeAxisLocation);

    if (translatedValue1 < translatedValue0) {
        double temp = translatedValue1;
        translatedValue1 = translatedValue0;
        translatedValue0 = temp;
    }

    return new DoubleValuePair(translatedValue0, translatedValue1);
}

private Rectangle2D createBarRectangle(double rectStart, DoubleValuePair values,
                                      double rectLength, double rectBreadth,
                                      PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(values.first, rectStart, rectLength, rectBreadth);
    } else {
        return new Rectangle2D.Double(rectStart, values.first, rectBreadth, rectLength);
    }
}

private RectangleEdge getBarBase(PlotOrientation orientation) {
    return orientation == PlotOrientation.HORIZONTAL ? 
           RectangleEdge.LEFT : RectangleEdge.BOTTOM;
}

private BarCompletionInfo createCompletionBars(GanttCategoryDataset dataset, 
                                              int row, int column, int subinterval,
                                              PlotOrientation orientation,
                                              double rectStart, double rectBreadth,
                                              DoubleValuePair translatedValues,
                                              double rectLength) {
    Number percent = dataset.getPercentComplete(row, column, subinterval);
    double start = getStartPercent();
    double end = getEndPercent();
    
    if (percent == null) {
        return new BarCompletionInfo(null, null);
    }

    double p = percent.doubleValue();
    Rectangle2D completeBar, incompleteBar;

    if (orientation == PlotOrientation.HORIZONTAL) {
        completeBar = new Rectangle2D.Double(translatedValues.first,
                rectStart + start * rectBreadth, rectLength * p,
                rectBreadth * (end - start));
        incompleteBar = new Rectangle2D.Double(translatedValues.first
                + rectLength * p, rectStart + start * rectBreadth,
                rectLength * (1 - p), rectBreadth * (end - start));
    } else {
        completeBar = new Rectangle2D.Double(rectStart + start * rectBreadth,
                translatedValues.first + rectLength * (1 - p),
                rectBreadth * (end - start), rectLength * p);
        incompleteBar = new Rectangle2D.Double(rectStart + start * rectBreadth,
                translatedValues.first, rectBreadth * (end - start),
                rectLength * (1 - p));
    }

    return new BarCompletionInfo(completeBar, incompleteBar);
}

private void renderBar(Graphics2D g2, CategoryItemRendererState state,
                      CategoryPlot plot, int row, int column,
                      Rectangle2D bar, RectangleEdge barBase,
                      BarCompletionInfo completionInfo) {
    
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, row, column, bar, barBase, true);
    }
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);

    if (completionInfo.completeBar != null) {
        g2.setPaint(getCompletePaint());
        g2.fill(completionInfo.completeBar);
    }
    if (completionInfo.incompleteBar != null) {
        g2.setPaint(getIncompletePaint());
        g2.fill(completionInfo.incompleteBar);
    }
    
    if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        g2.setStroke(getItemStroke(row, column));
        g2.setPaint(getItemOutlinePaint(row, column));
        g2.draw(bar);
    }
}

private void updateCrosshair(Graphics2D g2, CategoryItemRendererState state,
                           Rectangle2D dataArea, CategoryPlot plot,
                           CategoryAxis domainAxis, GanttCategoryDataset dataset,
                           int row, int column, double translatedValue) {
    
    int datasetIndex = plot.indexOf(dataset);
    Comparable columnKey = dataset.getColumnKey(column);
    Comparable rowKey = dataset.getRowKey(row);
    double xx = domainAxis.getCategorySeriesMiddle(columnKey, rowKey, dataset,
            getItemMargin(), dataArea, plot.getDomainAxisEdge());
    
    updateCrosshairValues(state.getCrosshairState(), dataset.getRowKey(row),
            dataset.getColumnKey(column), translatedValue, datasetIndex, xx,
            translatedValue, plot.getOrientation());
}

private void collectEntityInfo(CategoryItemRendererState state,
                              GanttCategoryDataset dataset, int row, int column,
                              Rectangle2D bar) {
    if (state.getInfo() != null) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, bar);
        }
    }
}

private static class DoubleValuePair {
    final double first;
    final double second;
    
    DoubleValuePair(double first, double second) {
        this.first = first;
        this.second = second;
    }
}

private static class BarCompletionInfo {
    final Rectangle2D completeBar;
    final Rectangle2D incompleteBar;
    
    BarCompletionInfo(Rectangle2D completeBar, Rectangle2D incompleteBar) {
        this.completeBar = completeBar;
        this.incompleteBar = incompleteBar;
    }
}