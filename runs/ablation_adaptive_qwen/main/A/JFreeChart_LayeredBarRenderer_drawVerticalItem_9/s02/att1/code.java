protected void drawVerticalItem(Graphics2D g2,
                                CategoryItemRendererState state,
                                Rectangle2D dataArea,
                                CategoryPlot plot,
                                CategoryAxis domainAxis,
                                ValueAxis rangeAxis,
                                CategoryDataset dataset,
                                int row,
                                int column) {

    // nothing is drawn for null values...
    Number dataValue = dataset.getValue(row, column);
    if (dataValue == null) {
        return;
    }

    Rectangle2D bar = calculateBarRectangle(g2, state, dataArea, plot, domainAxis, 
                                          rangeAxis, dataset, row, column, dataValue);
    
    if (bar == null) {
        return;
    }

    drawBar(g2, state, row, column, bar);
    
    drawBarOutline(g2, state, row, column, bar);
    
    drawItemLabels(g2, state, dataArea, plot, rangeAxis, dataset, row, column, bar);
    
    collectEntities(state, dataset, row, column, bar);
}

private Rectangle2D calculateBarRectangle(Graphics2D g2,
                                        CategoryItemRendererState state,
                                        Rectangle2D dataArea,
                                        CategoryPlot plot,
                                        CategoryAxis domainAxis,
                                        ValueAxis rangeAxis,
                                        CategoryDataset dataset,
                                        int row,
                                        int column,
                                        Number dataValue) {
    
    double rectX = calculateRectX(domainAxis, column, state, dataArea, plot);
    
    // BAR Y calculations
    double value = dataValue.doubleValue();
    double base = 0.0;
    double lclip = getLowerClip();
    double uclip = getUpperClip();

    ClipBounds clipBounds = calculateClipBounds(value, lclip, uclip);
    if (clipBounds.shouldSkip) {
        return null;
    }
    value = clipBounds.adjustedValue;
    base = clipBounds.base;

    RectangleEdge edge = plot.getRangeAxisEdge();
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transY2 = rangeAxis.valueToJava2D(value, dataArea, edge);
    double rectY = Math.min(transY2, transY1);
    double rectHeight = Math.abs(transY2 - transY1);

    double rectWidth = calculateRectWidth(state, row);
    rectX = adjustRectXForWidth(rectX, state, row, rectWidth);

    return new Rectangle2D.Double(rectX, rectY, rectWidth, rectHeight);
}

private double calculateRectX(CategoryAxis domainAxis, int column, 
                             CategoryItemRendererState state, 
                             Rectangle2D dataArea, CategoryPlot plot) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
}

private ClipBounds calculateClipBounds(double value, double lclip, double uclip) {
    ClipBounds bounds = new ClipBounds();
    
    if (uclip <= 0.0) {  // cases 1, 2, 3 and 4
        if (value >= uclip) {
            bounds.shouldSkip = true;
            return bounds;
        }
        bounds.base = uclip;
        if (value <= lclip) {
            bounds.adjustedValue = lclip;
        } else {
            bounds.adjustedValue = value;
        }
    }
    else if (lclip <= 0.0) { // cases 5, 6, 7 and 8
        bounds.adjustedValue = Math.max(lclip, Math.min(value, uclip));
        bounds.base = 0.0;
    }
    else { // cases 9, 10, 11 and 12
        if (value <= lclip) {
            bounds.shouldSkip = true;
            return bounds;
        }
        bounds.base = getLowerClip();
        bounds.adjustedValue = Math.min(value, uclip);
    }
    
    return bounds;
}

private double calculateRectWidth(CategoryItemRendererState state, int row) {
    double widthFactor = 1.0;
    double seriesBarWidth = getSeriesBarWidth(row);
    if (!Double.isNaN(seriesBarWidth)) {
        widthFactor = seriesBarWidth;
    }
    return widthFactor * state.getBarWidth();
}

private double adjustRectXForWidth(double rectX, CategoryItemRendererState state, 
                                  int row, double rectWidth) {
    int seriesCount = getRowCount();
    double widthFactor = rectWidth / state.getBarWidth();
    rectX = rectX + (1 - widthFactor) * state.getBarWidth() / 2.0;
    
    if (seriesCount > 1) {
        double shift = rectWidth * 0.20 / (seriesCount - 1);
        rectX = rectX + ((seriesCount - 1 - row) * shift);
    }
    
    return rectX;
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
}

private void drawBarOutline(Graphics2D g2, CategoryItemRendererState state,
                           int row, int column, Rectangle2D bar) {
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

private void drawItemLabels(Graphics2D g2, CategoryItemRendererState state,
                           Rectangle2D dataArea, CategoryPlot plot,
                           ValueAxis rangeAxis, CategoryDataset dataset,
                           int row, int column, Rectangle2D bar) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        RectangleEdge edge = plot.getRangeAxisEdge();
        double transX1 = rangeAxis.valueToJava2D(0.0, dataArea, edge);
        double transX2 = rangeAxis.valueToJava2D(dataset.getValue(row, column).doubleValue(), 
                                               dataArea, edge);
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                (transX1 > transX2));
    }
}

private void collectEntities(CategoryItemRendererState state, 
                             CategoryDataset dataset,
                             int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private static class ClipBounds {
    boolean shouldSkip = false;
    double adjustedValue = 0.0;
    double base = 0.0;
}