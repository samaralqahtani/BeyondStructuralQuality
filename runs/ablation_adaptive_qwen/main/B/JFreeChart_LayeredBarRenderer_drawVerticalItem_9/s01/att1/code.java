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

    // Calculate bar X position
    double rectX = calculateBarX(domainAxis, column, dataArea, state);
    
    // Calculate bar Y position and dimensions
    BarYCalculationResult yResult = calculateBarY(dataValue, rangeAxis, dataArea, plot, state);
    if (!yResult.visible) {
        return;
    }

    // Calculate bar width and shift
    BarWidthCalculationResult widthResult = calculateBarWidthAndShift(row, state);
    
    Rectangle2D bar = new Rectangle2D.Double(
        rectX + ((getRowCount() - 1 - row) * widthResult.shift),
        yResult.rectY,
        widthResult.rectWidth - (getRowCount() - 1 - row) * widthResult.shift * 2,
        yResult.rectHeight);

    // Draw the bar
    drawBar(g2, bar, row, column);

    // Draw outline if needed
    drawBarOutline(g2, state, bar, row, column);

    // Draw item labels
    drawItemLabels(g2, dataset, row, column, plot, bar, rangeAxis, dataArea, yResult.base, dataValue.doubleValue(), plot.getRangeAxisEdge());

    // Collect entity information
    collectEntityInformation(state, dataset, row, column, bar);
}

private double calculateBarX(CategoryAxis domainAxis, int column, Rectangle2D dataArea, CategoryItemRendererState state) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
}

private BarYCalculationResult calculateBarY(Number dataValue, ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, CategoryItemRendererState state) {
    double value = dataValue.doubleValue();
    double base = 0.0;
    double lclip = getLowerClip();
    double uclip = getUpperClip();
    boolean visible = true;

    if (uclip <= 0.0) {  // cases 1, 2, 3 and 4
        if (value >= uclip) {
            visible = false;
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
            visible = false;
        }
        base = getLowerClip();
        if (value >= uclip) {
           value = uclip;
        }
    }

    if (!visible) {
        return new BarYCalculationResult(false, 0, 0, 0, 0);
    }

    RectangleEdge edge = plot.getRangeAxisEdge();
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transY2 = rangeAxis.valueToJava2D(value, dataArea, edge);
    double rectY = Math.min(transY2, transY1);
    double rectHeight = Math.abs(transY2 - transY1);

    return new BarYCalculationResult(true, rectY, rectHeight, base, value);
}

private BarWidthCalculationResult calculateBarWidthAndShift(int row, CategoryItemRendererState state) {
    double rectWidth = 0.0;
    double widthFactor = 1.0;
    double seriesBarWidth = getSeriesBarWidth(row);
    if (!Double.isNaN(seriesBarWidth)) {
        widthFactor = seriesBarWidth;
    }
    rectWidth = widthFactor * state.getBarWidth();
    
    double shift = 0.0;
    int seriesCount = getRowCount();
    if (seriesCount > 1) {
        shift = rectWidth * 0.20 / (seriesCount - 1);
    }
    
    double adjustedRectX = (1 - widthFactor) * state.getBarWidth() / 2.0;
    
    return new BarWidthCalculationResult(rectWidth, shift, adjustedRectX);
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

private void drawBarOutline(Graphics2D g2, CategoryItemRendererState state, Rectangle2D bar, int row, int column) {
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

private void drawItemLabels(Graphics2D g2, CategoryDataset dataset, int row, int column, 
                           CategoryPlot plot, Rectangle2D bar, ValueAxis rangeAxis, 
                           Rectangle2D dataArea, double base, double value, RectangleEdge edge) {
    double transX1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transX2 = rangeAxis.valueToJava2D(value, dataArea, edge);

    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (transX1 > transX2));
    }
}

private void collectEntityInformation(CategoryItemRendererState state, CategoryDataset dataset, 
                                     int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

// Helper classes for calculation results
private static class BarYCalculationResult {
    final boolean visible;
    final double rectY;
    final double rectHeight;
    final double base;
    final double value;
    
    BarYCalculationResult(boolean visible, double rectY, double rectHeight, double base, double value) {
        this.visible = visible;
        this.rectY = rectY;
        this.rectHeight = rectHeight;
        this.base = base;
        this.value = value;
    }
}

private static class BarWidthCalculationResult {
    final double rectWidth;
    final double shift;
    final double adjustedRectX;
    
    BarWidthCalculationResult(double rectWidth, double shift, double adjustedRectX) {
        this.rectWidth = rectWidth;
        this.shift = shift;
        this.adjustedRectX = adjustedRectX;
    }
}