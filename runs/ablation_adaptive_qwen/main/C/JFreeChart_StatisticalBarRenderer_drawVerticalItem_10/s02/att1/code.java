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
    Rectangle2D bar = calculateBarBounds(domainAxis, dataArea, xAxisLocation, 
                                         state, visibleRow, column);
    
    Number meanValue = dataset.getMeanValue(row, column);
    if (meanValue == null) {
        return;
    }

    double value = meanValue.doubleValue();
    double base = calculateBaseValue(value);
    
    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, yAxisLocation);
    double transY2 = rangeAxis.valueToJava2D(value, dataArea, yAxisLocation);
    
    updateBarDimensions(bar, transY1, transY2);

    drawBar(g2, state, row, column, bar);
    drawErrorIndicators(g2, state, dataArea, rangeAxis, dataset, row, column, 
                        meanValue, bar, yAxisLocation);
    drawItemLabelIfRequired(g2, state, plot, dataset, row, column, bar, value);
    addItemEntityIfRequired(state, dataset, row, column, bar);
}

private Rectangle2D calculateBarBounds(CategoryAxis domainAxis, 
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
    }
    else {
        rectX = rectX + visibleRow * state.getBarWidth();
    }

    return new Rectangle2D.Double(rectX, 0, state.getBarWidth(), 0);
}

private double calculateBaseValue(double value) {
    double base = 0.0;
    double lclip = getLowerClip();
    double uclip = getUpperClip();

    if (uclip <= 0.0) {  // cases 1, 2, 3 and 4
        if (value >= uclip) {
            return Double.NaN; // bar is not visible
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
            return Double.NaN; // bar is not visible
        }
        base = getLowerClip();
        if (value >= uclip) {
           value = uclip;
        }
    }
    
    return base;
}

private void updateBarDimensions(Rectangle2D bar, double transY1, double transY2) {
    double rectY = Math.min(transY2, transY1);
    double rectHeight = Math.abs(transY2 - transY1);
    
    bar.setRect(bar.getX(), rectY, bar.getWidth(), rectHeight);
}

private void drawBar(Graphics2D g2, 
                     CategoryItemRendererState state,
                     int row, 
                     int column, 
                     Rectangle2D bar) {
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
                                 Rectangle2D dataArea,
                                 ValueAxis rangeAxis,
                                 StatisticalCategoryDataset dataset,
                                 int row,
                                 int column,
                                 Number meanValue,
                                 Rectangle2D bar,
                                 RectangleEdge yAxisLocation) {
    Number n = dataset.getStdDevValue(row, column);
    if (n != null) {
        double valueDelta = n.doubleValue();
        double highVal = rangeAxis.valueToJava2D(meanValue.doubleValue()
                + valueDelta, dataArea, yAxisLocation);
        double lowVal = rangeAxis.valueToJava2D(meanValue.doubleValue()
                - valueDelta, dataArea, yAxisLocation);

        if (this.errorIndicatorPaint != null) {
            g2.setPaint(this.errorIndicatorPaint);
        }
        else {
            g2.setPaint(getItemOutlinePaint(row, column));
        }
        if (this.errorIndicatorStroke != null) {
            g2.setStroke(this.errorIndicatorStroke);
        }
        else {
            g2.setStroke(getItemOutlineStroke(row, column));
        }

        double centerX = bar.getX() + bar.getWidth() / 2.0d;
        Line2D line = new Line2D.Double(centerX, lowVal, centerX, highVal);
        g2.draw(line);
        line = new Line2D.Double(centerX - 5.0d, highVal, centerX + 5.0d, highVal);
        g2.draw(line);
        line = new Line2D.Double(centerX - 5.0d, lowVal, centerX + 5.0d, lowVal);
        g2.draw(line);
    }
}

private void drawItemLabelIfRequired(Graphics2D g2,
                                     CategoryItemRendererState state,
                                     CategoryPlot plot,
                                     StatisticalCategoryDataset dataset,
                                     int row,
                                     int column,
                                     Rectangle2D bar,
                                     double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                (value < 0.0));
    }
}

private void addItemEntityIfRequired(CategoryItemRendererState state,
                                      StatisticalCategoryDataset dataset,
                                      int row,
                                      int column,
                                      Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}