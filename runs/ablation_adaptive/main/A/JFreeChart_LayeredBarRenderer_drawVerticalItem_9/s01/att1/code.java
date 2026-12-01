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
    double value = calculateValue(dataValue.doubleValue());

    if (value == Double.NaN) {
        return; // bar is not visible
    }

    RectangleEdge edge = plot.getRangeAxisEdge();
    double base = calculateBase(value);
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transY2 = rangeAxis.valueToJava2D(value, dataArea, edge);
    double rectY = Math.min(transY2, transY1);

    double rectWidth = calculateRectWidth(state, row);
    double rectHeight = Math.abs(transY2 - transY1);

    Rectangle2D bar = drawBar(g2, row, column, rectX, rectY, rectWidth, rectHeight);
    drawOutline(g2, state, row, column, bar);
    drawItemLabel(g2, dataset, row, column, plot, bar, base, value, edge);
    collectEntity(state, dataset, row, column, bar);
}

private double calculateRectX(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, CategoryItemRendererState state, int column) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
}

private double calculateValue(double value) {
    double lclip = getLowerClip();
    double uclip = getUpperClip();

    if (uclip <= 0.0) {
        if (value >= uclip) {
            return Double.NaN;
        }
        if (value <= lclip) {
            value = lclip;
        }
    } else if (lclip <= 0.0) {
        if (value >= uclip) {
            value = uclip;
        } else if (value <= lclip) {
            value = lclip;
        }
    } else {
        if (value <= lclip) {
            return Double.NaN;
        }
        if (value >= uclip) {
            value = uclip;
        }
    }

    return value;
}

private double calculateBase(double value) {
    return value >= getUpperClip() ? getUpperClip() : getLowerClip();
}

private double calculateRectWidth(CategoryItemRendererState state, int row) {
    double rectWidth = state.getBarWidth();
    double widthFactor = 1.0;
    double seriesBarWidth = getSeriesBarWidth(row);
    if (!Double.isNaN(seriesBarWidth)) {
        widthFactor = seriesBarWidth;
    }
    return widthFactor * rectWidth;
}

private Rectangle2D drawBar(Graphics2D g2, int row, int column, double rectX, double rectY, double rectWidth, double rectHeight) {
    double shift = calculateShift(rectWidth);
    Rectangle2D bar = new Rectangle2D.Double((rectX + ((getRowCount() - 1 - row) * shift)), rectY, (rectWidth - (getRowCount() - 1 - row) * shift * 2), rectHeight);
    Paint itemPaint = getItemPaint(row, column);
    GradientPaintTransformer t = getGradientPaintTransformer();
    if (t != null && itemPaint instanceof GradientPaint) {
        itemPaint = t.transform((GradientPaint) itemPaint, bar);
    }
    g2.setPaint(itemPaint);
    g2.fill(bar);
    return bar;
}

private double calculateShift(double rectWidth) {
    return getRowCount() > 1 ? rectWidth * 0.20 / (getRowCount() - 1) : 0.0;
}

private void drawOutline(Graphics2D g2, CategoryItemRendererState state, int row, int column, Rectangle2D bar) {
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

private void drawItemLabel(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar, double base, double value, RectangleEdge edge) {
    double transX1 = plot.getRangeAxis().valueToJava2D(base, plot.getDrawingSupplier().getDataArea(), edge);
    double transX2 = plot.getRangeAxis().valueToJava2D(value, plot.getDrawingSupplier().getDataArea(), edge);
    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (transX1 > transX2));
    }
}

private void collectEntity(CategoryItemRendererState state, CategoryDataset dataset, int row, int column, Rectangle2D bar) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}