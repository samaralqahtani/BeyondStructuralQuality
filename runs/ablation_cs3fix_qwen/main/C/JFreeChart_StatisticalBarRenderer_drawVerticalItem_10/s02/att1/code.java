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
    Rectangle2D bar = calculateBarRectangle(domainAxis, dataArea, xAxisLocation, 
                                          state, visibleRow, column);
    
    if (bar == null) {
        return;
    }

    // Draw the bar
    drawBar(g2, state, row, column, bar);

    // Draw error indicators
    drawErrorIndicators(g2, state, rangeAxis, dataArea, dataset, row, column, bar);

    // Draw labels
    drawItemLabels(g2, dataset, row, column, plot, bar);

    // Add entity
    addEntity(state, dataset, row, column, bar);
}

private Rectangle2D calculateBarRectangle(CategoryAxis domainAxis,
                                         Rectangle2D dataArea,
                                         RectangleEdge xAxisLocation,
                                         CategoryItemRendererState state,
                                         int visibleRow,
                                         int column) {
    
    double rectX = calculateRectX(domainAxis, dataArea, xAxisLocation, 
                                 state, visibleRow, column);
    
    Number meanValue = dataset.getMeanValue(row, column);
    if (meanValue == null) {
        return null;
    }

    double value = meanValue.doubleValue();
    double base = 0.0;
    double lclip = getLowerClip();
    double uclip = getUpperClip();

    // Clip value based on upper and lower bounds
    ValueBounds bounds = calculateValueBounds(value, base, lclip, uclip);
    if (bounds.isInvisible()) {
        return null;
    }
    value = bounds.getValue();
    base = bounds.getBase();

    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, yAxisLocation);
    double transY2 = rangeAxis.valueToJava2D(value, dataArea, yAxisLocation);
    double rectY = Math.min(transY2, transY1);
    double rectWidth = state.getBarWidth();
    double rectHeight = Math.abs(transY2 - transY1);

    return new Rectangle2D.Double(rectX, rectY, rectWidth, rectHeight);
}

private double calculateRectX(CategoryAxis domainAxis,
                             Rectangle2D dataArea,
                             RectangleEdge xAxisLocation,
                             CategoryItemRendererState state,
                             int visibleRow,
                             int column) {
    
    double rectX = domainAxis.getCategoryStart(column, getColumnCount(),
            dataArea, xAxisLocation);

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

private ValueBounds calculateValueBounds(double value, double base, 
                                        double lclip, double uclip) {
    
    boolean invisible = false;
    
    if (uclip <= 0.0) {  // cases 1, 2, 3 and 4
        if (value >= uclip) {
            invisible = true; // bar is not visible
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
            invisible = true; // bar is not visible
        }
        base = getLowerClip();
        if (value >= uclip) {
           value = uclip;
        }
    }
    
    return new ValueBounds(value, base, invisible);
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

private void drawErrorIndicators(Graphics2D g2,
                                CategoryItemRendererState state,
                                ValueAxis rangeAxis,
                                Rectangle2D dataArea,
                                StatisticalCategoryDataset dataset,
                                int row,
                                int column,
                                Rectangle2D bar) {
    
    Number n = dataset.getStdDevValue(row, column);
    if (n != null) {
        double meanValue = dataset.getMeanValue(row, column).doubleValue();
        double valueDelta = n.doubleValue();
        RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
        
        double highVal = rangeAxis.valueToJava2D(meanValue + valueDelta, 
                                               dataArea, yAxisLocation);
        double lowVal = rangeAxis.valueToJava2D(meanValue - valueDelta, 
                                              dataArea, yAxisLocation);
        double rectX = bar.getX();
        double rectWidth = bar.getWidth();

        // Set paint and stroke for error indicators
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

        // Draw error bars
        Line2D line = new Line2D.Double(rectX + rectWidth / 2.0d, lowVal,
                                       rectX + rectWidth / 2.0d, highVal);
        g2.draw(line);
        
        line = new Line2D.Double(rectX + rectWidth / 2.0d - 5.0d, highVal,
                                rectX + rectWidth / 2.0d + 5.0d, highVal);
        g2.draw(line);
        
        line = new Line2D.Double(rectX + rectWidth / 2.0d - 5.0d, lowVal,
                                rectX + rectWidth / 2.0d + 5.0d, lowVal);
        g2.draw(line);
    }
}

private void drawItemLabels(Graphics2D g2,
                           CategoryDataset dataset,
                           int row,
                           int column,
                           CategoryPlot plot,
                           Rectangle2D bar) {
    
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        Number meanValue = dataset.getMeanValue(row, column);
        boolean negative = (meanValue != null && meanValue.doubleValue() < 0.0);
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, negative);
    }
}

private void addEntity(CategoryItemRendererState state,
                      CategoryDataset dataset,
                      int row,
                      int column,
                      Rectangle2D bar) {
    
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private static class ValueBounds {
    private final double value;
    private final double base;
    private final boolean invisible;
    
    public ValueBounds(double value, double base, boolean invisible) {
        this.value = value;
        this.base = base;
        this.invisible = invisible;
    }
    
    public double getValue() { return value; }
    public double getBase() { return base; }
    public boolean isInvisible() { return invisible; }
}