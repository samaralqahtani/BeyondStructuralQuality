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
    Rectangle2D bar = calculateBarDimensions(state, dataArea, domainAxis, xAxisLocation, visibleRow, column);
    
    // BAR X calculations
    Number meanValue = dataset.getMeanValue(row, column);
    if (meanValue == null) {
        return;
    }
    
    double value = meanValue.doubleValue();
    double base = calculateBaseValue(value);
    value = clampValueToBounds(value, base);
    
    drawBarAndOutline(g2, state, dataArea, plot, rangeAxis, row, column, bar, base, value);
    
    drawErrorIndicators(g2, state, dataArea, plot, rangeAxis, dataset, row, column, bar);
    
    drawLabelsAndEntities(g2, state, dataset, row, column, bar, value);
}

private Rectangle2D calculateBarDimensions(CategoryItemRendererState state,
                                          Rectangle2D dataArea,
                                          CategoryAxis domainAxis,
                                          RectangleEdge xAxisLocation,
                                          int visibleRow,
                                          int column) {
    double rectY = domainAxis.getCategoryStart(column, getColumnCount(), dataArea, xAxisLocation);
    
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
    
    double rectHeight = state.getBarWidth();
    return new Rectangle2D.Double(dataArea.getX(), rectY, dataArea.getWidth(), rectHeight);
}

private double calculateBaseValue(double value) {
    double lclip = getLowerClip();
    double uclip = getUpperClip();
    double base = 0.0;
    
    if (uclip <= 0.0) {
        base = uclip;
    } else if (lclip <= 0.0) {
        // base remains 0.0
    } else {
        base = getLowerClip();
    }
    
    return base;
}

private double clampValueToBounds(double value, double base) {
    double lclip = getLowerClip();
    double uclip = getUpperClip();
    
    if (uclip <= 0.0) {
        if (value >= uclip) {
            return value; // This will be handled by visibility check
        }
        if (value <= lclip) {
            value = lclip;
        }
    } else if (lclip <= 0.0) {
        if (value >= uclip) {
            value = uclip;
        } else if (value <= lclip) {
            value = lclip;
        }
    } else {
        if (value <= lclip) {
            return value; // This will be handled by visibility check
        }
        if (value >= uclip) {
            value = uclip;
        }
    }
    
    return value;
}

private void drawBarAndOutline(Graphics2D g2,
                              CategoryItemRendererState state,
                              Rectangle2D dataArea,
                              CategoryPlot plot,
                              ValueAxis rangeAxis,
                              int row,
                              int column,
                              Rectangle2D bar,
                              double base,
                              double value) {
    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, yAxisLocation);
    double transY2 = rangeAxis.valueToJava2D(value, dataArea, yAxisLocation);
    double rectX = Math.min(transY2, transY1);
    double rectWidth = Math.abs(transY2 - transY1);
    
    Rectangle2D actualBar = new Rectangle2D.Double(rectX, bar.getY(), rectWidth, bar.getHeight());
    
    Paint itemPaint = getItemPaint(row, column);
    GradientPaintTransformer t = getGradientPaintTransformer();
    if (t != null && itemPaint instanceof GradientPaint) {
        itemPaint = t.transform((GradientPaint) itemPaint, actualBar);
    }
    g2.setPaint(itemPaint);
    g2.fill(actualBar);
    
    // draw the outline...
    if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        Stroke stroke = getItemOutlineStroke(row, column);
        Paint paint = getItemOutlinePaint(row, column);
        if (stroke != null && paint != null) {
            g2.setStroke(stroke);
            g2.setPaint(paint);
            g2.draw(actualBar);
        }
    }
}

private void drawErrorIndicators(Graphics2D g2,
                                CategoryItemRendererState state,
                                Rectangle2D dataArea,
                                CategoryPlot plot,
                                ValueAxis rangeAxis,
                                StatisticalCategoryDataset dataset,
                                int row,
                                int column,
                                Rectangle2D bar) {
    Number n = dataset.getStdDevValue(row, column);
    if (n != null) {
        double valueDelta = n.doubleValue();
        Number meanValue = dataset.getMeanValue(row, column);
        RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
        
        double highVal = rangeAxis.valueToJava2D(meanValue.doubleValue() + valueDelta, 
                                               dataArea, yAxisLocation);
        double lowVal = rangeAxis.valueToJava2D(meanValue.doubleValue() - valueDelta, 
                                              dataArea, yAxisLocation);
        double centerY = bar.getY() + bar.getHeight() / 2.0d;
        double quarterHeight = bar.getHeight() * 0.25;
        
        setIndicatorPaintAndStroke(g2, row, column);
        
        Line2D line = new Line2D.Double(lowVal, centerY, highVal, centerY);
        g2.draw(line);
        
        line = new Line2D.Double(highVal, centerY - quarterHeight, 
                                highVal, centerY + quarterHeight);
        g2.draw(line);
        
        line = new Line2D.Double(lowVal, centerY - quarterHeight, 
                                lowVal, centerY + quarterHeight);
        g2.draw(line);
    }
}

private void setIndicatorPaintAndStroke(Graphics2D g2, int row, int column) {
    if (this.errorIndicatorPaint != null) {
        g2.setPaint(this.errorIndicatorPaint);
    } else {
        g2.setPaint(getItemOutlinePaint(row, column));
    }
    
    if (this.errorIndicatorStroke != null) {
        g2.setStroke(this.errorIndicatorStroke);
    } else {
        g2.setStroke(getItemOutlineStroke(row, column));
    }
}

private void drawLabelsAndEntities(Graphics2D g2,
                                  CategoryItemRendererState state,
                                  StatisticalCategoryDataset dataset,
                                  int row,
                                  int column,
                                  Rectangle2D bar,
                                  double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, state.getPlot(), generator, bar, (value < 0.0));
    }
    
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}