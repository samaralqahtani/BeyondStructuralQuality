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
    double base = 0.0;
    double lowerClip = getLowerClip();
    double upperClip = getUpperClip();

    if (upperClip <= 0.0) {
        if (value >= upperClip) {
            return;
        }
        base = upperClip;
        value = Math.max(value, lowerClip);
    }
    else if (lowerClip <= 0.0) {
        value = Math.max(lowerClip, Math.min(value, upperClip));
    }
    else {
        if (value <= lowerClip) {
            return;
        }
        base = lowerClip;
        value = Math.min(value, upperClip);
    }

    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();
    double translatedBase = rangeAxis.valueToJava2D(
            base, dataArea, rangeAxisEdge);
    double translatedValue = rangeAxis.valueToJava2D(
            value, dataArea, rangeAxisEdge);

    double barWidth = state.getBarWidth();
    double categoryMiddle = domainAxis.getCategoryMiddle(
            column, getColumnCount(), dataArea, plot.getDomainAxisEdge());

    double widthFactor = getSeriesBarWidth(row);
    if (Double.isNaN(widthFactor)) {
        widthFactor = 1.0;
    }

    double barHeight = widthFactor * barWidth;
    double barY = categoryMiddle - barHeight / 2.0;

    int seriesCount = getRowCount();
    int layer = seriesCount - row - 1;
    double layerShift = 0.0;
    if (seriesCount > 1) {
        layerShift = barHeight * 0.20 / (seriesCount - 1);
    }

    Rectangle2D bar = new Rectangle2D.Double(
            Math.min(translatedBase, translatedValue),
            barY + layer * layerShift,
            Math.abs(translatedValue - translatedBase),
            barHeight - layer * layerShift * 2.0);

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

    CategoryItemLabelGenerator labelGenerator =
            getItemLabelGenerator(row, column);
    if (labelGenerator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, labelGenerator, bar,
                translatedBase > translatedValue);
    }

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}