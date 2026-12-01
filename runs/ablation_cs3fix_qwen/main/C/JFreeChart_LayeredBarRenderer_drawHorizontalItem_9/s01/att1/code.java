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
    double base = calculateBaseValue(value);
    
    RectangleEdge edge = plot.getRangeAxisEdge();
    double transX1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transX2 = rangeAxis.valueToJava2D(value, dataArea, edge);
    double rectX = Math.min(transX1, transX2);
    double rectWidth = Math.abs(transX2 - transX1);

    // Y
    double rectY = domainAxis.getCategoryMiddle(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;

    // Calculate bar dimensions
    BarDimensionInfo dimInfo = calculateBarDimensions(state, row);
    rectY = adjustRectY(rectY, dimInfo);

    Rectangle2D bar = new Rectangle2D.Double(rectX,
            (rectY + ((dimInfo.seriesCount - 1 - row) * dimInfo.shift)), 
            rectWidth,
            (dimInfo.rectHeight - (dimInfo.seriesCount - 1 - row) * dimInfo.shift * 2));

    drawBar(g2, bar, row, column);
    
    // collect entity and tool tip information...
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private double calculateBaseValue(double value) {
    double base = 0.0;
    double lclip = getLowerClip();
    double uclip = getUpperClip();
    
    if (uclip <= 0.0) {  // cases 1, 2, 3 and 4
        if (value >= uclip) {
            return Double.NaN; // bar is not visible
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
            return Double.NaN; // bar is not visible
        }
        base = lclip;
        if (value >= uclip) {
            value = uclip;
        }
    }
    
    return base;
}

private BarDimensionInfo calculateBarDimensions(CategoryItemRendererState state, int row) {
    int seriesCount = getRowCount();
    double shift = 0.0;
    double rectHeight = 0.0;
    double widthFactor = 1.0;
    
    double seriesBarWidth = getSeriesBarWidth(row);
    if (!Double.isNaN(seriesBarWidth)) {
        widthFactor = seriesBarWidth;
    }
    rectHeight = widthFactor * state.getBarWidth();
    
    if (seriesCount > 1) {
        shift = rectHeight * 0.20 / (seriesCount - 1);
    }
    
    return new BarDimensionInfo(seriesCount, shift, rectHeight, widthFactor);
}

private double adjustRectY(double rectY, BarDimensionInfo dimInfo) {
    return rectY + (1 - dimInfo.widthFactor) * getState().getBarWidth() / 2.0;
}

private void drawBar(Graphics2D g2, Rectangle2D bar, int row, int column) {
    Paint itemPaint = getItemPaint(row, column);
    GradientPaintTransformer t = getGradientPaintTransformer();
    if (t != null && itemPaint instanceof GradientPaint) {
        itemPaint = t.transform((GradientPaint) itemPaint, bar);
    }
    g2.setPaint(itemPaint);
    g2.fill(bar);

    // draw the outline...
    if (isDrawBarOutline()
            && getState().getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        Stroke stroke = getItemOutlineStroke(row, column);
        Paint paint = getItemOutlinePaint(row, column);
        if (stroke != null && paint != null) {
            g2.setStroke(stroke);
            g2.setPaint(paint);
            g2.draw(bar);
        }
    }

    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, getDataset(), row, column, getPlot(), generator, bar,
                false); // orientation handled elsewhere
    }
}

// Helper class to hold bar dimension information
private static class BarDimensionInfo {
    final int seriesCount;
    final double shift;
    final double rectHeight;
    final double widthFactor;
    
    BarDimensionInfo(int seriesCount, double shift, double rectHeight, double widthFactor) {
        this.seriesCount = seriesCount;
        this.shift = shift;
        this.rectHeight = rectHeight;
        this.widthFactor = widthFactor;
    }
}