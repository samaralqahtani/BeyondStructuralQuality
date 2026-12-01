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
        
        if (subinterval == count - 1) {
            handleLastSubinterval(state, dataArea, plot, domainAxis, dataset, 
                                 row, column, rangeAxis);
        }
        
        // collect entity and tool tip information...
        if (state.getInfo() != null) {
            EntityCollection entities = state.getEntityCollection();
            if (entities != null) {
                Rectangle2D bar = createBarRectangle(state, dataArea, plot, domainAxis, 
                                                   rangeAxis, dataset, row, column, 
                                                   subinterval, orientation, rangeAxisLocation);
                addItemEntity(entities, dataset, row, column, bar);
            }
        }
    }
}

private void drawSingleTask(Graphics2D g2, CategoryItemRendererState state,
                           Rectangle2D dataArea, CategoryPlot plot,
                           CategoryAxis domainAxis, ValueAxis rangeAxis,
                           GanttCategoryDataset dataset, int row, int column,
                           int subinterval, PlotOrientation orientation,
                           RectangleEdge rangeAxisLocation) {
    
    double[] translatedValues = getTranslatedValues(rangeAxis, dataArea, 
                                                   rangeAxisLocation, dataset, 
                                                   row, column, subinterval);
    if (translatedValues == null) {
        return;
    }
    
    double translatedValue0 = translatedValues[0];
    double translatedValue1 = translatedValues[1];
    
    Rectangle2D bar = createBarRectangle(state, dataArea, plot, domainAxis, 
                                        rangeAxis, dataset, row, column, 
                                        subinterval, orientation, rangeAxisLocation);
    
    RectangleEdge barBase = getBarBase(orientation);
    
    // Draw the bars
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, row, column, bar, barBase, true);
    }
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);
    
    // Draw complete/incomplete sections
    drawCompletionBars(g2, state, dataArea, plot, domainAxis, rangeAxis, 
                      dataset, row, column, subinterval, bar, orientation);
    
    // Draw outline if needed
    if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        g2.setStroke(getItemStroke(row, column));
        g2.setPaint(getItemOutlinePaint(row, column));
        g2.draw(bar);
    }
}

private double[] getTranslatedValues(ValueAxis rangeAxis, Rectangle2D dataArea,
                                    RectangleEdge rangeAxisLocation,
                                    GanttCategoryDataset dataset,
                                    int row, int column, int subinterval) {
    // value 0
    Number value0 = dataset.getStartValue(row, column, subinterval);
    if (value0 == null) {
        return null;
    }
    double translatedValue0 = rangeAxis.valueToJava2D(
            value0.doubleValue(), dataArea, rangeAxisLocation);

    // value 1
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
    
    return new double[]{translatedValue0, translatedValue1};
}

private Rectangle2D createBarRectangle(CategoryItemRendererState state,
                                      Rectangle2D dataArea, CategoryPlot plot,
                                      CategoryAxis domainAxis, ValueAxis rangeAxis,
                                      GanttCategoryDataset dataset, int row, int column,
                                      int subinterval, PlotOrientation orientation,
                                      RectangleEdge rangeAxisLocation) {
    
    double rectStart = calculateBarW0(plot, orientation, dataArea, domainAxis, 
                                     state, row, column);
    
    double[] translatedValues = getTranslatedValues(rangeAxis, dataArea, 
                                                   rangeAxisLocation, dataset, 
                                                   row, column, subinterval);
    if (translatedValues == null) {
        return null;
    }
    
    double rectLength = Math.abs(translatedValues[1] - translatedValues[0]);
    double rectBreadth = state.getBarWidth();
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        return new Rectangle2D.Double(translatedValues[0], rectStart,
                rectLength, rectBreadth);
    } else {
        return new Rectangle2D.Double(rectStart, translatedValues[0],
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

private void drawCompletionBars(Graphics2D g2, CategoryItemRendererState state,
                                Rectangle2D dataArea, CategoryPlot plot,
                                CategoryAxis domainAxis, ValueAxis rangeAxis,
                                GanttCategoryDataset dataset, int row, int column,
                                int subinterval, Rectangle2D bar,
                                PlotOrientation orientation) {
    
    Number percent = dataset.getPercentComplete(row, column, subinterval);
    if (percent == null) {
        return;
    }
    
    double p = percent.doubleValue();
    double start = getStartPercent();
    double end = getEndPercent();
    double rectBreadth = state.getBarWidth();
    
    Rectangle2D completeBar = null;
    Rectangle2D incompleteBar = null;
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        double barX = bar.getX();
        double barY = bar.getY();
        double barWidth = bar.getWidth();
        double barHeight = bar.getHeight();
        
        completeBar = new Rectangle2D.Double(barX, barY + start * rectBreadth,
                barWidth * p, rectBreadth * (end - start));
        incompleteBar = new Rectangle2D.Double(barX + barWidth * p,
                barY + start * rectBreadth, barWidth * (1 - p),
                rectBreadth * (end - start));
    } else {
        double barX = bar.getX();
        double barY = bar.getY();
        double barWidth = bar.getWidth();
        double barHeight = bar.getHeight();
        
        completeBar = new Rectangle2D.Double(barX + start * rectBreadth,
                barY + barHeight * (1 - p), rectBreadth * (end - start),
                barHeight * p);
        incompleteBar = new Rectangle2D.Double(barX + start * rectBreadth, barY,
                rectBreadth * (end - start), barHeight * (1 - p));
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

private void handleLastSubinterval(CategoryItemRendererState state,
                                  Rectangle2D dataArea, CategoryPlot plot,
                                  CategoryAxis domainAxis,
                                  GanttCategoryDataset dataset,
                                  int row, int column,
                                  ValueAxis rangeAxis) {
    int datasetIndex = plot.indexOf(dataset);
    Comparable columnKey = dataset.getColumnKey(column);
    Comparable rowKey = dataset.getRowKey(row);
    double xx = domainAxis.getCategorySeriesMiddle(columnKey, rowKey, dataset,
            getItemMargin(), dataArea, plot.getDomainAxisEdge());
    
    // Get the last value for crosshair
    Number lastValue = dataset.getEndValue(row, column, 
                                           dataset.getSubIntervalCount(row, column) - 1);
    if (lastValue != null) {
        double translatedValue = rangeAxis.valueToJava2D(lastValue.doubleValue(),
                dataArea, plot.getRangeAxisEdge());
        updateCrosshairValues(state.getCrosshairState(),
                dataset.getRowKey(row), dataset.getColumnKey(column),
                lastValue.doubleValue(), datasetIndex, xx, translatedValue,
                plot.getOrientation());
    }
}