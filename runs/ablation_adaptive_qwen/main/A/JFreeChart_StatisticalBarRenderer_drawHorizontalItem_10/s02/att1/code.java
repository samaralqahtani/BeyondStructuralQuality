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

    double rectY = calculateRectY(domainAxis, dataArea, plot, visibleRow, state);
    
    Number meanValue = dataset.getMeanValue(row, column);
    if (meanValue == null) {
        return;
    }
    
    ValueBounds bounds = calculateValueBounds(meanValue.doubleValue());
    if (!bounds.isVisible()) {
        return;
    }

    RectangleEdge yAxisLocation = plot.getRangeAxisEdge();
    double transY1 = rangeAxis.valueToJava2D(bounds.base, dataArea, yAxisLocation);
    double transY2 = rangeAxis.valueToJava2D(bounds.value, dataArea, yAxisLocation);
    
    double rectX = Math.min(transY2, transY1);
    double rectHeight = state.getBarWidth();
    double rectWidth = Math.abs(transY2 - transY1);

    Rectangle2D bar = new Rectangle2D.Double(rectX, rectY, rectWidth, rectHeight);
    
    drawBar(g2, bar, row, column, state);
    drawErrorIndicators(g2, dataset, row, column, meanValue, rangeAxis, dataArea, 
                       yAxisLocation, rectY, rectHeight);
    drawItemLabels(g2, dataset, row, column, plot, bar, bounds.value);
    addItemEntities(state, dataset, row, column, bar);
}

private double calculateRectY(CategoryAxis domainAxis, Rectangle2D dataArea, 
                             CategoryPlot plot, int visibleRow, 
                             CategoryItemRendererState state) {
    RectangleEdge xAxisLocation = plot.getDomainAxisEdge();
    double rectY = domainAxis.getCategoryStart(visibleRow, getColumnCount(), 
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

private ValueBounds calculateValueBounds(double value) {
    double base = 0.0;
    double lclip = getLowerClip();
    double uclip = getUpperClip();

    if (uclip <= 0.0) {
        if (value >= uclip) {
            return new ValueBounds(false, 0, 0); // not visible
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
            return new ValueBounds(false, 0, 0); // not visible
        }
        base = getLowerClip();
        if (value >= uclip) {
            value = uclip;
        }
    }
    
    return new ValueBounds(true, base, value);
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
                                int row, int column, Number meanValue, 
                                ValueAxis rangeAxis, Rectangle2D dataArea, 
                                RectangleEdge yAxisLocation, 
                                double rectY, double rectHeight) {
    Number n = dataset.getStdDevValue(row, column);
    if (n != null) {
        double valueDelta = n.doubleValue();
        double highVal = rangeAxis.valueToJava2D(meanValue.doubleValue() + valueDelta, 
                                                dataArea, yAxisLocation);
        double lowVal = rangeAxis.valueToJava2D(meanValue.doubleValue() - valueDelta, 
                                               dataArea, yAxisLocation);

        setIndicatorPaintAndStroke(g2, row, column);
        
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

private void drawItemLabels(Graphics2D g2, StatisticalCategoryDataset dataset, 
                           int row, int column, CategoryPlot plot, 
                           Rectangle2D bar, double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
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

private static class ValueBounds {
    final boolean visible;
    final double base;
    final double value;
    
    ValueBounds(boolean visible, double base, double value) {
        this.visible = visible;
        this.base = base;
        this.value = value;
    }
    
    boolean isVisible() {
        return visible;
    }
}