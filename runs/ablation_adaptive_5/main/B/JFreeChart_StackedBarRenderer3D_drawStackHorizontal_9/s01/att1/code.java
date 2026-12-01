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

    List labelRecords = new ArrayList();
    boolean inverted = rangeAxis.isInverted();
    int blockCount = values.size() - 1;

    for (int k = 0; k < blockCount; k++) {
        int index = inverted ? blockCount - k - 1 : k;
        Object[] previous = (Object[]) values.get(index);
        Object[] current = (Object[]) values.get(index + 1);

        int series = getSeriesIndex(previous, current);
        double value0 = getStackValue(previous);
        double value1 = getStackValue(current);
        double java2DValue0 = rangeAxis.valueToJava2D(value0, dataArea,
                plot.getRangeAxisEdge());
        double java2DValue1 = rangeAxis.valueToJava2D(value1, dataArea,
                plot.getRangeAxisEdge());

        Shape[] faces = createHorizontalBlock(barX, barWidth,
                java2DValue0, java2DValue1, inverted);
        drawHorizontalBlockFaces(g2, faces, series, column);

        Shape barFace = faces[5];
        labelRecords.add(new HorizontalLabelRecord(series,
                barFace.getBounds2D(), value0 < getBase()));
        addHorizontalBlockEntity(state, dataset, series, column, barFace);
    }

    drawHorizontalItemLabels(g2, dataset, plot, column, labelRecords);
}

private int getSeriesIndex(Object[] previous, Object[] current) {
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
    Paint shadedPaint = getDarkerPaint(fillPaint);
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

private Paint getDarkerPaint(Paint paint) {
    if (paint instanceof Color) {
        return ((Color) paint).darker();
    }
    return paint;
}

private void addHorizontalBlockEntity(CategoryItemRendererState state,
        CategoryDataset dataset, int series, int column, Shape barFace) {

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, series, column, barFace);
    }
}

private void drawHorizontalItemLabels(Graphics2D g2,
        CategoryDataset dataset, CategoryPlot plot, int column,
        List labelRecords) {

    for (int i = 0; i < labelRecords.size(); i++) {
        HorizontalLabelRecord record
                = (HorizontalLabelRecord) labelRecords.get(i);
        CategoryItemLabelGenerator generator
                = getItemLabelGenerator(record.series, column);

        if (generator != null
                && isItemLabelVisible(record.series, column)) {
            drawItemLabel(g2, dataset, record.series, column, plot,
                    generator, record.bar, record.negative);
        }
    }
}

private static class HorizontalLabelRecord {

    private final int series;
    private final Rectangle2D bar;
    private final boolean negative;

    HorizontalLabelRecord(int series, Rectangle2D bar, boolean negative) {
        this.series = series;
        this.bar = bar;
        this.negative = negative;
    }
}