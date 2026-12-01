protected void drawStackHorizontal(List values, Comparable category,
        Graphics2D g2, CategoryItemRendererState state,
        Rectangle2D dataArea, CategoryPlot plot,
        CategoryAxis domainAxis, ValueAxis rangeAxis,
        CategoryDataset dataset) {

    int column = dataset.getColumnIndex(category);
    double barX0 = calculateBarX0(domainAxis, dataset, dataArea, plot, state, column);
    double barW = state.getBarWidth();

    List itemLabelList = new ArrayList();
    boolean inverted = rangeAxis.isInverted();
    int blockCount = values.size() - 1;

    for (int k = 0; k < blockCount; k++) {
        int index = (inverted ? blockCount - k - 1 : k);
        int series = determineSeries(values, index);
        double[] valueRange = getValueRange(values, index, rangeAxis, dataArea, plot);

        Shape[] faces = createHorizontalBlock(barX0, barW, valueRange[0], valueRange[1], inverted);
        Paint[] paints = getPaints(series, column);

        drawBlock(g2, faces, paints, isDrawBarOutline(), getItemOutlinePaint(series, column), getItemOutlineStroke(series, column));

        itemLabelList.add(new Object[]{new Integer(series), faces[5].getBounds2D(), BooleanUtilities.valueOf(valueRange[2] < getBase())});

        addEntity(state, dataset, series, column, faces[5]);
    }

    drawItemLabels(g2, dataset, column, plot, itemLabelList);
}

private double calculateBarX0(CategoryAxis domainAxis, CategoryDataset dataset, Rectangle2D dataArea, CategoryPlot plot, CategoryItemRendererState state, int column) {
    return domainAxis.getCategoryMiddle(column, dataset.getColumnCount(), dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
}

private int determineSeries(List values, int index) {
    Object[] prev = (Object[]) values.get(index);
    Object[] curr = (Object[]) values.get(index + 1);
    if (curr[0] == null) {
        return -((Integer) prev[0]).intValue() - 1;
    }
    int series = ((Integer) curr[0]).intValue();
    return (series < 0) ? -((Integer) prev[0]).intValue() - 1 : series;
}

private double[] getValueRange(List values, int index, ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot) {
    Object[] prev = (Object[]) values.get(index);
    Object[] curr = (Object[]) values.get(index + 1);
    double v0 = ((Double) prev[1]).doubleValue();
    double vv0 = rangeAxis.valueToJava2D(v0, dataArea, plot.getRangeAxisEdge());
    double v1 = ((Double) curr[1]).doubleValue();
    double vv1 = rangeAxis.valueToJava2D(v1, dataArea, plot.getRangeAxisEdge());
    return new double[]{vv0, vv1, v0};
}

private Paint[] getPaints(int series, int column) {
    Paint fillPaint = getItemPaint(series, column);
    Paint fillPaintDark = (fillPaint instanceof Color) ? ((Color) fillPaint).darker() : fillPaint;
    return new Paint[]{fillPaint, fillPaintDark};
}

private void drawBlock(Graphics2D g2, Shape[] faces, Paint[] paints, boolean drawOutlines, Paint outlinePaint, Stroke outlineStroke) {
    for (int f = 0; f < 6; f++) {
        g2.setPaint((f == 5) ? paints[0] : paints[1]);
        g2.fill(faces[f]);
        if (drawOutlines) {
            g2.setPaint(outlinePaint);
            g2.setStroke(outlineStroke);
            g2.draw(faces[f]);
        }
    }
}

private void addEntity(CategoryItemRendererState state, CategoryDataset dataset, int series, int column, Shape face) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, series, column, face);
    }
}

private void drawItemLabels(Graphics2D g2, CategoryDataset dataset, int column, CategoryPlot plot, List itemLabelList) {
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