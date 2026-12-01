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

    value = calculateValue(value, uclip, lclip);
    if (value == base) {
        return;
    }

    RectangleEdge edge = plot.getRangeAxisEdge();
    double[] rectValues = calculateRectValues(rangeAxis, dataArea, edge, base, value);
    double rectY = rectValues[0];
    double rectHeight = rectValues[1];

    double rectWidth = calculateRectWidth(state, row);
    rectX = rectX + (1 - getSeriesBarWidth(row)) * state.getBarWidth() / 2.0;

    Rectangle2D bar = drawBar(g2, row, column, rectX, rectY, rectWidth, rectHeight, getRowCount());
    drawItemLabel(g2, dataset, row, column, plot, bar, rangeAxis, dataArea, edge, base, value);

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private void drawItemLabel(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge, double base, double value) {
    double transX1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transX2 = rangeAxis.valueToJava2D(value, dataArea, edge);

    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (transX1 > transX2));
    }
}