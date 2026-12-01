protected void drawHorizontalItem(Graphics2D g2,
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

    double value = dataValue.doubleValue();
    double base = calculateBase(value);
    if (base == Double.NaN) {
        return; // bar is not visible
    }

    double[] barBounds = calculateBarBounds(value, base, rangeAxis, dataArea, plot.getRangeAxisEdge());
    double rectX = barBounds[0];
    double rectWidth = barBounds[1];

    double rectY = calculateBarYPosition(domainAxis, column, dataArea, plot.getDomainAxisEdge(), state.getBarWidth());
    double rectHeight = calculateBarHeight(state, row);
    rectY = adjustBarYPosition(rectY, state.getBarWidth(), rectHeight);

    Rectangle2D bar = createBarRectangle(rectX, rectY, rectWidth, rectHeight, row, state);

    drawBar(g2, bar, row, column);
    drawBarOutline(g2, bar, row, column, state);

    drawItemLabelIfVisible(g2, dataset, row, column, plot, bar, rangeAxis, dataArea, plot.getRangeAxisEdge());

    collectEntityInfo(state, dataset, row, column, bar);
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

private double[] calculateBarBounds(double value, double base, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge) {
    double transX1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transX2 = rangeAxis.valueToJava2D(value, dataArea, edge);
    return new double[]{Math.min(transX1, transX2), Math.abs(transX2 - transX1)};
}

private double calculateBarYPosition(CategoryAxis domainAxis, int column, Rectangle2D dataArea, RectangleEdge edge, double barWidth) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, edge) - barWidth / 2.0;
}

private double calculateBarHeight(CategoryItemRendererState state, int row) {
    double widthFactor = 1.0;
    double seriesBarWidth = getSeriesBarWidth(row);
    if (!Double.isNaN(seriesBarWidth)) {
        widthFactor = seriesBarWidth;
    }
    return widthFactor * state.getBarWidth();
}

private double adjustBarYPosition(double rectY, double barWidth, double rectHeight) {
    return rectY + (1 - rectHeight / barWidth) * barWidth / 2.0;
}

private Rectangle2D createBarRectangle(double rectX, double rectY, double rectWidth, double rectHeight, int row, CategoryItemRendererState state) {
    int seriesCount = getRowCount();
    double shift = (seriesCount > 1) ? rectHeight * 0.20 / (seriesCount - 1) : 0.0;
    return new Rectangle2D.Double(rectX, rectY + ((seriesCount - 1 - row) * shift), rectWidth, rectHeight - (seriesCount - 1 - row) * shift * 2);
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

private void drawBarOutline(Graphics2D g2, Rectangle2D bar, int row, int column, CategoryItemRendererState state) {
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

private void drawItemLabelIfVisible(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        double transX1 = rangeAxis.valueToJava2D(getLowerClip(), dataArea, edge);
        double transX2 = rangeAxis.valueToJava2D(dataset.getValue(row, column).doubleValue(), dataArea, edge);
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (transX1 > transX2));
    }
}

private void collectEntityInfo(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}