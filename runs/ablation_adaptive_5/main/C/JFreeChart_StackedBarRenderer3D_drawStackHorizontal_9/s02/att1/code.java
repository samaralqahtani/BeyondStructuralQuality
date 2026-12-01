private static final class HorizontalItemLabelInfo {

    private final int series;
    private final Rectangle2D bar;
    private final boolean negative;

    private HorizontalItemLabelInfo(int series, Rectangle2D bar,
            boolean negative) {
        this.series = series;
        this.bar = bar;
        this.negative = negative;
    }
}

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
    boolean inverted = rangeAxis.isInverted();
    int blockCount = values.size() - 1;

    for (int block = 0; block < blockCount; block++) {
        int index = inverted ? blockCount - block - 1 : block;
        Object[] previous = (Object[]) values.get(index);
        Object[] current = (Object[]) values.get(index + 1);
        int series = getStackSeriesIndex(previous, current);

        double value0 = getStackValue(previous);
        double value1 = getStackValue(current);
        double java2DValue0 = rangeAxis.valueToJava2D(
                value0, dataArea, plot.getRangeAxisEdge());
        double java2DValue1 = rangeAxis.valueToJava2D(
                value1, dataArea, plot.getRangeAxisEdge());

        Shape[] faces = createHorizontalBlock(
                barX, barWidth, java2DValue0, java2DValue1, inverted);
        drawHorizontalBlock(g2, faces, series, column);

        Shape frontFace = faces[5];
        itemLabels.add(new HorizontalItemLabelInfo(
                series, frontFace.getBounds2D(), value0 < getBase()));
        addHorizontalBlockEntity(
                state, dataset, series, column, frontFace);
    }

    drawHorizontalItemLabels(
            itemLabels, g2, dataset, column, plot);
}

private int getStackSeriesIndex(Object[] previous, Object[] current) {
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

private void drawHorizontalBlock(Graphics2D g2, Shape[] faces,
        int series, int column) {

    Paint fillPaint = getItemPaint(series, column);
    Paint darkPaint = fillPaint;
    if (fillPaint instanceof Color) {
        darkPaint = ((Color) fillPaint).darker();
    }

    boolean drawOutlines = isDrawBarOutline();
    Paint outlinePaint = fillPaint;
    if (drawOutlines) {
        outlinePaint = getItemOutlinePaint(series, column);
        g2.setStroke(getItemOutlineStroke(series, column));
    }

    for (int face = 0; face < faces.length; face++) {
        g2.setPaint(face == faces.length - 1 ? fillPaint : darkPaint);
        g2.fill(faces[face]);

        if (drawOutlines) {
            g2.setPaint(outlinePaint);
            g2.draw(faces[face]);
        }
    }
}

private void addHorizontalBlockEntity(CategoryItemRendererState state,
        CategoryDataset dataset, int series, int column, Shape face) {

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, series, column, face);
    }
}

private void drawHorizontalItemLabels(List itemLabels, Graphics2D g2,
        CategoryDataset dataset, int column, CategoryPlot plot) {

    for (int i = 0; i < itemLabels.size(); i++) {
        HorizontalItemLabelInfo info
                = (HorizontalItemLabelInfo) itemLabels.get(i);
        CategoryItemLabelGenerator generator
                = getItemLabelGenerator(info.series, column);

        if (generator != null
                && isItemLabelVisible(info.series, column)) {
            drawItemLabel(g2, dataset, info.series, column, plot,
                    generator, info.bar, info.negative);
        }
    }
}