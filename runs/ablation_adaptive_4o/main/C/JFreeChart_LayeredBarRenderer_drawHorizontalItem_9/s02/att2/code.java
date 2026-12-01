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
    if (Double.isNaN(base)) {
        return; // bar is not visible
    }

    BarBounds barBounds = calculateBarBounds(value, base, rangeAxis, dataArea, plot.getRangeAxisEdge());
    double rectX = barBounds.getRectX();
    double rectWidth = barBounds.getRectWidth();

    double rectY = calculateBarY(domainAxis, column, dataArea, plot.getDomainAxisEdge(), state.getBarWidth());
    double rectHeight = calculateBarHeight(state.getBarWidth(), row);
    rectY = adjustBarYForSeries(rectY, state.getBarWidth(), row, rectHeight);

    Rectangle2D bar = createBarRectangle(rectX, rectY, rectWidth, rectHeight, row, state.getBarWidth());

    drawBar(g2, bar, row, column);
    drawBarOutline(g2, bar, row, column, state.getBarWidth());

    drawItemLabelIfVisible(g2, dataset, row, column, plot, bar, barBounds.isTransX1GreaterThanTransX2());

    collectEntityInfo(state, dataset, row, column, bar);
}

private double calculateBase(double value) {
    double lclip = getLowerClip();
    double uclip = getUpperClip();

    if (uclip <= 0.0) {
        if (value >= uclip) return Double.NaN;
        return uclip;
    } else if (lclip <= 0.0) {
        return 0.0;
    } else {
        if (value <= lclip) return Double.NaN;
        return lclip;
    }
}

private BarBounds calculateBarBounds(double value, double base, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge) {
    double transX1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transX2 = rangeAxis.valueToJava2D(value, dataArea, edge);
    return new BarBounds(Math.min(transX1, transX2), Math.abs(transX2 - transX1), transX1 > transX2);
}

private double calculateBarY(CategoryAxis domainAxis, int column, Rectangle2D dataArea, RectangleEdge edge, double barWidth) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, edge) - barWidth / 2.0;
}

private double calculateBarHeight(double barWidth, int row) {
    double seriesBarWidth = getSeriesBarWidth(row);
    return (Double.isNaN(seriesBarWidth) ? 1.0 : seriesBarWidth) * barWidth;
}

private double adjustBarYForSeries(double rectY, double barWidth, int row, double rectHeight) {
    int seriesCount = getRowCount();
    double shift = (seriesCount > 1) ? rectHeight * 0.20 / (seriesCount - 1) : 0.0;
    return rectY + (1 - rectHeight / barWidth) * barWidth / 2.0 + (seriesCount - 1 - row) * shift;
}

private Rectangle2D createBarRectangle(double rectX, double rectY, double rectWidth, double rectHeight, int row, double barWidth) {
    int seriesCount = getRowCount();
    double shift = (seriesCount > 1) ? rectHeight * 0.20 / (seriesCount - 1) : 0.0;
    return new Rectangle2D.Double(rectX, rectY + (seriesCount - 1 - row) * shift, rectWidth, rectHeight - (seriesCount - 1 - row) * shift * 2);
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

private void drawBarOutline(Graphics2D g2, Rectangle2D bar, int row, int column, double barWidth) {
    if (isDrawBarOutline() && barWidth > BAR_OUTLINE_WIDTH_THRESHOLD) {
        Stroke stroke = getItemOutlineStroke(row, column);
        Paint paint = getItemOutlinePaint(row, column);
        if (stroke != null && paint != null) {
            g2.setStroke(stroke);
            g2.setPaint(paint);
            g2.draw(bar);
        }
    }
}

private void drawItemLabelIfVisible(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar, boolean transX1GreaterThanTransX2) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, transX1GreaterThanTransX2);
    }
}

private void collectEntityInfo(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private static class BarBounds {
    private final double rectX;
    private final double rectWidth;
    private final boolean transX1GreaterThanTransX2;

    public BarBounds(double rectX, double rectWidth, boolean transX1GreaterThanTransX2) {
        this.rectX = rectX;
        this.rectWidth = rectWidth;
        this.transX1GreaterThanTransX2 = transX1GreaterThanTransX2;
    }

    public double getRectX() {
        return rectX;
    }

    public double getRectWidth() {
        return rectWidth;
    }

    public boolean isTransX1GreaterThanTransX2() {
        return transX1GreaterThanTransX2;
    }
}