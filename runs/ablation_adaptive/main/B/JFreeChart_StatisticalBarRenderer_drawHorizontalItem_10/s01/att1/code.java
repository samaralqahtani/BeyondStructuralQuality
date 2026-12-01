protected void drawHorizontalItem(Graphics2D g2,
                                  CategoryItemRendererState state,
                                  Rectangle2D dataArea,
                                  CategoryPlot plot,
                                  CategoryAxis domainAxis,
                                  ValueAxis rangeAxis,
                                  StatisticalCategoryDataset dataset,
                                  int visibleRow,
                                  int row,
                                  int column) {

    double rectY = calculateRectY(domainAxis, dataArea, plot.getDomainAxisEdge(), column, visibleRow, state);
    double base = 0.0;
    double[] clipValues = calculateClipValues(getLowerClip(), getUpperClip());
    double value = calculateValue(dataset, row, column, clipValues[0], clipValues[1]);

    if (value == base) {
        return;
    }

    Rectangle2D bar = calculateBar(plot, dataArea, rangeAxis, state, rectY, value, base);
    g2.setPaint(calculateItemPaint(row, column, bar));
    g2.fill(bar);

    if (isDrawBarOutline() && state.getBarWidth() > BAR_OUTLINE_WIDTH_THRESHOLD) {
        drawBarOutline(g2, bar, row, column);
    }

    drawStandardDeviationLines(g2, dataset, row, column, dataArea, plot.getRangeAxisEdge(), rectY, state.getBarWidth());

    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (value < 0.0));
    }

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}