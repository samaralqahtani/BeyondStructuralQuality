protected void drawVerticalItem(Graphics2D g2,
                                CategoryItemRendererState state,
                                Rectangle2D dataArea,
                                CategoryPlot plot,
                                CategoryAxis domainAxis,
                                ValueAxis rangeAxis,
                                CategoryDataset dataset,
                                int row,
                                int column) {

    Number dataValue = dataset.getValue(row, column);
    if (dataValue == null) {
        return;
    }

    double rectX = calculateBarX(domainAxis, dataArea, plot, state, column);
    double value = dataValue.doubleValue();
    double base = calculateBase(value);
    if (base == Double.NaN) {
        return; // bar is not visible
    }

    double rectY = calculateBarY(rangeAxis, dataArea, plot, base, value);
    double rectWidth = calculateBarWidth(state, row);
    double rectHeight = calculateBarHeight(rangeAxis, dataArea, plot, base, value);

    Rectangle2D bar = createBar(rectX, rectY, rectWidth, rectHeight, state, row);
    Paint itemPaint = getTransformedPaint(row, column, bar);
    g2.setPaint(itemPaint);
    g2.fill(bar);

    drawBarOutline(g2, state, row, column, bar);
    drawItemLabelIfVisible(g2, dataset, row, column, plot, bar, base, value, rangeAxis, dataArea);
    collectEntityInfo(state, dataset, row, column, bar);
}

private double calculateBarX(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, 
                             CategoryItemRendererState state, int column) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge()) 
           - state.getBarWidth() / 2.0;
}

private double calculateBase(double value) {
    double lclip = getLowerClip();
    double uclip = getUpperClip();

    if (uclip <= 0.0) {
        if (value >= uclip) return Double.NaN;
        return Math.max(value, lclip);
    } else if (lclip <= 0.0) {
        return Math.max(Math.min(value, uclip), lclip);
    } else {
        if (value <= lclip) return Double.NaN;
        return Math.min(value, uclip);
    }
}

private double calculateBarY(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, 
                             double base, double value) {
    RectangleEdge edge = plot.getRangeAxisEdge();
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transY2 = rangeAxis.valueToJava2D(value, dataArea, edge);
    return Math.min(transY2, transY1);
}

private double calculateBarWidth(CategoryItemRendererState state, int row) {
    double widthFactor = 1.0;
    double seriesBarWidth = getSeriesBarWidth(row);
    if (!Double.isNaN(seriesBarWidth)) {
        widthFactor = seriesBarWidth;
    }
    return widthFactor * state.getBarWidth();
}

private double calculateBarHeight(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, 
                                  double base, double value) {
    RectangleEdge edge = plot.getRangeAxisEdge();
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transY2 = rangeAxis.valueToJava2D(value, dataArea, edge);
    return Math.abs(transY2 - transY1);
}

private Rectangle2D createBar(double rectX, double rectY, double rectWidth, double rectHeight, 
                              CategoryItemRendererState state, int row) {
    int seriesCount = getRowCount();
    double shift = calculateShift(rectWidth, seriesCount);
    return new Rectangle2D.Double(
        rectX + ((seriesCount - 1 - row) * shift), rectY,
        rectWidth - (seriesCount - 1 - row) * shift * 2, rectHeight);
}

private double calculateShift(double rectWidth, int seriesCount) {
    if (seriesCount > 1) {
        return rectWidth * 0.20 / (seriesCount - 1);
    }
    return 0.0;
}

private Paint getTransformedPaint(int row, int column, Rectangle2D bar) {
    Paint itemPaint = getItemPaint(row, column);
    GradientPaintTransformer t = getGradientPaintTransformer();
    if (t != null && itemPaint instanceof GradientPaint) {
        return t.transform((GradientPaint) itemPaint, bar);
    }
    return itemPaint;
}

private void drawBarOutline(Graphics2D g2, CategoryItemRendererState state, int row, int column, 
                            Rectangle2D bar) {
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

private void drawItemLabelIfVisible(Graphics2D g2, CategoryDataset dataset, int row, int column, 
                                    CategoryPlot plot, Rectangle2D bar, double base, double value, 
                                    ValueAxis rangeAxis, Rectangle2D dataArea) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        boolean negative = rangeAxis.valueToJava2D(base, dataArea, plot.getRangeAxisEdge()) 
                           > rangeAxis.valueToJava2D(value, dataArea, plot.getRangeAxisEdge());
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, negative);
    }
}

private void collectEntityInfo(CategoryItemRendererState state, CategoryDataset dataset, 
                               int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}