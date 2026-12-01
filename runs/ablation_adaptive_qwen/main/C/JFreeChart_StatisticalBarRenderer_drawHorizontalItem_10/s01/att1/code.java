protected void drawHorizontalItem(Graphics2D g2,
                                  CategoryItemRendererState state,
                                  Rectangle2D dataArea,
                                  CategoryPlot plot,
                                  CategoryAxis domainAxis,
                                  ValueAxis rangeAxis,
                                  StatisticalCategoryDataset dataset,
                                  int visibleRow,
                                  int row,
                                  int column) {

    RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
    Rectangle2D bar = calculateBarDimensions(dataset, row, column, visibleRow, 
                                             dataArea, domainAxis, rangeAxis, 
                                             xAxisLocation, state);
    
    if (bar == null) {
        return; // bar is not visible
    }

    drawBar(g2, state, row, column, bar);
    drawErrorIndicators(g2, state, dataArea, plot, rangeAxis, dataset, 
                       row, column, bar);
    drawItemLabels(g2, state, dataArea, plot, dataset, row, column, bar);
    addItemEntities(state, dataset, row, column, bar);
}

private Rectangle2D calculateBarDimensions(StatisticalCategoryDataset dataset,
                                         int row, int column, int visibleRow,
                                         Rectangle2D dataArea,
                                         CategoryAxis domainAxis,
                                         ValueAxis rangeAxis,
                                         RectangleEdge xAxisLocation,
                                         CategoryItemRendererState state) {
    
    double rectY = calculateBarY(domainAxis, dataArea, column, xAxisLocation, 
                                 visibleRow, state);
    
    double[] clippedValues = calculateClippedValues(dataset, row, column);
    if (clippedValues == null) {
        return null; // bar is not visible
    }
    
    double base = clippedValues[0];
    double value = clippedValues[1];
    
    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, yAxisLocation);
    double transY2 = rangeAxis.valueToJava2D(value, dataArea, yAxisLocation);
    double rectX = Math.min(transY2, transY1);
    double rectHeight = state.getBarWidth();
    double rectWidth = Math.abs(transY2 - transY1);

    return new Rectangle2D.Double(rectX, rectY, rectWidth, rectHeight);
}

private double calculateBarY(CategoryAxis domainAxis, Rectangle2D dataArea,
                           int column, RectangleEdge xAxisLocation,
                           int visibleRow, CategoryItemRendererState state) {
    
    double rectY = domainAxis.getCategoryStart(column, getColumnCount(),
            dataArea, xAxisLocation);

    int seriesCount = state.getVisibleSeriesCount() >= 0
            ? state.getVisibleSeriesCount() : getRowCount();
    int categoryCount = getColumnCount();
    
    if (seriesCount > 1) {
        double seriesGap = dataArea.getHeight() * getItemMargin()
                           / (categoryCount * (seriesCount - 1));
        rectY = rectY + visibleRow * (state.getBarWidth() + seriesGap);
    } else {
        rectY = rectY + visibleRow * state.getBarWidth();
    }
    
    return rectY;
}

private double[] calculateClippedValues(StatisticalCategoryDataset dataset,
                                      int row, int column) {
    
    Number meanValue = dataset.getMeanValue(row, column);
    if (meanValue == null) {
        return null;
    }
    
    double value = meanValue.doubleValue();
    double base = 0.0;
    double lclip = getLowerClip();
    double uclip = getUpperClip();

    if (uclip <= 0.0) {  // cases 1, 2, 3 and 4
        if (value >= uclip) {
            return null; // bar is not visible
        }
        base = uclip;
        if (value <= lclip) {
            value = lclip;
        }
    }
    else if (lclip <= 0.0) { // cases 5, 6, 7 and 8
        if (value >= uclip) {
            value = uclip;
        }
        else {
            if (value <= lclip) {
                value = lclip;
            }
        }
    }
    else { // cases 9, 10, 11 and 12
        if (value <= lclip) {
            return null; // bar is not visible
        }
        base = getLowerClip();
        if (value >= uclip) {
           value = uclip;
        }
    }
    
    return new double[]{base, value};
}

private void drawBar(Graphics2D g2, CategoryItemRendererState state,
                     int row, int column, Rectangle2D bar) {
    
    Paint itemPaint = getItemPaint(row, column);
    GradientPaintTransformer t = getGradientPaintTransformer();
    if (t != null && itemPaint instanceof GradientPaint) {
        itemPaint = t.transform((GradientPaint) itemPaint, bar);
    }
    g2.setPaint(itemPaint);
    g2.fill(bar);

    // draw the outline...
    if (isDrawBarOutline()
            && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        Stroke stroke = getItemOutlineStroke(row, column);
        Paint paint = getItemOutlinePaint(row, column);
        if (stroke != null && paint != null) {
            g2.setStroke(stroke);
            g2.setPaint(paint);
            g2.draw(bar);
        }
    }
}

private void drawErrorIndicators(Graphics2D g2, CategoryItemRendererState state,
                                Rectangle2D dataArea, CategoryPlot plot,
                                ValueAxis rangeAxis,
                                StatisticalCategoryDataset dataset,
                                int row, int column, Rectangle2D bar) {
    
    Number n = dataset.getStdDevValue(row, column);
    if (n != null) {
        RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
        Number meanValue = dataset.getMeanValue(row, column);
        double valueDelta = n.doubleValue();
        double highVal = rangeAxis.valueToJava2D(meanValue.doubleValue()
                + valueDelta, dataArea, yAxisLocation);
        double lowVal = rangeAxis.valueToJava2D(meanValue.doubleValue()
                - valueDelta, dataArea, yAxisLocation);

        Paint paint = this.errorIndicatorPaint != null ? 
                      this.errorIndicatorPaint : getItemOutlinePaint(row, column);
        Stroke stroke = this.errorIndicatorStroke != null ? 
                        this.errorIndicatorStroke : getItemOutlineStroke(row, column);
        
        g2.setPaint(paint);
        g2.setStroke(stroke);
        
        double rectY = bar.getY();
        double rectHeight = bar.getHeight();
        
        Line2D line = new Line2D.Double(lowVal, rectY + rectHeight / 2.0d,
                                       highVal, rectY + rectHeight / 2.0d);
        g2.draw(line);
        line = new Line2D.Double(highVal, rectY + rectHeight * 0.25,
                                highVal, rectY + rectHeight * 0.75);
        g2.draw(line);
        line = new Line2D.Double(lowVal, rectY + rectHeight * 0.25,
                                lowVal, rectY + rectHeight * 0.75);
        g2.draw(line);
    }
}

private void drawItemLabels(Graphics2D g2, CategoryItemRendererState state,
                           Rectangle2D dataArea, CategoryPlot plot,
                           StatisticalCategoryDataset dataset,
                           int row, int column, Rectangle2D bar) {
    
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    Number meanValue = dataset.getMeanValue(row, column);
    if (generator != null && isItemLabelVisible(row, column) && meanValue != null) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                (meanValue.doubleValue() < 0.0));
    }
}

private void addItemEntities(CategoryItemRendererState state,
                            CategoryDataset dataset,
                            int row, int column, Rectangle2D bar) {
    
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}