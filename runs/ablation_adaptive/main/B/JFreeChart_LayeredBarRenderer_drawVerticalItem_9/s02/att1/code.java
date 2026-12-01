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

    if (!isBarVisible(value, lclip, uclip)) {
        return;
    }

    base = calculateBase(value, lclip, uclip, base);
    value = adjustValueWithinClip(value, lclip, uclip);

    RectangleEdge edge = plot.getRangeAxisEdge();
    double transY1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transY2 = rangeAxis.valueToJava2D(value, dataArea, edge);
    double rectY = Math.min(transY2, transY1);

    double rectWidth = state.getBarWidth();
    double rectHeight = Math.abs(transY2 - transY1);

    double shift = calculateShift(rectWidth);
    rectWidth = calculateRectWidth(state, row, rectWidth);
    rectX = adjustRectX(rectX, state, rectWidth);

    Rectangle2D bar = new Rectangle2D.Double(
            (rectX + ((getRowCount() - 1 - row) * shift)), rectY,
            (rectWidth - (getRowCount() - 1 - row) * shift * 2), rectHeight);
    Paint itemPaint = getItemPaint(row, column);
    GradientPaintTransformer t = getGradientPaintTransformer();
    if (t != null && itemPaint instanceof GradientPaint) {
        itemPaint = t.transform((GradientPaint) itemPaint, bar);
    }
    g2.setPaint(itemPaint);
    g2.fill(bar);

    drawBarOutline(g2, row, column, bar, state);

    double transX1 = rangeAxis.valueToJava2D(base, dataArea, edge);
    double transX2 = rangeAxis.valueToJava2D(value, dataArea, edge);

    drawItemLabels(g2, dataset, row, column, plot, bar, transX1, transX2);

    collectEntityInfo(state, dataset, row, column, bar);
}