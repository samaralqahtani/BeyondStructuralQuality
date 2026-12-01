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
    double rectX = calculateBarX(domainAxis, column, dataArea, xAxisLocation, 
                               state.getVisibleSeriesCount(), state.getBarWidth(), visibleRow);
    
    Number meanValue = dataset.getMeanValue(row, column);
    if (meanValue == null) {
        return;
    }

    double value = meanValue.doubleValue();
    double base = 0.0;
    double lclip = getLowerClip();
    double uclip = getUpperClip();

    // Handle clipping based on value ranges
    ValueBounds bounds = calculateValueBounds(value, base, lclip, uclip);
    if (!bounds.visible) {
        return;
    }
    value = bounds.adjustedValue;
    base = bounds.adjustedBase;

    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, yAxisLocation);
    double transY2 = rangeAxis.valueToJava2D(value, dataArea, yAxisLocation);
    double rectY = Math.min(transY2, transY1);

    double rectWidth = state.getBarWidth();
    double rectHeight = Math.abs(transY2 - transY1);

    Rectangle2D bar = new Rectangle2D.Double(rectX, rectY, rectWidth, rectHeight);
    drawBar(g2, bar, row, column, state);
    
    // Draw standard deviation lines
    drawErrorIndicators(g2, dataset, row, column, rangeAxis, dataArea, 
                       yAxisLocation, rectX, rectWidth, rectY, rectHeight);
    
    // Draw labels
    drawLabelsAndEntities(g2, dataset, row, column, plot, bar, value, state);
}

private double calculateBarX(CategoryAxis domainAxis, int column, 
                            Rectangle2D dataArea, RectangleEdge xAxisLocation,
                            int visibleSeriesCount, double barWidth, int visibleRow) {
    double rectX = domainAxis.getCategoryStart(column, getColumnCount(), dataArea, xAxisLocation);
    
    int seriesCount = visibleSeriesCount >= 0 ? visibleSeriesCount : getRowCount();
    int categoryCount = getColumnCount();
    
    if (seriesCount > 1) {
        double seriesGap = dataArea.getWidth() * getItemMargin() / (categoryCount * (seriesCount - 1));
        rectX = rectX + visibleRow * (barWidth + seriesGap);
    } else {
        rectX = rectX + visibleRow * barWidth;
    }
    
    return rectX;
}

private static class ValueBounds {
    final boolean visible;
    final double adjustedValue;
    final double adjustedBase;
    
    ValueBounds(boolean visible, double adjustedValue, double adjustedBase) {
        this.visible = visible;
        this.adjustedValue = adjustedValue;
        this.adjustedBase = adjustedBase;
    }
}

private ValueBounds calculateValueBounds(double value, double base, 
                                        double lclip, double uclip) {
    if (uclip <= 0.0) {
        if (value >= uclip) {
            return new ValueBounds(false, 0.0, 0.0);
        }
        base = uclip;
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
            return new ValueBounds(false, 0.0, 0.0);
        }
        base = lclip;
        if (value >= uclip) {
            value = uclip;
        }
    }
    
    return new ValueBounds(true, value, base);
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
    
    // Draw outline if needed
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

private void drawErrorIndicators(Graphics2D g2, StatisticalCategoryDataset dataset,
                                int row, int column, ValueAxis rangeAxis,
                                Rectangle2D dataArea, RectangleEdge yAxisLocation,
                                double rectX, double rectWidth, 
                                double rectY, double rectHeight) {
    Number n = dataset.getStdDevValue(row, column);
    if (n == null) {
        return;
    }
    
    double valueDelta = n.doubleValue();
    double meanValue = dataset.getMeanValue(row, column).doubleValue();
    double highVal = rangeAxis.valueToJava2D(meanValue + valueDelta, dataArea, yAxisLocation);
    double lowVal = rangeAxis.valueToJava2D(meanValue - valueDelta, dataArea, yAxisLocation);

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

    // Draw the three lines: center line and two end caps
    double centerX = rectX + rectWidth / 2.0d;
    double capWidth = 5.0d;
    
    Line2D centerLine = new Line2D.Double(centerX, lowVal, centerX, highVal);
    g2.draw(centerLine);
    
    Line2D upperCap = new Line2D.Double(centerX - capWidth, highVal, 
                                       centerX + capWidth, highVal);
    g2.draw(upperCap);
    
    Line2D lowerCap = new Line2D.Double(centerX - capWidth, lowVal, 
                                       centerX + capWidth, lowVal);
    g2.draw(lowerCap);
}

private void drawLabelsAndEntities(Graphics2D g2, CategoryDataset dataset,
                                  int row, int column, CategoryPlot plot,
                                  Rectangle2D bar, double value,
                                  CategoryItemRendererState state) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}