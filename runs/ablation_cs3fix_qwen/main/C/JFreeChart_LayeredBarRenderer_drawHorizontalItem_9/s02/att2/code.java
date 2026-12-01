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
    
    if (!isVisibleBar(value, base, lclip, uclip)) {
        return; // bar is not visible
    }
    
    // Adjust value and base based on clipping bounds
    adjustValueAndBaseForClipping(value, base, lclip, uclip);

    RectangleEdge edge = plot.getRangeAxisEdge();
    double transX1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transX2 = rangeAxis.valueToJava2D(value, dataArea, edge);
    double rectX = Math.min(transX1, transX2);
    double rectWidth = Math.abs(transX2 - transX1);

    // Y
    double rectY = domainAxis.getCategoryMiddle(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;

    int seriesCount = getRowCount();

    // Calculate bar dimensions
    BarDimension barDim = calculateBarDimensions(state, row, seriesCount, rectY, rectWidth);

    Rectangle2D bar = new Rectangle2D.Double(rectX, barDim.y, barDim.width, barDim.height);

    // Draw the bar
    drawBar(g2, bar, row, column);

    // Draw the outline
    drawBarOutline(g2, state, bar, row, column);

    // Draw item labels
    drawItemLabels(g2, dataset, plot, row, column, bar, transX1, transX2);

    // Collect entity information
    collectEntityInformation(state, dataset, row, column, bar);
}

private boolean isVisibleBar(double value, double base, double lclip, double uclip) {
    if (uclip <= 0.0) {  // cases 1, 2, 3 and 4
        return value < uclip;
    } else if (lclip <= 0.0) { // cases 5, 6, 7 and 8
        return true; // Always visible in this range
    } else { // cases 9, 10, 11 and 12
        return value > lclip;
    }
}

private void adjustValueAndBaseForClipping(double value, double base, double lclip, double uclip) {
    if (uclip <= 0.0) {  // cases 1, 2, 3 and 4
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
        base = lclip;
        if (value >= uclip) {
            value = uclip;
        }
    }
}

private BarDimension calculateBarDimensions(CategoryItemRendererState state, 
                                          int row, 
                                          int seriesCount, 
                                          double rectY, 
                                          double rectWidth) {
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
    
    double y = rectY + ((seriesCount - 1 - row) * shift);
    double height = rectHeight - (seriesCount - 1 - row) * shift * 2;
    
    return new BarDimension(y, rectWidth, height);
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

private void drawItemLabels(Graphics2D g2, CategoryDataset dataset, CategoryPlot plot,
                           int row, int column, Rectangle2D bar, 
                           double transX1, double transX2) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                (transX1 > transX2));
    }
}

private void collectEntityInformation(CategoryItemRendererState state, 
                                     CategoryDataset dataset, 
                                     int row, int column, 
                                     Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

// Helper class to encapsulate bar dimension calculations
private static class BarDimension {
    final double y;
    final double width;
    final double height;
    
    BarDimension(double y, double width, double height) {
        this.y = y;
        this.width = width;
        this.height = height;
    }
}