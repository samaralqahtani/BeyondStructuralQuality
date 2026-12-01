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
    value = clipValue(value);

    if (base == value) {
        return; // bar is not visible
    }

    RectangleEdge edge = plot.getRangeAxisEdge();
    double transX1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transX2 = rangeAxis.valueToJava2D(value, dataArea, edge);
    double rectX = Math.min(transX1, transX2);
    double rectWidth = Math.abs(transX2 - transX1);

    double rectY = calculateBarYPosition(domainAxis, dataArea, plot, state, column);
    double rectHeight = calculateBarHeight(state, row);
    double shift = calculateBarShift(state, row);

    Rectangle2D bar = createBar(rectX, rectY, rectWidth, rectHeight, shift, row);

    drawBar(g2, bar, row, column);
    drawBarOutline(g2, bar, row, column, state);

    drawItemLabelIfVisible(g2, dataset, row, column, plot, bar, transX1 > transX2);

    collectEntityInformation(state, dataset, row, column, bar);
}

private double calculateBase(double value) {
    double lclip = getLowerClip();
    double uclip = getUpperClip();

    if (uclip <= 0.0) {
        return uclip;
    } else if (lclip <= 0.0) {
        return 0.0;
    } else {
        return lclip;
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

private double calculateBarYPosition(CategoryAxis domainAxis, Rectangle2D dataArea, 
                                     CategoryPlot plot, CategoryItemRendererState state, int column) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge())
            - state.getBarWidth() / 2.0;
}

private double calculateBarHeight(CategoryItemRendererState state, int row) {
    double widthFactor = 1.0;
    double seriesBarWidth = getSeriesBarWidth(row);
    if (!Double.isNaN(seriesBarWidth)) {
        widthFactor = seriesBarWidth;
    }
    return widthFactor * state.getBarWidth();
}

private double calculateBarShift(CategoryItemRendererState state, int row) {
    int seriesCount = getRowCount();
    if (seriesCount > 1) {
        return calculateBarHeight(state, row) * 0.20 / (seriesCount - 1);
    }
    return 0.0;
}

private Rectangle2D createBar(double rectX, double rectY, double rectWidth, 
                              double rectHeight, double shift, int row) {
    int seriesCount = getRowCount();
    return new Rectangle2D.Double(rectX,
            rectY + ((seriesCount - 1 - row) * shift),
            rectWidth,
            rectHeight - (seriesCount - 1 - row) * shift * 2);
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

private void drawBarOutline(Graphics2D g2, Rectangle2D bar, int row, int column, 
                            CategoryItemRendererState state) {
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

private void drawItemLabelIfVisible(Graphics2D g2, CategoryDataset dataset, int row, int column, 
                                    CategoryPlot plot, Rectangle2D bar, boolean negative) {
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, negative);
    }
}

private void collectEntityInformation(CategoryItemRendererState state, CategoryDataset dataset, 
                                      int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}