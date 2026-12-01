private static final int FRONT_FACE_INDEX = 5;

private static final class HorizontalItemLabel {

    private final int series;
    private final Rectangle2D bar;
    private final boolean negative;

    private HorizontalItemLabel(int series, Rectangle2D bar,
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
    double barX = domainAxis.getCategoryMiddle(
            column,
            dataset.getColumnCount(),
            dataArea,
            plot.getDomainAxisEdge()) - barWidth / 2.0;

    List<HorizontalItemLabel> itemLabels
            = new ArrayList<HorizontalItemLabel>();
    EntityCollection entities = state.getEntityCollection();
    boolean inverted = rangeAxis.isInverted();
    int blockCount = values.size() - 1;

    for (int block = 0; block < blockCount; block++) {
        int valueIndex = inverted ? blockCount - block - 1 : block;
        Object[] previous = (Object[]) values.get(valueIndex);
        Object[] current = (Object[]) values.get(valueIndex + 1);

        int series = resolveSeries(previous, current);
        double previousValue = ((Number) previous[1]).doubleValue();
        double currentValue = ((Number) current[1]).doubleValue();

        double previousPosition = rangeAxis.valueToJava2D(
                previousValue, dataArea, plot.getRangeAxisEdge());
        double currentPosition = rangeAxis.valueToJava2D(
                currentValue, dataArea, plot.getRangeAxisEdge());

        Shape[] faces = createHorizontalBlock(
                barX, barWidth, previousPosition, currentPosition, inverted);

        drawHorizontalBlockFaces(g2, faces, series, column);

        Shape frontFace = faces[FRONT_FACE_INDEX];
        itemLabels.add(new HorizontalItemLabel(
                series,
                frontFace.getBounds2D(),
                previousValue < getBase()));

        if (entities != null) {
            addItemEntity(entities, dataset, series, column, frontFace);
        }
    }

    drawHorizontalItemLabels(
            g2, dataset, plot, column, itemLabels);
}

private int resolveSeries(Object[] previous, Object[] current) {
    Integer currentSeries = (Integer) current[0];
    if (currentSeries != null && currentSeries.intValue() >= 0) {
        return currentSeries.intValue();
    }

    return -((Integer) previous[0]).intValue() - 1;
}

private void drawHorizontalBlockFaces(Graphics2D g2, Shape[] faces,
        int series, int column) {

    Paint fillPaint = getItemPaint(series, column);
    Paint shadedPaint = createShadedPaint(fillPaint);
    boolean drawOutlines = isDrawBarOutline();
    Paint outlinePaint = null;

    if (drawOutlines) {
        outlinePaint = getItemOutlinePaint(series, column);
        g2.setStroke(getItemOutlineStroke(series, column));
    }

    for (int face = 0; face <= FRONT_FACE_INDEX; face++) {
        g2.setPaint(face == FRONT_FACE_INDEX ? fillPaint : shadedPaint);
        g2.fill(faces[face]);

        if (drawOutlines) {
            g2.setPaint(outlinePaint);
            g2.draw(faces[face]);
        }
    }
}

private Paint createShadedPaint(Paint paint) {
    if (paint instanceof Color) {
        return ((Color) paint).darker();
    }
    return paint;
}

private void drawHorizontalItemLabels(Graphics2D g2,
        CategoryDataset dataset, CategoryPlot plot, int column,
        List<HorizontalItemLabel> itemLabels) {

    for (HorizontalItemLabel itemLabel : itemLabels) {
        int series = itemLabel.series;
        CategoryItemLabelGenerator generator
                = getItemLabelGenerator(series, column);

        if (generator != null && isItemLabelVisible(series, column)) {
            drawItemLabel(
                    g2,
                    dataset,
                    series,
                    column,
                    plot,
                    generator,
                    itemLabel.bar,
                    itemLabel.negative);
        }
    }
}