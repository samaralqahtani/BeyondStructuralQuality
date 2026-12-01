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

    double[] barBounds = calculateBarBounds(rangeAxis, dataArea, plot, base, value);
    double rectY = barBounds[0];
    double rectHeight = barBounds[1];

    double rectWidth = calculateBarWidth(state, row);
    rectX = adjustBarXForWidth(rectX, state, row, rectWidth);

    Rectangle2D bar = createBar(rectX, rectY, rectWidth, rectHeight, row, state);
    Paint itemPaint = getTransformedPaint(row, column, bar);
    g2.setPaint(itemPaint);
    g2.fill(bar);

    drawBarOutline(g2, row, column, bar, state);
    drawItemLabelIfVisible(g2, dataset, row, column, plot, bar, base, value, rangeAxis, dataArea, plot.getRangeAxisEdge());
    collectEntityInfo(state, dataset, row, column, bar);
}

private double calculateBarX(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, CategoryItemRendererState state, int column) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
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

private double[] calculateBarBounds(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, double base, double value) {
    RectangleEdge edge = plot.getRangeAxisEdge();
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transY2 = rangeAxis.valueToJava2D(value, dataArea, edge);
    return new double[]{Math.min(transY2, transY1), Math.abs(transY2 - transY1)};
}

private double calculateBarWidth(CategoryItemRendererState state, int row) {
    double widthFactor = 1.0;
    double seriesBarWidth = getSeriesBarWidth(row);
    if (!Double.isNaN(seriesBarWidth)) {
        widthFactor = seriesBarWidth;
    }
    return widthFactor * state.getBarWidth();
}

private double adjustBarXForWidth(double rectX, CategoryItemRendererState state, int row, double rectWidth) {
    double widthFactor = rectWidth / state.getBarWidth();
    return rectX + (1 - widthFactor) * state.getBarWidth() / 2.0;
}

private Rectangle2D createBar(double rectX, double rectY, double rectWidth, double rectHeight, int row, CategoryItemRendererState state) {
    int seriesCount = getRowCount();
    double shift = (seriesCount > 1) ? rectWidth * 0.20 / (seriesCount - 1) : 0.0;
    return new Rectangle2D.Double(
        rectX + ((seriesCount - 1 - row) * shift),
        rectY,
        rectWidth - (seriesCount - 1 - row) * shift * 2,
        rectHeight
    );
}

private Paint getTransformedPaint(int row, int column, Rectangle2D bar) {
    Paint itemPaint = getItemPaint(row, column);
    GradientPaintTransformer t = getGradientPaintTransformer();
    if (t != null && itemPaint instanceof GradientPaint) {
        itemPaint = t.transform((GradientPaint) itemPaint, bar);
    }
    return itemPaint;
}

private void drawBarOutline(Graphics2D g2, int row, int column, Rectangle2D bar, CategoryItemRendererState state) {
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

private void drawItemLabelIfVisible(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar, double base, double value, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        boolean negative = rangeAxis.valueToJava2D(base, dataArea, edge) > rangeAxis.valueToJava2D(value, dataArea, edge);
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, negative);
    }
}

private void collectEntityInfo(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}