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

    RectangleEdge edge = plot.getRangeAxisEdge();
    double transX1 = rangeAxis.valueToJava2D(bounds.base, dataArea, edge);
    double transX2 = rangeAxis.valueToJava2D(bounds.value, dataArea, edge);
    double rectX = Math.min(transX1, transX2);
    double rectWidth = Math.abs(transX2 - transX1);

    // Y
    double rectY = domainAxis.getCategoryMiddle(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;

    BarDimensions barDims = calculateBarDimensions(rectY, row);
    Rectangle2D bar = new Rectangle2D.Double(rectX, barDims.y, rectWidth, barDims.height);

    drawBar(g2, bar, row, column);
    
    if (shouldDrawBarOutline(state)) {
        drawBarOutline(g2, bar, row, column);
    }

    drawItemLabelIfVisible(g2, dataset, row, column, plot, bar, transX1 > transX2);

    // collect entity and tool tip information...
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private ValueBounds calculateValueBounds(double value) {
    double base = 0.0;
    double lclip = getLowerClip();
    double uclip = getUpperClip();
    
    if (uclip <= 0.0) {  // cases 1, 2, 3 and 4
        if (value >= uclip) {
            return ValueBounds.SKIP; // bar is not visible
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
            return ValueBounds.SKIP; // bar is not visible
        }
        base = lclip;
        if (value >= uclip) {
            value = uclip;
        }
    }
    
    return new ValueBounds(base, value);
}

private BarDimensions calculateBarDimensions(double rectY, int row) {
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
    
    double finalY = rectY + ((seriesCount - 1 - row) * shift);
    double finalHeight = rectHeight - (seriesCount - 1 - row) * shift * 2;
    
    return new BarDimensions(finalY, finalHeight);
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

private boolean shouldDrawBarOutline(CategoryItemRendererState state) {
    return isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD;
}

private void drawBarOutline(Graphics2D g2, Rectangle2D bar, int row, int column) {
    Stroke stroke = getItemOutlineStroke(row, column);
    Paint paint = getItemOutlinePaint(row, column);
    if (stroke != null && paint != null) {
        g2.setStroke(stroke);
        g2.setPaint(paint);
        g2.draw(bar);
    }
}

private void drawItemLabelIfVisible(Graphics2D g2, CategoryDataset dataset, 
                                   int row, int column, CategoryPlot plot, 
                                   Rectangle2D bar, boolean inverted) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, inverted);
    }
}

private static class ValueBounds {
    static final ValueBounds SKIP = new ValueBounds(true, 0, 0);
    
    final boolean skip;
    final double base;
    final double value;
    
    ValueBounds(boolean skip, double base, double value) {
        this.skip = skip;
        this.base = base;
        this.value = value;
    }
    
    ValueBounds(double base, double value) {
        this(false, base, value);
    }
    
    boolean shouldSkip() {
        return skip;
    }
}

private static class BarDimensions {
    final double y;
    final double height;
    
    BarDimensions(double y, double height) {
        this.y = y;
        this.height = height;
    }
}