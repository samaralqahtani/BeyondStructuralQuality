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

    double value = dataValue.doubleValue();
    double base = 0.0;
    double lclip = getLowerClip();
    double uclip = getUpperClip();
    
    // Handle clipping based on value ranges
    if (uclip <= 0.0) {  // cases 1, 2, 3 and 4
        if (value >= uclip) {
            return; // bar is not visible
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
            return; // bar is not visible
        }
        base = lclip;
        if (value >= uclip) {
            value = uclip;
        }
    }

    // Calculate rectangle coordinates
    RectangleEdge edge = plot.getRangeAxisEdge();
    double transX1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transX2 = rangeAxis.valueToJava2D(value, dataArea, edge);
    double rectX = Math.min(transX1, transX2);
    double rectWidth = Math.abs(transX2 - transX1);
    double rectY = domainAxis.getCategoryMiddle(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;

    // Calculate bar dimensions
    BarDimensions barDims = calculateBarDimensions(state, row);
    rectY = adjustRectY(rectY, barDims.widthFactor, state.getBarWidth());

    // Create and draw the bar
    Rectangle2D bar = createBarRectangle(rectX, rectY, rectWidth, barDims, row);
    drawBar(g2, bar, row, column);
    
    // Draw outline if needed
    drawBarOutline(g2, state, bar, row, column);
    
    // Draw label if needed
    drawBarLabel(g2, dataset, plot, row, column, generator, bar, transX1, transX2);
    
    // Collect entity information
    collectEntityInformation(state, dataset, row, column, bar);
}

private BarDimensions calculateBarDimensions(CategoryItemRendererState state, int row) {
    int seriesCount = getRowCount();
    double shift = 0.0;
    double widthFactor = 1.0;
    
    double seriesBarWidth = getSeriesBarWidth(row);
    if (!Double.isNaN(seriesBarWidth)) {
        widthFactor = seriesBarWidth;
    }
    
    double rectHeight = widthFactor * state.getBarWidth();
    
    if (seriesCount > 1) {
        shift = rectHeight * 0.20 / (seriesCount - 1);
    }
    
    return new BarDimensions(rectHeight, widthFactor, shift, seriesCount);
}

private double adjustRectY(double rectY, double widthFactor, double barWidth) {
    return rectY + (1 - widthFactor) * barWidth / 2.0;
}

private Rectangle2D createBarRectangle(double rectX, double rectY, 
                                     double rectWidth, BarDimensions dims, int row) {
    double adjustedY = rectY + ((dims.seriesCount - 1 - row) * dims.shift);
    double adjustedHeight = dims.rectHeight - (dims.seriesCount - 1 - row) * dims.shift * 2;
    return new Rectangle2D.Double(rectX, adjustedY, rectWidth, adjustedHeight);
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

private void drawBarOutline(Graphics2D g2, CategoryItemRendererState state, 
                           Rectangle2D bar, int row, int column) {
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

private void drawBarLabel(Graphics2D g2, CategoryDataset dataset, CategoryPlot plot,
                         int row, int column, CategoryItemLabelGenerator generator,
                         Rectangle2D bar, double transX1, double transX2) {
    CategoryItemLabelGenerator gen = getItemLabelGenerator(row, column);
    if (gen != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, gen, bar, (transX1 > transX2));
    }
}

private void collectEntityInformation(CategoryItemRendererState state,
                                    CategoryDataset dataset, int row, int column,
                                    Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

// Helper class to encapsulate bar dimension calculations
private static class BarDimensions {
    final double rectHeight;
    final double widthFactor;
    final double shift;
    final int seriesCount;
    
    BarDimensions(double rectHeight, double widthFactor, double shift, int seriesCount) {
        this.rectHeight = rectHeight;
        this.widthFactor = widthFactor;
        this.shift = shift;
        this.seriesCount = seriesCount;
    }
}