protected void drawStackHorizontal(List values, Comparable category,
        Graphics2D g2, CategoryItemRendererState state,
        Rectangle2D dataArea, CategoryPlot plot,
        CategoryAxis domainAxis, ValueAxis rangeAxis,
        CategoryDataset dataset) {

    int column = dataset.getColumnIndex(category);
    double barWidth = state.getBarWidth();
    double barX = domainAxis.getCategoryMiddle(column,
            dataset.getColumnCount(), dataArea, plot.getDomainAxisEdge())
            - barWidth / 2.0;

    List itemLabels = new ArrayList();
    EntityCollection entities = state.getEntityCollection();
    boolean inverted = rangeAxis.isInverted();
    int blockCount = values.size() - 1;

    for (int k = 0; k < blockCount; k++) {
        int index = inverted ? blockCount - k - 1 : k;
        Object[] previous = (Object[]) values.get(index);
        Object[] current = (Object[]) values.get(index + 1);

        int series = resolveSeriesIndex(previous, current);
        double value0 = getStackValue(previous);
        double value1 = getStackValue(current);
        double java2DValue0 = rangeAxis.valueToJava2D(
                value0, dataArea, plot.getRangeAxisEdge());
        double java2DValue1 = rangeAxis.valueToJava2D(
                value1, dataArea, plot.getRangeAxisEdge());

        Shape[] faces = createHorizontalBlock(barX, barWidth,
                java2DValue0, java2DValue1, inverted);
        drawHorizontalBlockFaces(g2, faces, series, column);

        Shape frontFace = faces[5];
        itemLabels.add(new Object[] {
            new Integer(series),
            frontFace.getBounds2D(),
            BooleanUtilities.valueOf(value0 < getBase())
        });

        if (entities != null) {
            addItemEntity(entities, dataset, series, column, frontFace);
        }
    }

    drawHorizontalItemLabels(
            g2, itemLabels, dataset, plot, column);
}

private int resolveSeriesIndex(Object[] previous, Object[] current) {
    if (current[0] == null) {
        return -((Integer) previous[0]).intValue() - 1;
    }

    int series = ((Integer) current[0]).intValue();
    if (series < 0) {
        series = -((Integer) previous[0]).intValue() - 1;
    }
    return series;
}

private double getStackValue(Object[] stackEntry) {
    return ((Double) stackEntry[1]).doubleValue();
}

private void drawHorizontalBlockFaces(Graphics2D g2, Shape[] faces,
        int series, int column) {

    Paint fillPaint = getItemPaint(series, column);
    Paint shadedPaint = fillPaint;
    if (fillPaint instanceof Color) {
        shadedPaint = ((Color) fillPaint).darker();
    }

    boolean drawOutlines = isDrawBarOutline();
    Paint outlinePaint = null;
    if (drawOutlines) {
        outlinePaint = getItemOutlinePaint(series, column);
        g2.setStroke(getItemOutlineStroke(series, column));
    }

    for (int i = 0; i < faces.length; i++) {
        g2.setPaint(i == faces.length - 1 ? fillPaint : shadedPaint);
        g2.fill(faces[i]);

        if (drawOutlines) {
            g2.setPaint(outlinePaint);
            g2.draw(faces[i]);
        }
    }
}

private void drawHorizontalItemLabels(Graphics2D g2, List itemLabels,
        CategoryDataset dataset, CategoryPlot plot, int column) {

    for (int i = 0; i < itemLabels.size(); i++) {
        Object[] record = (Object[]) itemLabels.get(i);
        int series = ((Integer) record[0]).intValue();
        Rectangle2D bar = (Rectangle2D) record[1];
        boolean negative = ((Boolean) record[2]).booleanValue();

        CategoryItemLabelGenerator generator =
                getItemLabelGenerator(series, column);
        if (generator != null && isItemLabelVisible(series, column)) {
            drawItemLabel(g2, dataset, series, column, plot,
                    generator, bar, negative);
        }
    }
}