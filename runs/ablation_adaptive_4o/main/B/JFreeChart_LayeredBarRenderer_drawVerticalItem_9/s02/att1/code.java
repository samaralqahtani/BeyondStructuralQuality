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

    double[] barBounds = calculateBarBounds(rangeAxis, dataArea, plot, value, base);
    double rectY = barBounds[0];
    double rectHeight = barBounds[1];

    double rectWidth = calculateBarWidth(state, row);
    rectX = adjustBarX(rectX, state, rectWidth);

    Rectangle2D bar = createBar(rectX, rectY, rectWidth, rectHeight, state, row);
    drawBar(g2, bar, row, column);

    if (shouldDrawOutline(state)) {
        drawBarOutline(g2, bar, row, column);
    }

    drawItemLabelIfVisible(g2, dataset, row, column, plot, bar, rangeAxis, dataArea, plot.getRangeAxisEdge(), base, value);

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
        return Math.min(Math.max(value, lclip), uclip);
    } else {
        if (value <= lclip) return Double.NaN;
        return Math.min(value, uclip);
    }
}

private double[] calculateBarBounds(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, double value, double base) {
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

private double adjustBarX(double rectX, CategoryItemRendererState state, double rectWidth) {
    return rectX + (1 - rectWidth / state.getBarWidth()) * state.getBarWidth() / 2.0;
}

private Rectangle2D createBar(double rectX, double rectY, double rectWidth, double rectHeight, CategoryItemRendererState state, int row) {
    int seriesCount = getRowCount();
    double shift = (seriesCount > 1) ? rectWidth * 0.20 / (seriesCount - 1) : 0.0;
    return new Rectangle2D.Double(
        rectX + ((seriesCount - 1 - row) * shift),
        rectY,
        rectWidth - (seriesCount - 1 - row) * shift * 2,
        rectHeight
    );
}

private void drawBar(Graphics2D g2, Rectangle2D bar, int row, int column) {
    Paint itemPaint = getItemPaint(row, column);
    GradientPaintTransformer transformer = getGradientPaintTransformer();
    if (transformer != null && itemPaint instanceof GradientPaint) {
        itemPaint = transformer.transform((GradientPaint) itemPaint, bar);
    }
    g2.setPaint(itemPaint);
    g2.fill(bar);
}

private boolean shouldDrawOutline(CategoryItemRendererState state) {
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

private void drawItemLabelIfVisible(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge, double base, double value) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        double transX1 = rangeAxis.valueToJava2D(base, dataArea, edge);
        double transX2 = rangeAxis.valueToJava2D(value, dataArea, edge);
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (transX1 > transX2));
    }
}

private void collectEntityInfo(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}