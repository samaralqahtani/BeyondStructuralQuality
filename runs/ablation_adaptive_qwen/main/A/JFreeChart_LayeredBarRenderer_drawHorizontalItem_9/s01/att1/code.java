protected void drawHorizontalItem(Graphics2D g2,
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

    ValueBounds bounds = calculateValueBounds(dataValue.doubleValue());
    if (bounds.shouldSkip()) {
        return;
    }

    RectangleDimensions dimensions = calculateRectangleDimensions(
        dataArea, plot, domainAxis, rangeAxis, state, row, column, bounds);
    
    Rectangle2D bar = new Rectangle2D.Double(
        dimensions.x, dimensions.y, dimensions.width, dimensions.height);

    drawBar(g2, bar, row, column);
    
    drawBarOutline(g2, bar, row, column, state);
    
    drawItemLabels(g2, dataset, row, column, plot, bar, bounds.transX1, bounds.transX2);
    
    collectEntities(state, dataset, row, column, bar);
}

private ValueBounds calculateValueBounds(double value) {
    double base = 0.0;
    double lclip = getLowerClip();
    double uclip = getUpperClip();
    double originalValue = value;
    
    if (uclip <= 0.0) {  // cases 1, 2, 3 and 4
        if (value >= uclip) {
            return ValueBounds.skip(); // bar is not visible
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
        else if (value <= lclip) {
            value = lclip;
        }
    }
    else { // cases 9, 10, 11 and 12
        if (value <= lclip) {
            return ValueBounds.skip(); // bar is not visible
        }
        base = lclip;
        if (value >= uclip) {
            value = uclip;
        }
    }
    
    return new ValueBounds(base, value, originalValue);
}

private RectangleDimensions calculateRectangleDimensions(
        Rectangle2D dataArea, 
        CategoryPlot plot, 
        CategoryAxis domainAxis, 
        ValueAxis rangeAxis, 
        CategoryItemRendererState state, 
        int row, 
        int column, 
        ValueBounds bounds) {
    
    RectangleEdge edge = plot.getRangeAxisEdge();
    bounds.transX1 = rangeAxis.valueToJava2D(bounds.base, dataArea, edge);
    bounds.transX2 = rangeAxis.valueToJava2D(bounds.value, dataArea, edge);
    
    double rectX = Math.min(bounds.transX1, bounds.transX2);
    double rectWidth = Math.abs(bounds.transX2 - bounds.transX1);
    
    double rectY = domainAxis.getCategoryMiddle(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;

    int seriesCount = getRowCount();
    double shift = 0.0;
    double rectHeight = 0.0;
    double widthFactor = 1.0;
    
    double seriesBarWidth = getSeriesBarWidth(row);
    if (!Double.isNaN(seriesBarWidth)) {
        widthFactor = seriesBarWidth;
    }
    
    rectHeight = widthFactor * state.getBarWidth();
    rectY = rectY + (1 - widthFactor) * state.getBarWidth() / 2.0;
    
    if (seriesCount > 1) {
        shift = rectHeight * 0.20 / (seriesCount - 1);
    }

    double finalRectY = rectY + ((seriesCount - 1 - row) * shift);
    double finalRectHeight = rectHeight - (seriesCount - 1 - row) * shift * 2;
    
    return new RectangleDimensions(rectX, finalRectY, rectWidth, finalRectHeight);
}

private void drawBar(Graphics2D g2, Rectangle2D bar, int row, int column) {
    Paint itemPaint = getItemPaint(row, column);
    GradientPaintTransformer t = getGradientPaintTransformer();
    if (t != null && itemPaint instanceof GradientPaint) {
        itemPaint = t.transform((GradientPaint) itemPaint, bar);
    }
    g2.setPaint(itemPaint);
    g2.fill(bar);
}

private void drawBarOutline(Graphics2D g2, Rectangle2D bar, int row, int column, 
                           CategoryItemRendererState state) {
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

private void drawItemLabels(Graphics2D g2, CategoryDataset dataset, int row, int column,
                           CategoryPlot plot, Rectangle2D bar, double transX1, double transX2) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (transX1 > transX2));
    }
}

private void collectEntities(CategoryItemRendererState state, CategoryDataset dataset, 
                            int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private static class ValueBounds {
    double base;
    double value;
    double originalValue;
    double transX1;
    double transX2;
    
    ValueBounds(double base, double value, double originalValue) {
        this.base = base;
        this.value = value;
        this.originalValue = originalValue;
    }
    
    static ValueBounds skip() {
        return new ValueBounds(0, 0, 0) {
            @Override
            boolean shouldSkip() { return true; }
        };
    }
    
    boolean shouldSkip() { return false; }
}

private static class RectangleDimensions {
    final double x;
    final double y;
    final double width;
    final double height;
    
    RectangleDimensions(double x, double y, double width, double height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }
}