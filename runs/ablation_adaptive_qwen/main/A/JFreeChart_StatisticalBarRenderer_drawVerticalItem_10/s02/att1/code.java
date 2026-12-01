protected void drawVerticalItem(Graphics2D g2,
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
    double rectX = calculateBarX(domainAxis, column, state, visibleRow, dataArea, xAxisLocation);

    Number meanValue = dataset.getMeanValue(row, column);
    if (meanValue == null) {
        return;
    }

    BarBounds bounds = calculateBarBounds(rangeAxis, dataArea, plot, meanValue);
    if (bounds == null) {
        return;
    }

    Rectangle2D bar = new Rectangle2D.Double(rectX, bounds.rectY, 
                                           state.getBarWidth(), bounds.rectHeight);
    
    drawBar(g2, state, row, column, bar);
    drawErrorIndicators(g2, state, dataArea, plot, rangeAxis, dataset, 
                       row, column, rectX, bar.getWidth(), meanValue);
    
    drawItemLabels(g2, dataset, row, column, plot, bar);
    addItemEntities(state, dataset, row, column, bar);
}

private double calculateBarX(CategoryAxis domainAxis, int column, 
                           CategoryItemRendererState state, int visibleRow,
                           Rectangle2D dataArea, RectangleEdge xAxisLocation) {
    double rectX = domainAxis.getCategoryStart(column, getColumnCount(), dataArea, xAxisLocation);
    
    int seriesCount = state.getVisibleSeriesCount() >= 0 
            ? state.getVisibleSeriesCount() : getRowCount();
    int categoryCount = getColumnCount();
    
    if (seriesCount > 1) {
        double seriesGap = dataArea.getWidth() * getItemMargin() 
                          / (categoryCount * (seriesCount - 1));
        rectX = rectX + visibleRow * (state.getBarWidth() + seriesGap);
    } else {
        rectX = rectX + visibleRow * state.getBarWidth();
    }
    
    return rectX;
}

private BarBounds calculateBarBounds(ValueAxis rangeAxis, Rectangle2D dataArea, 
                                   CategoryPlot plot, Number meanValue) {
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
    } else if (lclip <= 0.0) { // cases 5, 6, 7 and 8
        if (value >= uclip) {
            value = uclip;
        } else {
            if (value <= lclip) {
                value = lclip;
            }
        }
    } else { // cases 9, 10, 11 and 12
        if (value <= lclip) {
            return null; // bar is not visible
        }
        base = getLowerClip();
        if (value >= uclip) {
           value = uclip;
        }
    }

    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, yAxisLocation);
    double transY2 = rangeAxis.valueToJava2D(value, dataArea, yAxisLocation);
    double rectY = Math.min(transY2, transY1);
    double rectHeight = Math.abs(transY2 - transY1);
    
    return new BarBounds(rectY, rectHeight);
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

private void drawErrorIndicators(Graphics2D g2, CategoryItemRendererState state,
                               Rectangle2D dataArea, CategoryPlot plot,
                               ValueAxis rangeAxis, StatisticalCategoryDataset dataset,
                               int row, int column, double rectX, double rectWidth,
                               Number meanValue) {
    Number stdDev = dataset.getStdDevValue(row, column);
    if (stdDev == null) {
        return;
    }

    double valueDelta = stdDev.doubleValue();
    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    
    double highVal = rangeAxis.valueToJava2D(meanValue.doubleValue() + valueDelta, 
                                           dataArea, yAxisLocation);
    double lowVal = rangeAxis.valueToJava2D(meanValue.doubleValue() - valueDelta, 
                                          dataArea, yAxisLocation);

    setIndicatorPaintAndStroke(g2, state, row, column);
    
    double centerX = rectX + rectWidth / 2.0d;
    Line2D line = new Line2D.Double(centerX, lowVal, centerX, highVal);
    g2.draw(line);
    
    line = new Line2D.Double(centerX - 5.0d, highVal, centerX + 5.0d, highVal);
    g2.draw(line);
    
    line = new Line2D.Double(centerX - 5.0d, lowVal, centerX + 5.0d, lowVal);
    g2.draw(line);
}

private void setIndicatorPaintAndStroke(Graphics2D g2, CategoryItemRendererState state,
                                      int row, int column) {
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

private void drawItemLabels(Graphics2D g2, StatisticalCategoryDataset dataset,
                           int row, int column, CategoryPlot plot, Rectangle2D bar) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        double value = ((Number) dataset.getMeanValue(row, column)).doubleValue();
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }
}

private void addItemEntities(CategoryItemRendererState state, 
                            StatisticalCategoryDataset dataset,
                            int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private static class BarBounds {
    final double rectY;
    final double rectHeight;
    
    BarBounds(double rectY, double rectHeight) {
        this.rectY = rectY;
        this.rectHeight = rectHeight;
    }
}