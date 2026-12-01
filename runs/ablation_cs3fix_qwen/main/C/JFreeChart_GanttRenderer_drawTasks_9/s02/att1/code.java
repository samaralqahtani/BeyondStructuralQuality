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
        Rectangle2D bar = createBarRectangle(rangeAxis, dataArea, rangeAxisLocation,
                dataset, row, column, subinterval, plot, state, orientation);
        
        if (bar == null) {
            return;
        }

        drawBarComponents(g2, state, plot, bar, orientation, dataset, 
                row, column, subinterval);
                
        if (subinterval == count - 1) {
            updateCrosshairForLastSubinterval(state, plot, dataset, row, column,
                    domainAxis, dataArea, rangeAxis, rangeAxisLocation);
        }
        
        collectEntityInformation(state, dataset, row, column, bar);
    }
}

private Rectangle2D createBarRectangle(ValueAxis rangeAxis, Rectangle2D dataArea,
        RectangleEdge rangeAxisLocation, GanttCategoryDataset dataset, int row,
        int column, int subinterval, CategoryPlot plot,
        CategoryItemRendererState state, PlotOrientation orientation) {
    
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

    double rectStart = calculateBarW0(plot, orientation, dataArea, 
            domainAxis, state, row, column);
    double rectLength = Math.abs(translatedValue1 - translatedValue0);
    double rectBreadth = state.getBarWidth();

    Rectangle2D bar = null;
    if (orientation == PlotOrientation.HORIZONTAL) {
        bar = new Rectangle2D.Double(translatedValue0, rectStart,
                rectLength, rectBreadth);
    } else if (orientation == PlotOrientation.VERTICAL) {
        bar = new Rectangle2D.Double(rectStart, translatedValue0,
                rectBreadth, rectLength);
    }
    
    return bar;
}

private void drawBarComponents(Graphics2D g2, CategoryItemRendererState state,
        CategoryPlot plot, Rectangle2D bar, PlotOrientation orientation,
        GanttCategoryDataset dataset, int row, int column, int subinterval) {
    
    RectangleEdge barBase = (orientation == PlotOrientation.HORIZONTAL) ? 
            RectangleEdge.LEFT : RectangleEdge.BOTTOM;
            
    // Draw shadows and main bar
    if (getShadowsVisible()) {
        getBarPainter().paintBarShadow(g2, this, row, column, bar,
                barBase, true);
    }
    getBarPainter().paintBar(g2, this, row, column, bar, barBase);

    // Draw completion indicators
    drawCompletionIndicators(g2, bar, orientation, dataset, row, column, 
            subinterval, plot);
            
    // Draw outline
    if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        g2.setStroke(getItemStroke(row, column));
        g2.setPaint(getItemOutlinePaint(row, column));
        g2.draw(bar);
    }
}

private void drawCompletionIndicators(Graphics2D g2, Rectangle2D bar,
        PlotOrientation orientation, GanttCategoryDataset dataset, int row,
        int column, int subinterval, CategoryPlot plot) {
    
    Number percent = dataset.getPercentComplete(row, column, subinterval);
    if (percent == null) {
        return;
    }
    
    double start = getStartPercent();
    double end = getEndPercent();
    double p = percent.doubleValue();
    double rectStart = bar.getX();
    double rectBreadth = bar.getHeight();
    double translatedValue0 = bar.getY();
    double rectLength = bar.getWidth();
    
    if (orientation == PlotOrientation.HORIZONTAL) {
        rectStart = bar.getY();
        rectBreadth = bar.getHeight();
        translatedValue0 = bar.getX();
        rectLength = bar.getWidth();
        
        Rectangle2D completeBar = new Rectangle2D.Double(translatedValue0,
                rectStart + start * rectBreadth, rectLength * p,
                rectBreadth * (end - start));
        Rectangle2D incompleteBar = new Rectangle2D.Double(translatedValue0
                + rectLength * p, rectStart + start * rectBreadth,
                rectLength * (1 - p), rectBreadth * (end - start));
                
        g2.setPaint(getCompletePaint());
        g2.fill(completeBar);
        g2.setPaint(getIncompletePaint());
        g2.fill(incompleteBar);
    }
    else if (orientation == PlotOrientation.VERTICAL) {
        rectStart = bar.getX();
        rectBreadth = bar.getWidth();
        translatedValue0 = bar.getY();
        rectLength = bar.getHeight();
        
        Rectangle2D completeBar = new Rectangle2D.Double(rectStart + start
                * rectBreadth, translatedValue0 + rectLength
                * (1 - p), rectBreadth * (end - start),
                rectLength * p);
        Rectangle2D incompleteBar = new Rectangle2D.Double(rectStart + start
                * rectBreadth, translatedValue0, rectBreadth
                * (end - start), rectLength * (1 - p));
                
        g2.setPaint(getCompletePaint());
        g2.fill(completeBar);
        g2.setPaint(getIncompletePaint());
        g2.fill(incompleteBar);
    }
}

private void updateCrosshairForLastSubinterval(CategoryItemRendererState state,
        CategoryPlot plot, GanttCategoryDataset dataset, int row, int column,
        CategoryAxis domainAxis, Rectangle2D dataArea, ValueAxis rangeAxis,
        RectangleEdge rangeAxisLocation) {
    
    int datasetIndex = plot.indexOf(dataset);
    Comparable columnKey = dataset.getColumnKey(column);
    Comparable rowKey = dataset.getRowKey(row);
    double xx = domainAxis.getCategorySeriesMiddle(columnKey,
            rowKey, dataset, getItemMargin(), dataArea,
            plot.getDomainAxisEdge());
            
    Number value1 = dataset.getEndValue(row, column, count - 1);
    if (value1 != null) {
        double translatedValue1 = rangeAxis.valueToJava2D(
                value1.doubleValue(), dataArea, rangeAxisLocation);
        updateCrosshairValues(state.getCrosshairState(),
                dataset.getRowKey(row), dataset.getColumnKey(column),
                value1.doubleValue(), datasetIndex, xx,
                translatedValue1, plot.getOrientation());
    }
}

private void collectEntityInformation(CategoryItemRendererState state,
        CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    
    if (state.getInfo() != null) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, row, column, bar);
        }
    }
}