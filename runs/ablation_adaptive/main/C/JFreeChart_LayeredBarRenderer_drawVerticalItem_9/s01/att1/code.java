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
    drawItemLabel(g2, dataset, row, column, plot, bar, edge, base, value);

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, row, column, bar);
    }
}

private double calculateRectX(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, CategoryItemRendererState state, int column) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
}

private double calculateValue(double value, double uclip, double lclip) {
    if (uclip <= 0.0) {
        if (value >= uclip) {
            return uclip;
        }
        if (value <= lclip) {
            return lclip;
        }
    } else if (lclip <= 0.0) {
        if (value >= uclip) {
            return uclip;
        }
        if (value <= lclip) {
            return lclip;
        }
    } else {
        if (value <= lclip) {
            return lclip;
        }
        if (value >= uclip) {
            return uclip;
        }
    }
    return value;
}

private double[] calculateRectValues(ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge, double base, double value) {
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transY2 = rangeAxis.valueToJava2D(value, dataArea, edge);
    double rectY = Math.min(transY2, transY1);
    double rectHeight = Math.abs(transY2 - transY1);
    return new double[]{rectY, rectHeight};
}

private double calculateRectWidth(CategoryItemRendererState state, int row) {
    double widthFactor = 1.0;
    double seriesBarWidth = getSeriesBarWidth(row);
    if (!Double.isNaN(seriesBarWidth)) {
        widthFactor = seriesBarWidth;
    }
    return widthFactor * state.getBarWidth();
}

private Rectangle2D drawBar(Graphics2D g2, int row, int column, double rectX, double rectY, double rectWidth, double rectHeight, int seriesCount) {
    double shift = 0.0;
    if (seriesCount > 1) {
        shift = rectWidth * 0.20 / (seriesCount - 1);
    }

    Rectangle2D bar = new Rectangle2D.Double((rectX + ((seriesCount - 1 - row) * shift)), rectY, (rectWidth - (seriesCount - 1 - row) * shift * 2), rectHeight);
    Paint itemPaint = getItemPaint(row, column);
    GradientPaintTransformer t = getGradientPaintTransformer();
    if (t != null && itemPaint instanceof GradientPaint) {
        itemPaint = t.transform((GradientPaint) itemPaint, bar);
    }
    g2.setPaint(itemPaint);
    g2.fill(bar);

    if (isDrawBarOutline() && rectWidth > BAR_OUTLINE_WIDTH_THRESHOLD) {
        Stroke stroke = getItemOutlineStroke(row, column);
        Paint paint = getItemOutlinePaint(row, column);
        if (stroke != null && paint != null) {
            g2.setStroke(stroke);
            g2.setPaint(paint);
            g2.draw(bar);
        }
    }

    return bar;
}

private void drawItemLabel(Graphics2D g2, CategoryDataset dataset, int row, int column, CategoryPlot plot, Rectangle2D bar, RectangleEdge edge, double base, double value) {
    double transX1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transX2 = rangeAxis.valueToJava2D(value, dataArea, edge);

    CategoryItemLabelGenerator generator = getItemLabelGenerator(row, column);
    if (generator != null && isItemLabelVisible(row, column)) {
        drawItemLabel(g2, dataset, row, column, plot, generator, bar, (transX1 > transX2));
    }
}