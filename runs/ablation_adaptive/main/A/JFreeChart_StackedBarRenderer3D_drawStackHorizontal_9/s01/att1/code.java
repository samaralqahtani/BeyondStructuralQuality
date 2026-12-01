protected void drawStackHorizontal(List values, Comparable category,
                                   Graphics2D g2, CategoryItemRendererState state,
                                   Rectangle2D dataArea, CategoryPlot plot,
                                   CategoryAxis domainAxis, ValueAxis rangeAxis,
                                   CategoryDataset dataset) {

    int column = dataset.getColumnIndex(category);
    double barX0 = calculateBarX0(domainAxis, dataArea, plot, state, dataset, column);
    double barW = state.getBarWidth();

    List itemLabelList = new ArrayList();

    drawBlocks(values, g2, rangeAxis, dataArea, plot, barX0, barW, itemLabelList, dataset, column, state);

    drawItemLabels(itemLabelList, g2, dataset, column, plot);
}

private double calculateBarX0(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, CategoryItemRendererState state, CategoryDataset dataset, int column) {
    return domainAxis.getCategoryMiddle(column, dataset.getColumnCount(), dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
}

private void drawBlocks(List values, Graphics2D g2, ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, double barX0, double barW, List itemLabelList, CategoryDataset dataset, int column, CategoryItemRendererState state) {
    boolean inverted = rangeAxis.isInverted();
    int blockCount = values.size() - 1;
    for (int k = 0; k < blockCount; k++) {
        int index = (inverted ? blockCount - k - 1 : k);
        Object[] prev = (Object[]) values.get(index);
        Object[] curr = (Object[]) values.get(index + 1);
        int series = calculateSeries(prev, curr);

        double vv0 = calculateValueToJava2D(prev, rangeAxis, dataArea, plot);
        double vv1 = calculateValueToJava2D(curr, rangeAxis, dataArea, plot);

        Shape[] faces = createHorizontalBlock(barX0, barW, vv0, vv1, inverted);
        Paint fillPaint = getItemPaint(series, column);
        Paint fillPaintDark = getDarkerFillPaint(fillPaint);

        drawFaces(g2, faces, fillPaint, fillPaintDark, series, column);

        itemLabelList.add(createItemLabelList(series, faces, v0));

        addEntity(state, dataset, series, column, faces);
    }
}

private int calculateSeries(Object[] prev, Object[] curr) {
    if (curr[0] == null) {
        return -((Integer) prev[0]).intValue() - 1;
    } else {
        int series = ((Integer) curr[0]).intValue();
        if (series < 0) {
            return -((Integer) prev[0]).intValue() - 1;
        }
        return series;
    }
}

private double calculateValueToJava2D(Object[] values, ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot) {
    double v = ((Double) values[1]).doubleValue();
    return rangeAxis.valueToJava2D(v, dataArea, plot.getRangeAxisEdge());
}

private Paint getDarkerFillPaint(Paint fillPaint) {
    if (fillPaint instanceof Color) {
        return ((Color) fillPaint).darker();
    }
    return fillPaint;
}

private void drawFaces(Graphics2D g2, Shape[] faces, Paint fillPaint, Paint fillPaintDark, int series, int column) {
    boolean drawOutlines = isDrawBarOutline();
    Paint outlinePaint = fillPaint;
    if (drawOutlines) {
        outlinePaint = getItemOutlinePaint(series, column);
        g2.setStroke(getItemOutlineStroke(series, column));
    }
    for (int f = 0; f < 6; f++) {
        g2.setPaint(f == 5 ? fillPaint : fillPaintDark);
        g2.fill(faces[f]);
        if (drawOutlines) {
            g2.setPaint(outlinePaint);
            g2.draw(faces[f]);
        }
    }
}

private Object[] createItemLabelList(int series, Shape[] faces, double v0) {
    return new Object[]{new Integer(series), faces[5].getBounds2D(), BooleanUtilities.valueOf(v0 < getBase())};
}

private void addEntity(CategoryItemRendererState state, CategoryDataset dataset, int series, int column, Shape[] faces) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, series, column, faces[5]);
    }
}

private void drawItemLabels(List itemLabelList, Graphics2D g2, CategoryDataset dataset, int column, CategoryPlot plot) {
    for (int i = 0; i < itemLabelList.size(); i++) {
        Object[] record = (Object[]) itemLabelList.get(i);
        int series = ((Integer) record[0]).intValue();
        Rectangle2D bar = (Rectangle2D) record[1];
        boolean neg = ((Boolean) record[2]).booleanValue();
        CategoryItemLabelGenerator generator = getItemLabelGenerator(series, column);
        if (generator != null && isItemLabelVisible(series, column)) {
            drawItemLabel(g2, dataset, series, column, plot, generator, bar, neg);
        }
    }
}