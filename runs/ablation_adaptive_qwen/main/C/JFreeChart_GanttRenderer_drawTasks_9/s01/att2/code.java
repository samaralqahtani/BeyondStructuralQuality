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
        drawSingleTask(g2, state, dataArea, plot, domainAxis, rangeAxis, 
                      dataset, row, column, subinterval, orientation, rangeAxisLocation, 
                      subinterval == count - 1);
    }
}

private void drawSingleTask(Graphics2D g2, CategoryItemRendererState state,
                           Rectangle2D dataArea, CategoryPlot plot,
                           CategoryAxis domainAxis, ValueAxis rangeAxis,
                           GanttCategoryDataset dataset, int row, int column,
                           int subinterval, PlotOrientation orientation,
                           RectangleEdge rangeAxisLocation, boolean isLast) {
    
    // value 0
    Number value0 = dataset.getStartValue(row, column, subinterval);
    if (value0 == null) {
        return;
    }
    double translatedValue0 = rangeAxis.valueToJava2D(
            value0.doubleValue(), dataArea, rangeAxisLocation);

    // value 1
    Number value1 = dataset.getEndValue(row, column, subinterval);
    if (value1 == null) {
        return;
    }
    double translatedValue1 = rangeAxis.valueToJava2D(
            value1.doubleValue(), dataArea, rangeAxisLocation);

    if (translatedValue1 < translatedValue0) {
        double temp = translatedValue1;
        translatedValue1 = translatedValue0;
        translatedValue0 = temp;
    }

    double rectStart = calculateBarW0(plot, orientation, dataArea, domainAxis, 
                                     state, row, column);
    double rectLength = Math.abs(translatedValue1 - translatedValue0);
    double rectBreadth = state.getBarWidth();

    Rectangle2D bar = null;
    RectangleEdge barBase = null;
    if (orientation == PlotOrientation.HORIZONTAL) {
        bar = new Rectangle2D.Double(translatedValue0, rectStart,
                rectLength, rectBreadth);
        barBase = RectangleEdge.LEFT;
    }
    else {
        bar = new Rectangle2D.Double(rectStart, translatedValue0,
                rectBreadth, rectLength);
        barBase = RectangleEdge.BOTTOM;
    }

    // Draw the main bar
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, row, column, bar,
                barBase, true);
    }
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);

    // Draw completion bars
    drawCompletionBars(g2, dataset, row, column, subinterval, rectStart, 
                      translatedValue0, rectLength, rectBreadth, orientation);

    if (isDrawBarOutline()
            && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        g2.setStroke(getItemStroke(row, column));
        g2.setPaint(getItemOutlinePaint(row, column));
        g2.draw(bar);
    }

    if (isLast) {
        // submit the current data point as a crosshair candidate
        int datasetIndex = plot.indexOf(dataset);
        Comparable columnKey = dataset.getColumnKey(column);
        Comparable rowKey = dataset.getRowKey(row);
        double xx = domainAxis.getCategorySeriesMiddle(columnKey,
                rowKey, dataset, getItemMargin(), dataArea,
                plot.getDomainAxisEdge());
        updateCrosshairValues(state.getCrosshairState(),
                dataset.getRowKey(row), dataset.getColumnKey(column),
                value1.doubleValue(), datasetIndex, xx,
                translatedValue1, orientation);
    }

    // collect entity and tool tip information...
    if (state.getInfo() != null) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, bar);
        }
    }
}

private void drawCompletionBars(Graphics2D g2, GanttCategoryDataset dataset,
                               int row, int column, int subinterval,
                               double rectStart, double translatedValue0,
                               double rectLength, double rectBreadth,
                               PlotOrientation orientation) {
    
    Number percent = dataset.getPercentComplete(row, column, subinterval);
    if (percent == null) {
        return;
    }

    double p = percent.doubleValue();
    double start = getStartPercent();
    double end = getEndPercent();

    Rectangle2D completeBar = null;
    Rectangle2D incompleteBar = null;

    if (orientation == PlotOrientation.HORIZONTAL) {
        completeBar = new Rectangle2D.Double(translatedValue0,
                rectStart + start * rectBreadth, rectLength * p,
                rectBreadth * (end - start));
        incompleteBar = new Rectangle2D.Double(translatedValue0
                + rectLength * p, rectStart + start * rectBreadth,
                rectLength * (1 - p), rectBreadth * (end - start));
    } else {
        completeBar = new Rectangle2D.Double(rectStart + start
                * rectBreadth, translatedValue0 + rectLength
                * (1 - p), rectBreadth * (end - start),
                rectLength * p);
        incompleteBar = new Rectangle2D.Double(rectStart + start
                * rectBreadth, translatedValue0, rectBreadth
                * (end - start), rectLength * (1 - p));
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