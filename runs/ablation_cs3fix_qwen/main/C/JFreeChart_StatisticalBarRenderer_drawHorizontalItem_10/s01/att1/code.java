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
    Rectangle2D bar = calculateBarDimensions(dataArea, domainAxis, xAxisLocation, 
                                           state, visibleRow, column);
    
    Number meanValue = dataset.getMeanValue(row, column);
    if (meanValue == null) {
        return;
    }
    
    double value = meanValue.doubleValue();
    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    
    // Calculate clipped values for the bar
    double[] clippedValues = calculateClippedValues(value);
    double base = clippedValues[0];
    double clippedValue = clippedValues[1];
    
    // Transform to Java2D coordinates
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, yAxisLocation);
    double transY2 = rangeAxis.valueToJava2D(clippedValue, dataArea, yAxisLocation);
    
    updateBarCoordinates(bar, transY1, transY2);
    
    drawBar(g2, bar, row, column, state);
    
    // Draw error indicators if available
    drawErrorIndicators(g2, dataset, row, column, rangeAxis, dataArea, 
                      yAxisLocation, bar, meanValue);
    
    // Draw labels
    drawBarLabels(g2, dataset, row, column, plot, bar, value);
    
    // Add entity collection
    addEntityToCollection(state, dataset, row, column, bar);
}

private Rectangle2D calculateBarDimensions(Rectangle2D dataArea,
                                          CategoryAxis domainAxis,
                                          RectangleEdge xAxisLocation,
                                          CategoryItemRendererState state,
                                          int visibleRow,
                                          int column) {
    
    double rectY = domainAxis.getCategoryStart(column, getColumnCount(),
            dataArea, xAxisLocation);

    int seriesCount = state.getVisibleSeriesCount() >= 0
            ? state.getVisibleSeriesCount() : getRowCount();
    int categoryCount = getColumnCount();
    
    if (seriesCount > 1) {
        double seriesGap = dataArea.getHeight() * getItemMargin()
                           / (categoryCount * (seriesCount - 1));
        rectY = rectY + visibleRow * (state.getBarWidth() + seriesGap);
    }
    else {
        rectY = rectY + visibleRow * state.getBarWidth();
    }

    return new Rectangle2D.Double(0, rectY, 0, state.getBarWidth());
}

private double[] calculateClippedValues(double value) {
    double base = 0.0;
    double resultValue = value;
    double lclip = getLowerClip();
    double uclip = getUpperClip();

    if (uclip <= 0.0) {  // cases 1, 2, 3 and 4
        if (value >= uclip) {
            return null; // bar is not visible
        }
        base = uclip;
        if (value <= lclip) {
            resultValue = lclip;
        }
    }
    else if (lclip <= 0.0) { // cases 5, 6, 7 and 8
        if (value >= uclip) {
            resultValue = uclip;
        }
        else {
            if (value <= lclip) {
                resultValue = lclip;
            }
        }
    }
    else { // cases 9, 10, 11 and 12
        if (value <= lclip) {
            return null; // bar is not visible
        }
        base = getLowerClip();
        if (value >= uclip) {
           resultValue = uclip;
        }
    }
    
    return new double[]{base, resultValue};
}

private void updateBarCoordinates(Rectangle2D bar, double transY1, double transY2) {
    double rectX = Math.min(transY2, transY1);
    double rectWidth = Math.abs(transY2 - transY1);
    
    bar.setRect(rectX, bar.getY(), rectWidth, bar.getHeight());
}

private void drawBar(Graphics2D g2, Rectangle2D bar, int row, int column,
                     CategoryItemRendererState state) {
    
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

private void drawErrorIndicators(Graphics2D g2, StatisticalCategoryDataset dataset,
                                int row, int column, ValueAxis rangeAxis,
                                Rectangle2D dataArea, RectangleEdge yAxisLocation,
                                Rectangle2D bar, Number meanValue) {
    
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
        
        double centerY = bar.getY() + bar.getHeight() / 2.0d;
        double quarterY = bar.getY() + bar.getHeight() * 0.25;
        double threeQuarterY = bar.getY() + bar.getHeight() * 0.75;
        
        Line2D line = new Line2D.Double(lowVal, centerY, highVal, centerY);
        g2.draw(line);
        line = new Line2D.Double(highVal, quarterY, highVal, threeQuarterY);
        g2.draw(line);
        line = new Line2D.Double(lowVal, quarterY, lowVal, threeQuarterY);
        g2.draw(line);
    }
}

private void drawBarLabels(Graphics2D g2, CategoryDataset dataset,
                          int row, int column, CategoryPlot plot,
                          Rectangle2D bar, double value) {
    
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                (value < 0.0));
    }
}

private void addEntityToCollection(CategoryItemRendererState state,
                                 CategoryDataset dataset,
                                 int row, int column,
                                 Rectangle2D bar) {
    
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}