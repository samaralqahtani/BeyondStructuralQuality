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
                                             dataset, visibleRow, row, column, rangeAxis);
    
    if (bar == null) {
        return; // bar is not visible
    }

    drawBar(g2, state, row, column, bar);
    drawErrorIndicators(g2, state, dataArea, rangeAxis, dataset, row, column, 
                       bar, plot.getRangeAxisEdge());
    drawItemLabels(g2, state, dataset, row, column, bar);
    addEntity(state, dataset, row, column, bar);
}

private Rectangle2D calculateBarDimensions(Rectangle2D dataArea,
                                          CategoryAxis domainAxis,
                                          RectangleEdge xAxisLocation,
                                          StatisticalCategoryDataset dataset,
                                          int visibleRow,
                                          int row,
                                          int column,
                                          ValueAxis rangeAxis) {
    // Calculate Y position
    double rectY = calculateBarY(domainAxis, dataArea, xAxisLocation, 
                               visibleRow, state.getBarWidth(), column);
    
    // Calculate X dimensions
    Number meanValue = dataset.getMeanValue(row, column);
    if (meanValue == null) {
        return null;
    }
    
    double[] barXValues = calculateBarXValues(meanValue.doubleValue());
    if (barXValues == null) {
        return null;
    }
    
    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    double transY1 = rangeAxis.valueToJava2D(barXValues[0], dataArea, yAxisLocation);
    double transY2 = rangeAxis.valueToJava2D(barXValues[1], dataArea, yAxisLocation);
    
    double rectX = Math.min(transY2, transY1);
    double rectWidth = Math.abs(transY2 - transY1);
    double rectHeight = state.getBarWidth();
    
    return new Rectangle2D.Double(rectX, rectY, rectWidth, rectHeight);
}

private double calculateBarY(CategoryAxis domainAxis,
                            Rectangle2D dataArea,
                            RectangleEdge xAxisLocation,
                            int visibleRow,
                            double barWidth,
                            int column) {
    double rectY = domainAxis.getCategoryStart(column, getColumnCount(),
            dataArea, xAxisLocation);

    int seriesCount = state.getVisibleSeriesCount() >= 0
            ? state.getVisibleSeriesCount() : getRowCount();
    int categoryCount = getColumnCount();
    if (seriesCount > 1) {
        double seriesGap = dataArea.getHeight() * getItemMargin()
                           / (categoryCount * (seriesCount - 1));
        rectY = rectY + visibleRow * (barWidth + seriesGap);
    }
    else {
        rectY = rectY + visibleRow * barWidth;
    }
    return rectY;
}

private double[] calculateBarXValues(double value) {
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
                                Rectangle2D bar,
                                RectangleEdge yAxisLocation) {
    Number n = dataset.getStdDevValue(row, column);
    if (n != null) {
        double meanValue = dataset.getMeanValue(row, column).doubleValue();
        double valueDelta = n.doubleValue();
        double highVal = rangeAxis.valueToJava2D(meanValue + valueDelta, 
                                                dataArea, yAxisLocation);
        double lowVal = rangeAxis.valueToJava2D(meanValue - valueDelta, 
                                               dataArea, yAxisLocation);
        double rectY = bar.getY();
        double rectHeight = bar.getHeight();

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

private void drawItemLabels(Graphics2D g2,
                           CategoryItemRendererState state,
                           StatisticalCategoryDataset dataset,
                           int row,
                           int column,
                           Rectangle2D bar) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        double value = dataset.getMeanValue(row, column).doubleValue();
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                     (value < 0.0));
    }
}

private void addEntity(CategoryItemRendererState state,
                      StatisticalCategoryDataset dataset,
                      int row,
                      int column,
                      Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}