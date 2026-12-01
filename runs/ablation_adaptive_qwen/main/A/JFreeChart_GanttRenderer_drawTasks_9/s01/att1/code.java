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
        drawSubinterval(g2, state, dataArea, plot, domainAxis, rangeAxis, 
                       dataset, row, column, subinterval, orientation, rangeAxisLocation);
    }
}

private void drawSubinterval(Graphics2D g2,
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
    Double[] values = getTranslatedValues(rangeAxis, dataArea, rangeAxisLocation, 
                                          dataset, row, column, subinterval);
    if (values == null) {
        return;
    }
    
    double translatedValue0 = values[0];
    double translatedValue1 = values[1];

    // Calculate bar dimensions
    double rectStart = calculateBarW0(plot, orientation, dataArea, domainAxis, 
                                     state, row, column);
    double rectLength = Math.abs(translatedValue1 - translatedValue0);
    double rectBreadth = state.getBarWidth();

    // Create bar rectangle
    Rectangle2D bar = createBarRectangle(orientation, translatedValue0, 
                                       rectStart, rectLength, rectBreadth);
    RectangleEdge barBase = getBarBase(orientation);

    // Draw bars
    drawBars(g2, state, plot, row, column, bar, barBase, dataset, 
             rectStart, rectBreadth, rectLength, translatedValue0, orientation);

    // Update crosshair and collect entities
    if (subinterval == dataset.getSubIntervalCount(row, column) - 1) {
        updateCrosshair(g2, state, dataArea, plot, domainAxis, dataset, 
                       row, column, translatedValue1, orientation);
    }
    
    collectEntityInfo(state, dataset, row, column, bar);
}

private Double[] getTranslatedValues(ValueAxis rangeAxis, 
                                    Rectangle2D dataArea,
                                    RectangleEdge rangeAxisLocation,
                                    GanttCategoryDataset dataset,
                                    int row, 
                                    int column, 
                                    int subinterval) {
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
    
    return new Double[]{translatedValue0, translatedValue1};
}

private Rectangle2D createBarRectangle(PlotOrientation orientation,
                                      double translatedValue0,
                                      double rectStart,
                                      double rectLength,
                                      double rectBreadth) {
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

private void drawBars(Graphics2D g2,
                     CategoryItemRendererState state,
                     CategoryPlot plot,
                     int row,
                     int column,
                     Rectangle2D bar,
                     RectangleEdge barBase,
                     GanttCategoryDataset dataset,
                     double rectStart,
                     double rectBreadth,
                     double rectLength,
                     double translatedValue0,
                     PlotOrientation orientation) {

    Rectangle2D completeBar = null;
    Rectangle2D incompleteBar = null;
    
    Number percent = dataset.getPercentComplete(row, column, column);
    if (percent != null) {
        double p = percent.doubleValue();
        double start = getStartPercent();
        double end = getEndPercent();
        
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
    }

    // Paint bars
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, row, column, bar,
                barBase, true);
    }
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);

    // Fill completion bars
    if (completeBar != null) {
        g2.setPaint(getCompletePaint());
        g2.fill(completeBar);
    }
    if (incompleteBar != null) {
        g2.setPaint(getIncompletePaint());
        g2.fill(incompleteBar);
    }
    
    // Draw outline
    if (isDrawBarOutline()
            && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        g2.setStroke(getItemStroke(row, column));
        g2.setPaint(getItemOutlinePaint(row, column));
        g2.draw(bar);
    }
}

private void updateCrosshair(Graphics2D g2,
                           CategoryItemRendererState state,
                           Rectangle2D dataArea,
                           CategoryPlot plot,
                           CategoryAxis domainAxis,
                           GanttCategoryDataset dataset,
                           int row,
                           int column,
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
            dataset.getEndValue(row, column, dataset.getSubIntervalCount(row, column) - 1).doubleValue(),
            datasetIndex, xx, translatedValue1, orientation);
}

private void collectEntityInfo(CategoryItemRendererState state,
                              GanttCategoryDataset dataset,
                              int row,
                              int column,
                              Rectangle2D bar) {
    if (state.getInfo() != null) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, bar);
        }
    }
}