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

    double rectX = calculateRectX(domainAxis, dataArea, plot, state, column);
    double value = dataValue.doubleValue();
    double base = 0.0;
    double lclip = getLowerClip();
    double uclip = getUpperClip();

    if (!isBarVisible(value, lclip, uclip)) {
        return;
    }

    base = calculateBase(value, lclip, uclip);
    value = adjustValueWithinClip(value, lclip, uclip);

    RectangleEdge edge = plot.getRangeAxisEdge();
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transY2 = rangeAxis.valueToJava2D(value, dataArea, edge);
    double rectY = Math.min(transY2, transY1);

    double rectWidth = state.getBarWidth();
    double rectHeight = Math.abs(transY2 - transY1);

    double shift = 0.0;
    rectWidth = calculateRectWidth(state, row);
    rectX = adjustRectX(rectX, state, row);
    int seriesCount = getRowCount();
    if (seriesCount > 1) {
        shift = calculateShift(rectWidth, seriesCount);
    }

    Rectangle2D bar = createBar(rectX, rectY, rectWidth, rectHeight, shift, row, seriesCount);
    Paint itemPaint = getItemPaint(row, column);
    GradientPaintTransformer t = getGradientPaintTransformer();
    if (t != null && itemPaint instanceof GradientPaint) {
        itemPaint = t.transform((GradientPaint) itemPaint, bar);
    }
    g2.setPaint(itemPaint);
    g2.fill(bar);

    if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        drawBarOutline(g2, bar, row, column);
    }

    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (transY1 > transY2));
    }

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private double calculateRectX(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, CategoryItemRendererState state, int column) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
}

private boolean isBarVisible(double value, double lclip, double uclip) {
    return !(value >= uclip || value <= lclip);
}

private double calculateBase(double value, double lclip, double uclip) {
    return (uclip <= 0.0 || lclip > 0.0) ? uclip : getLowerClip();
}

private double adjustValueWithinClip(double value, double lclip, double uclip) {
    if (value >= uclip) {
        value = uclip;
    } else if (value <= lclip) {
        value = lclip;
    }
    return value;
}

private double calculateRectWidth(CategoryItemRendererState state, int row) {
    double widthFactor = 1.0;
    double seriesBarWidth = getSeriesBarWidth(row);
    if (!Double.isNaN(seriesBarWidth)) {
        widthFactor = seriesBarWidth;
    }
    return widthFactor * state.getBarWidth();
}

private double adjustRectX(double rectX, CategoryItemRendererState state, int row) {
    double widthFactor = 1.0;
    double seriesBarWidth = getSeriesBarWidth(row);
    if (!Double.isNaN(seriesBarWidth)) {
        widthFactor = seriesBarWidth;
    }
    return rectX + (1 - widthFactor) * state.getBarWidth() / 2.0;
}

private double calculateShift(double rectWidth, int seriesCount) {
    return rectWidth * 0.20 / (seriesCount - 1);
}

private Rectangle2D createBar(double rectX, double rectY, double rectWidth, double rectHeight, double shift, int row, int seriesCount) {
    return new Rectangle2D.Double((rectX + ((seriesCount - 1 - row) * shift)), rectY, (rectWidth - (seriesCount - 1 - row) * shift * 2), rectHeight);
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