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

    double value = calculateValue(dataValue.doubleValue());
    if (value == Double.NaN) {
        return;
    }

    RectangleEdge edge = plot.getRangeAxisEdge();
    double transX1 = rangeAxis.valueToJava2D(getBase(), dataArea, edge);
    double transX2 = rangeAxis.valueToJava2D(value, dataArea, edge);
    double rectX = Math.min(transX1, transX2);
    double rectWidth = Math.abs(transX2 - transX1);

    double rectY = calculateRectY(domainAxis, column, dataArea, plot, state);
    double rectHeight = calculateRectHeight(state, row);

    Rectangle2D bar = new Rectangle2D.Double(rectX,
            (rectY + ((getRowCount() - 1 - row) * getShift(rectHeight))), rectWidth,
            (rectHeight - (getRowCount() - 1 - row) * getShift(rectHeight) * 2));

    Paint itemPaint = getItemPaint(row, column);
    GradientPaintTransformer t = getGradientPaintTransformer();
    if (t != null && itemPaint instanceof GradientPaint) {
        itemPaint = t.transform((GradientPaint) itemPaint, bar);
    }
    g2.setPaint(itemPaint);
    g2.fill(bar);

    drawBarOutline(g2, state, row, column, bar);

    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (transX1 > transX2));
    }

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private double calculateValue(double value) {
    if (getUpperClip() <= 0.0) {
        if (value >= getUpperClip()) {
            return Double.NaN;
        }
        setBase(getUpperClip());
        if (value <= getLowerClip()) {
            value = getLowerClip();
        }
    } else if (getLowerClip() <= 0.0) {
        if (value >= getUpperClip()) {
            value = getUpperClip();
        } else if (value <= getLowerClip()) {
            value = getLowerClip();
        }
    } else {
        if (value <= getLowerClip()) {
            return Double.NaN;
        }
        setBase(getLowerClip());
        if (value >= getUpperClip()) {
            value = getUpperClip();
        }
    }
    return value;
}

private double calculateRectY(CategoryAxis domainAxis, int column, Rectangle2D dataArea, CategoryPlot plot, CategoryItemRendererState state) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
}

private double calculateRectHeight(CategoryItemRendererState state, int row) {
    double widthFactor = 1.0;
    double seriesBarWidth = getSeriesBarWidth(row);
    if (!Double.isNaN(seriesBarWidth)) {
        widthFactor = seriesBarWidth;
    }
    return widthFactor * state.getBarWidth();
}

private double getShift(double rectHeight) {
    return getRowCount() > 1 ? rectHeight * 0.20 / (getRowCount() - 1) : 0.0;
}

private void drawBarOutline(Graphics2D g2, CategoryItemRendererState state, int row, int column, Rectangle2D bar) {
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