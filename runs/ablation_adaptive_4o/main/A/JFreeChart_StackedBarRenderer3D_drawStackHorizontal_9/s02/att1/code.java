protected void drawStackHorizontal(List values, Comparable category,
        Graphics2D g2, CategoryItemRendererState state,
        Rectangle2D dataArea, CategoryPlot plot,
        CategoryAxis domainAxis, ValueAxis rangeAxis,
        CategoryDataset dataset) {

    int column = dataset.getColumnIndex(category);
    double barX0 = calculateBarX0(domainAxis, dataset, dataArea, plot, state, column);
    double barW = state.getBarWidth();

    List<Object[]> itemLabelList = new ArrayList<>();
    boolean inverted = rangeAxis.isInverted();
    int blockCount = values.size() - 1;

    for (int k = 0; k < blockCount; k++) {
        int index = inverted ? blockCount - k - 1 : k;
        Object[] prev = (Object[]) values.get(index);
        Object[] curr = (Object[]) values.get(index + 1);

        int series = determineSeries(prev, curr);
        double v0 = ((Double) prev[1]).doubleValue();
        double vv0 = rangeAxis.valueToJava2D(v0, dataArea, plot.getRangeAxisEdge());
        double v1 = ((Double) curr[1]).doubleValue();
        double vv1 = rangeAxis.valueToJava2D(v1, dataArea, plot.getRangeAxisEdge());

        Shape[] faces = createHorizontalBlock(barX0, barW, vv0, vv1, inverted);
        drawBlock(g2, series, column, faces);

        itemLabelList.add(new Object[]{series, faces[5].getBounds2D(), v0 < getBase()});

        addEntityIfRequired(state, dataset, series, column, faces[5]);
    }

    drawItemLabels(g2, dataset, column, plot, itemLabelList);
}

private double calculateBarX0(CategoryAxis domainAxis, CategoryDataset dataset, 
        Rectangle2D dataArea, CategoryPlot plot, CategoryItemRendererState state, int column) {
    return domainAxis.getCategoryMiddle(column, dataset.getColumnCount(), dataArea, plot.getDomainAxisEdge())
            - state.getBarWidth() / 2.0;
}

private int determineSeries(Object[] prev, Object[] curr) {
    if (curr[0] == null) {
        return -((Integer) prev[0]).intValue() - 1;
    }
    int series = ((Integer) curr[0]).intValue();
    return series < 0 ? -((Integer) prev[0]).intValue() - 1 : series;
}

private void drawBlock(Graphics2D g2, int series, int column, Shape[] faces) {
    Paint fillPaint = getItemPaint(series, column);
    Paint fillPaintDark = (fillPaint instanceof Color) ? ((Color) fillPaint).darker() : fillPaint;
    boolean drawOutlines = isDrawBarOutline();
    Paint outlinePaint = drawOutlines ? getItemOutlinePaint(series, column) : fillPaint;

    for (int f = 0; f < 6; f++) {
        g2.setPaint(f == 5 ? fillPaint : fillPaintDark);
        g2.fill(faces[f]);
        if (drawOutlines) {
            g2.setPaint(outlinePaint);
            g2.draw(faces[f]);
        }
    }
}

private void addEntityIfRequired(CategoryItemRendererState state, CategoryDataset dataset, 
        int series, int column, Shape face) {
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, series, column, face);
    }
}

private void drawItemLabels(Graphics2D g2, CategoryDataset dataset, int column, 
        CategoryPlot plot, List<Object[]> itemLabelList) {
    for (Object[] record : itemLabelList) {
        int series = (Integer) record[0];
        Rectangle2D bar = (Rectangle2D) record[1];
        boolean neg = (Boolean) record[2];
        CategoryItemLabelGenerator generator = getItemLabelGenerator(series, column);

        if (generator != null && isItemLabelVisible(series, column)) {
            drawItemLabel(g2, dataset, series, column, plot, generator, bar, neg);
        }
    }
}