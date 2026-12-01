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

    double[] barValues = getClippedVerticalBarValues(
            dataValue.doubleValue());
    if (barValues == null) {
        return;
    }

    double base = barValues[0];
    double value = barValues[1];
    RectangleEdge rangeAxisEdge = plot.getRangeAxisEdge();

    double translatedBase = rangeAxis.valueToJava2D(
            base, dataArea, rangeAxisEdge);
    double translatedValue = rangeAxis.valueToJava2D(
            value, dataArea, rangeAxisEdge);

    Rectangle2D bar = createVerticalBar(
            state, dataArea, plot, domainAxis, row, column,
            translatedBase, translatedValue);

    drawVerticalBar(g2, state, bar, row, column);
    drawVerticalItemLabel(g2, dataset, plot, bar, row, column,
            translatedBase > translatedValue);
    addVerticalItemEntity(state, dataset, bar, row, column);
}

private double[] getClippedVerticalBarValues(double value) {
    double lowerClip = getLowerClip();
    double upperClip = getUpperClip();
    double base = 0.0;

    if (upperClip <= 0.0) {
        if (value >= upperClip) {
            return null;
        }
        base = upperClip;
        if (value <= lowerClip) {
            value = lowerClip;
        }
    }
    else if (lowerClip <= 0.0) {
        if (value >= upperClip) {
            value = upperClip;
        }
        else if (value <= lowerClip) {
            value = lowerClip;
        }
    }
    else {
        if (value <= lowerClip) {
            return null;
        }
        base = lowerClip;
        if (value >= upperClip) {
            value = upperClip;
        }
    }

    return new double[] {base, value};
}

private Rectangle2D createVerticalBar(CategoryItemRendererState state,
                                      Rectangle2D dataArea,
                                      CategoryPlot plot,
                                      CategoryAxis domainAxis,
                                      int row,
                                      int column,
                                      double translatedBase,
                                      double translatedValue) {

    double stateBarWidth = state.getBarWidth();
    double rectX = domainAxis.getCategoryMiddle(
            column, getColumnCount(), dataArea, plot.getDomainAxisEdge())
            - stateBarWidth / 2.0;

    double widthFactor = getSeriesBarWidth(row);
    if (Double.isNaN(widthFactor)) {
        widthFactor = 1.0;
    }

    double rectWidth = widthFactor * stateBarWidth;
    rectX += (1.0 - widthFactor) * stateBarWidth / 2.0;

    int seriesCount = getRowCount();
    double shift = 0.0;
    if (seriesCount > 1) {
        shift = rectWidth * 0.20 / (seriesCount - 1);
    }

    int seriesOffset = seriesCount - 1 - row;
    double rectY = Math.min(translatedValue, translatedBase);
    double rectHeight = Math.abs(translatedValue - translatedBase);

    return new Rectangle2D.Double(
            rectX + seriesOffset * shift,
            rectY,
            rectWidth - seriesOffset * shift * 2.0,
            rectHeight);
}

private void drawVerticalBar(Graphics2D g2,
                             CategoryItemRendererState state,
                             Rectangle2D bar,
                             int row,
                             int column) {

    Paint itemPaint = getItemPaint(row, column);
    GradientPaintTransformer transformer = getGradientPaintTransformer();

    if (transformer != null && itemPaint instanceof GradientPaint) {
        itemPaint = transformer.transform((GradientPaint) itemPaint, bar);
    }

    g2.setPaint(itemPaint);
    g2.fill(bar);

    if (!isDrawBarOutline()
            || state.getBarWidth() <= BAR_OUTLINE_WIDTH_THRESHOLD) {
        return;
    }

    Stroke outlineStroke = getItemOutlineStroke(row, column);
    Paint outlinePaint = getItemOutlinePaint(row, column);
    if (outlineStroke != null && outlinePaint != null) {
        g2.setStroke(outlineStroke);
        g2.setPaint(outlinePaint);
        g2.draw(bar);
    }
}

private void drawVerticalItemLabel(Graphics2D g2,
                                   CategoryDataset dataset,
                                   CategoryPlot plot,
                                   Rectangle2D bar,
                                   int row,
                                   int column,
                                   boolean negative) {

    CategoryItemLabelGenerator generator =
            getItemLabelGenerator(row, column);

    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar,
                negative);
    }
}

private void addVerticalItemEntity(CategoryItemRendererState state,
                                   CategoryDataset dataset,
                                   Rectangle2D bar,
                                   int row,
                                   int column) {

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}