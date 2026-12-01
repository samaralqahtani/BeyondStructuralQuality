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
                      dataset, row, column, subinterval, orientation, rangeAxisLocation);
    }
}

private void drawSingleTask(Graphics2D g2,
                           CategoryItemRendererState state,
                           Rectangle2D dataArea,
                           CategoryPlot plot,
                           CategoryAxis domainAxis,
                           ValueAxis rangeAxis,
                           GanttCategoryDataset dataset,
                           int row,
                           int column,
                           int subinterval,
                           PlotOrientation orientation,
                           RectangleEdge rangeAxisLocation) {

    // Get values
    Number value0 = dataset.getStartValue(row, column, subinterval);
    Number value1 = dataset.getEndValue(row, column, subinterval);
    
    if (value0 == null || value1 == null) {
        return;
    }
    
    double translatedValue0 = rangeAxis.valueToJava2D(
            value0.doubleValue(), dataArea, rangeAxisLocation);
    double translatedValue1 = rangeAxis.valueToJava2D(
            value1.doubleValue(), dataArea, rangeAxisLocation);

    if (translatedValue1 < translatedValue0) {
        double temp = translatedValue1;
        translatedValue1 = translatedValue0;
        translatedValue0 = temp;
    }

    // Calculate bar dimensions
    double rectStart = calculateBarW0(plot, orientation, dataArea, 
                                     domainAxis, state, row, column);
    double rectLength = Math.abs(translatedValue1 - translatedValue0);
    double rectBreadth = state.getBarWidth();

    // Create bar rectangle
    Rectangle2D bar = createBarRectangle(rectStart, translatedValue0, 
                                        rectLength, rectBreadth, orientation);
    RectangleEdge barBase = getBarBase(orientation);

    // Draw the bars
    drawBarComponents(g2, state, plot, row, column, bar, barBase, 
                     dataset, row, column, subinterval, rectStart, 
                     rectLength, rectBreadth, orientation);

    // Update crosshair values for last subinterval
    if (subinterval == dataset.getSubIntervalCount(row, column) - 1) {
        updateCrosshairForLastSubinterval(state, plot, dataset, row, column,
                                         domainAxis, dataArea, value1, 
                                         translatedValue1, orientation);
    }

    // Collect entity information
    collectEntityInfo(state, dataset, row, column, bar);
}

private Rectangle2D createBarRectangle(double rectStart, double translatedValue0,
                                      double rectLength, double rectBreadth,
                                      PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(translatedValue0, rectStart,
                                     rectLength, rectBreadth);
    } else {
        return new Rectangle2D.Double(rectStart, translatedValue0,
                                     rectBreadth, rectLength);
    }
}

private RectangleEdge getBarBase(PlotOrientation orientation) {
    if (orientation == PlotOrientation.HORIZONTAL) {
        return RectangleEdge.LEFT;
    } else {
        return RectangleEdge.BOTTOM;
    }
}

private void drawBarComponents(Graphics2D g2,
                              CategoryItemRendererState state,
                              CategoryPlot plot,
                              int row, int column,
                              Rectangle2D bar,
                              RectangleEdge barBase,
                              GanttCategoryDataset dataset,
                              int datasetRow, int datasetColumn,
                              int subinterval,
                              double rectStart,
                              double rectLength,
                              double rectBreadth,
                              PlotOrientation orientation) {

    // Draw shadows and main bar
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, row, column, bar,
                                      barBase, true);
    }
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);

    // Draw complete/incomplete portions
    drawCompletionBars(g2, dataset, datasetRow, datasetColumn, subinterval,
                       rectStart, rectLength, rectBreadth, orientation);

    // Draw bar outline
    if (isDrawBarOutline()
            && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        g2.setStroke(getItemStroke(row, column));
        g2.setPaint(getItemOutlinePaint(row, column));
        g2.draw(bar);
    }
}

private void drawCompletionBars(Graphics2D g2,
                                GanttCategoryDataset dataset,
                                int row, int column, int subinterval,
                                double rectStart,
                                double rectLength,
                                double rectBreadth,
                                PlotOrientation orientation) {

    Number percent = dataset.getPercentComplete(row, column, subinterval);
    if (percent == null) {
        return;
    }

    double p = percent.doubleValue();
    double start = getStartPercent();
    double end = getEndPercent();

    Rectangle2D completeBar;
    Rectangle2D incompleteBar;

    if (orientation == PlotOrientation.HORIZONTAL) {
        completeBar = new Rectangle2D.Double(rectStart, 
                                           rectStart + start * rectBreadth, 
                                           rectLength * p,
                                           rectBreadth * (end - start));
        incompleteBar = new Rectangle2D.Double(rectStart + rectLength * p,
                                               rectStart + start * rectBreadth,
                                               rectLength * (1 - p), 
                                               rectBreadth * (end - start));
    } else {
        completeBar = new Rectangle2D.Double(rectStart + start * rectBreadth,
                                             rectStart + rectLength * (1 - p),
                                             rectBreadth * (end - start),
                                             rectLength * p);
        incompleteBar = new Rectangle2D.Double(rectStart + start * rectBreadth,
                                               rectStart,
                                               rectBreadth * (end - start),
                                               rectLength * (1 - p));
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

private void updateCrosshairForLastSubinterval(CategoryItemRendererState state,
                                              CategoryPlot plot,
                                              GanttCategoryDataset dataset,
                                              int row, int column,
                                              CategoryAxis domainAxis,
                                              Rectangle2D dataArea,
                                              Number value1,
                                              double translatedValue1,
                                              PlotOrientation orientation) {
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

private void collectEntityInfo(CategoryItemRendererState state,
                              GanttCategoryDataset dataset,
                              int row, int column,
                              Rectangle2D bar) {
    if (state.getInfo() != null) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, bar);
        }
    }
}