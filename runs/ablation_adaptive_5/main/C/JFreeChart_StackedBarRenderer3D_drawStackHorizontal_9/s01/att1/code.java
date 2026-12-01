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

    List labels = new ArrayList();
    boolean inverted = rangeAxis.isInverted();
    int blockCount = values.size() - 1;

    for (int k = 0; k < blockCount; k++) {
        int index = inverted ? blockCount - k - 1 : k;
        Object[] previous = (Object[]) values.get(index);
        Object[] current = (Object[]) values.get(index + 1);

        int series = getSeriesIndex(previous, current);
        double v0 = getStackValue(previous);
        double v1 = getStackValue(current);
        double java2DV0 = rangeAxis.valueToJava2D(
                v0, dataArea, plot.getRangeAxisEdge());
        double java2DV1 = rangeAxis.valueToJava2D(
                v1, dataArea, plot.getRangeAxisEdge());

        Shape[] faces = createHorizontalBlock(
                barX, barWidth, java2DV0, java2DV1, inverted);

        drawHorizontalBlock(g2, faces, series, column);
        labels.add(new HorizontalItemLabelInfo(
                series, faces[5].getBounds2D(), v0 < getBase()));
        addHorizontalBlockEntity(
                state, dataset, series, column, faces[5]);
    }

    drawHorizontalItemLabels(g2, labels, dataset, column, plot);
}

private int getSeriesIndex(Object[] previous, Object[] current) {
    if (current[0] == null) {
        return -((Integer) previous[0]).intValue() - 1;
    }

    int series = ((Integer) current[0]).intValue();
    if (series < 0) {
        return -((Integer) previous[0]).intValue() - 1;
    }
    return series;
}

private double getStackValue(Object[] value) {
    return ((Double) value[1]).doubleValue();
}

private void drawHorizontalBlock(Graphics2D g2, Shape[] faces,
        int series, int column) {

    Paint fillPaint = getItemPaint(series, column);
    Paint sidePaint = fillPaint;
    if (fillPaint instanceof Color) {
        sidePaint = ((Color) fillPaint).darker();
    }

    boolean drawOutlines = isDrawBarOutline();
    Paint outlinePaint = null;
    if (drawOutlines) {
        outlinePaint = getItemOutlinePaint(series, column);
        g2.setStroke(getItemOutlineStroke(series, column));
    }

    int frontFace = faces.length - 1;
    for (int i = 0; i < faces.length; i++) {
        g2.setPaint(i == frontFace ? fillPaint : sidePaint);
        g2.fill(faces[i]);

        if (drawOutlines) {
            g2.setPaint(outlinePaint);
            g2.draw(faces[i]);
        }
    }
}

private void addHorizontalBlockEntity(CategoryItemRendererState state,
        CategoryDataset dataset, int series, int column, Shape area) {

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, series, column, area);
    }
}

private void drawHorizontalItemLabels(Graphics2D g2, List labels,
        CategoryDataset dataset, int column, CategoryPlot plot) {

    for (int i = 0; i < labels.size(); i++) {
        HorizontalItemLabelInfo label
                = (HorizontalItemLabelInfo) labels.get(i);
        CategoryItemLabelGenerator generator
                = getItemLabelGenerator(label.series, column);

        if (generator != null
                && isItemLabelVisible(label.series, column)) {
            drawItemLabel(g2, dataset, label.series, column, plot,
                    generator, label.area, label.negative);
        }
    }
}

private static class HorizontalItemLabelInfo {

    private final int series;
    private final Rectangle2D area;
    private final boolean negative;

    HorizontalItemLabelInfo(int series, Rectangle2D area, boolean negative) {
        this.series = series;
        this.area = area;
        this.negative = negative;
    }
}