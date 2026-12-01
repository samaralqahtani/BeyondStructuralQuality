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
    
    double rectY = calculateBarY(domainAxis, dataArea, xAxisLocation, 
                                column, visibleRow, state);
    
    Number meanValue = dataset.getMeanValue(row, column);
    if (meanValue == null) {
        return;
    }
    
    double[] clippedValues = calculateClippedValues(meanValue.doubleValue());
    if (clippedValues == null) {
        return; // bar is not visible
    }
    double base = clippedValues[0];
    double value = clippedValues[1];

    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, yAxisLocation);
    double transY2 = rangeAxis.valueToJava2D(value, dataArea, yAxisLocation);
    
    Rectangle2D bar = createBarRectangle(transY1, transY2, rectY, state);
    
    drawBar(g2, bar, row, column, state);
    
    drawStandardDeviationLines(g2, dataset, row, column, meanValue.doubleValue(), 
                              rangeAxis, dataArea, yAxisLocation, bar, state);
    
    drawItemLabelIfVisible(g2, dataset, row, column, plot, bar, value);
    
    addItemEntityIfRequired(state, dataset, row, column, bar);
}

private double calculateBarY(CategoryAxis domainAxis, Rectangle2D dataArea,
                            RectangleEdge xAxisLocation, int column, 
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
    }
    else {
        rectY = rectY + visibleRow * state.getBarWidth();
    }
    return rectY;
}

private double[] calculateClippedValues(double value) {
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

private Rectangle2D createBarRectangle(double transY1, double transY2, 
                                      double rectY, CategoryItemRendererState state) {
    double rectX = Math.min(transY2, transY1);
    double rectHeight = state.getBarWidth();
    double rectWidth = Math.abs(transY2 - transY1);
    return new Rectangle2D.Double(rectX, rectY, rectWidth, rectHeight);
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

private void drawStandardDeviationLines(Graphics2D g2, StatisticalCategoryDataset dataset,
                                       int row, int column, double meanValue,
                                       ValueAxis rangeAxis, Rectangle2D dataArea,
                                       RectangleEdge yAxisLocation, Rectangle2D bar,
                                       CategoryItemRendererState state) {
    Number n = dataset.getStdDevValue(row, column);
    if (n != null) {
        double valueDelta = n.doubleValue();
        double highVal = rangeAxis.valueToJava2D(meanValue + valueDelta, 
                                                dataArea, yAxisLocation);
        double lowVal = rangeAxis.valueToJava2D(meanValue - valueDelta, 
                                               dataArea, yAxisLocation);

        setStandardDeviationPaint(g2, row, column);
        setStandardDeviationStroke(g2, row, column);
        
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

private void setStandardDeviationPaint(Graphics2D g2, int row, int column) {
    if (this.errorIndicatorPaint != null) {
        g2.setPaint(this.errorIndicatorPaint);
    }
    else {
        g2.setPaint(getItemOutlinePaint(row, column));
    }
}

private void setStandardDeviationStroke(Graphics2D g2, int row, int column) {
    if (this.errorIndicatorStroke != null) {
        g2.setStroke(this.errorIndicatorStroke);
    }
    else {
        g2.setStroke(getItemOutlineStroke(row, column));
    }
}

private void drawItemLabelIfVisible(Graphics2D g2, CategoryDataset dataset,
                                   int row, int column, CategoryPlot plot,
                                   Rectangle2D bar, double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                (value < 0.0));
    }
}

private void addItemEntityIfRequired(CategoryItemRendererState state,
                                    CategoryDataset dataset,
                                    int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}