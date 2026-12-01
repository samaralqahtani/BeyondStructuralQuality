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

    double[] barL0L1 = calculateBarL0L1(dataValue.doubleValue());
    if (barL0L1 == null) {
        return;
    }

    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    double transX1 = rangeAxis.valueToJava2D(
            barL0L1[0], dataArea, rangeAxisEdge);
    double transX2 = rangeAxis.valueToJava2D(
            barL0L1[1], dataArea, rangeAxisEdge);

    double barWidth = state.getBarWidth();
    double rectY = domainAxis.getCategoryMiddle(
            column, getColumnCount(), dataArea, plot.getDomainAxisEdge())
            - barWidth / 2.0;

    double widthFactor = getSeriesBarWidth(row);
    if (Double.isNaN(widthFactor)) {
        widthFactor = 1.0;
    }

    int seriesCount = getRowCount();
    double rectHeight = widthFactor * barWidth;
    rectY += (1.0 - widthFactor) * barWidth / 2.0;

    double shift = 0.0;
    if (seriesCount > 1) {
        shift = rectHeight * 0.20 / (seriesCount - 1);
    }

    int layer = seriesCount - 1 - row;
    Rectangle2D bar = new Rectangle2D.Double(
            Math.min(transX1, transX2),
            rectY + layer * shift,
            Math.abs(transX2 - transX1),
            rectHeight - layer * shift * 2.0);

    Paint itemPaint = getItemPaint(row, column);
    GradientPaintTransformer transformer = getGradientPaintTransformer();
    if (transformer != null && itemPaint instanceof GradientPaint) {
        itemPaint = transformer.transform((GradientPaint) itemPaint, bar);
    }

    g2.setPaint(itemPaint);
    g2.fill(bar);

    if (isDrawBarOutline()
            && barWidth > BAR_OUTLINE_WIDTH_THRESHOLD) {
        Stroke outlineStroke = getItemOutlineStroke(row, column);
        Paint outlinePaint = getItemOutlinePaint(row, column);
        if (outlineStroke != null && outlinePaint != null) {
            g2.setStroke(outlineStroke);
            g2.setPaint(outlinePaint);
            g2.draw(bar);
        }
    }

    CategoryItemLabelGenerator generator =
            getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                transX1 > transX2);
    }

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}