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
    
    // Create the bar rectangle
    Rectangle2D bar = createBarRectangle(rectX, rectY, rectWidth, 
                                        barDims.height, barDims.shift, 
                                        row, getRowCount());

    // Draw the bar
    drawBar(g2, bar, row, column);
    
    // Draw outline if needed
    drawBarOutline(g2, state, bar, row, column);
    
    // Draw labels
    drawBarLabels(g2, dataset, plot, row, column, bar, transX1 > transX2);
    
    // Collect entities
    collectEntities(state, dataset, row, column, bar);
}

private BarDimensions calculateBarDimensions(CategoryItemRendererState state, int row) {
    double shift = 0.0;
    double rectHeight = 0.0;
    double widthFactor = 1.0;
    
    double seriesBarWidth = getSeriesBarWidth(row);
    if (!Double.isNaN(seriesBarWidth)) {
        widthFactor = seriesBarWidth;
    }
    rectHeight = widthFactor * state.getBarWidth();
    
    int seriesCount = getRowCount();
    if (seriesCount > 1) {
        shift = rectHeight * 0.20 / (seriesCount - 1);
    }
    
    return new BarDimensions(rectHeight, widthFactor, shift);
}

private double adjustRectY(double rectY, double widthFactor, double barWidth) {
    return rectY + (1 - widthFactor) * barWidth / 2.0;
}

private Rectangle2D createBarRectangle(double rectX, double rectY, 
                                     double rectWidth, double rectHeight, 
                                     double shift, int row, int seriesCount) {
    double adjustedY = rectY + ((seriesCount - 1 - row) * shift);
    double adjustedHeight = rectHeight - (seriesCount - 1 - row) * shift * 2;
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

private void drawBarLabels(Graphics2D g2, CategoryDataset dataset, 
                          CategoryPlot plot, int row, int column, 
                          Rectangle2D bar, boolean inverted) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, inverted);
    }
}

private void collectEntities(CategoryItemRendererState state, 
                            CategoryDataset dataset, int row, int column, 
                            Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private static class BarDimensions {
    final double height;
    final double widthFactor;
    final double shift;
    
    BarDimensions(double height, double widthFactor, double shift) {
        this.height = height;
        this.widthFactor = widthFactor;
        this.shift = shift;
    }
}