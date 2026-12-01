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
    value = clipValue(value);

    if (base == Double.NaN) {
        return; // bar is not visible
    }

    RectangleEdge edge = plot.getRangeAxisEdge();
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transY2 = rangeAxis.valueToJava2D(value, dataArea, edge);
    double rectY = Math.min(transY2, transY1);
    double rectHeight = Math.abs(transY2 - transY1);

    double rectWidth = calculateBarWidth(state, row);
    rectX = adjustBarX(rectX, state, row, rectWidth);

    Rectangle2D bar = createBar(rectX, rectY, rectWidth, rectHeight, row, state);
    drawBar(g2, bar, row, column);

    if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        drawBarOutline(g2, bar, row, column);
    }

    drawItemLabelIfVisible(g2, dataset, row, column, plot, bar, base, value, rangeAxis, dataArea, edge);

    collectEntityInfo(state, dataset, row, column, bar);
}

private double calculateBarX(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, CategoryItemRendererState state, int column) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
}

private double calculateBase(double value) {
    double lclip = getLowerClip();
    double uclip = getUpperClip();

    if (uclip <= 0.0) {
        return value >= uclip ? Double.NaN : uclip;
    } else if (lclip <= 0.0) {
        return 0.0;
    } else {
        return value <= lclip ? Double.NaN : lclip;
    }
}

private double clipValue(double value) {
    double lclip = getLowerClip();
    double uclip = getUpperClip();

    if (value >= uclip) {
        return uclip;
    } else if (value <= lclip) {
        return lclip;
    }
    return value;
}

private double calculateBarWidth(CategoryItemRendererState state, int row) {
    double seriesBarWidth = getSeriesBarWidth(row);
    return Double.isNaN(seriesBarWidth) ? state.getBarWidth() : seriesBarWidth * state.getBarWidth();
}

private double adjustBarX(double rectX, CategoryItemRendererState state, int row, double rectWidth) {
    double widthFactor = rectWidth / state.getBarWidth();
    return rectX + (1 - widthFactor) * state.getBarWidth() / 2.0;
}

private Rectangle2D createBar(double rectX, double rectY, double rectWidth, double rectHeight, int row, CategoryItemRendererState state) {
    int seriesCount = getRowCount();
    double shift = seriesCount > 1 ? rectWidth * 0.20 / (seriesCount - 1) : 0.0;
    return new Rectangle2D.Double(
            rectX + ((seriesCount - 1 - row) * shift),
            rectY,
            rectWidth - (seriesCount - 1 - row) * shift * 2,
            rectHeight
    );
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

private void drawBarOutline(Graphics2D g2, Rectangle2D bar, int row, int column) {
    Stroke stroke = getItemOutlineStroke(row, column);
    Paint paint = getItemOutlinePaint(row, column);
    if (stroke != null && paint != null) {
        g2.setStroke(stroke);
        g2.setPaint(paint);
        g2.draw(bar);
    }
}

private void drawItemLabelIfVisible(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar, double base, double value, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge) {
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