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

    List<StackItemLabel> labels = new ArrayList<StackItemLabel>();
    boolean inverted = rangeAxis.isInverted();
    int blockCount = values.size() - 1;

    for (int block = 0; block < blockCount; block++) {
        int index = inverted ? blockCount - block - 1 : block;
        Object[] previous = (Object[]) values.get(index);
        Object[] current = (Object[]) values.get(index + 1);

        int series = resolveSeries(previous, current);
        double startValue = ((Double) previous[1]).doubleValue();
        double endValue = ((Double) current[1]).doubleValue();

        double start = rangeAxis.valueToJava2D(
                startValue, dataArea, plot.getRangeAxisEdge());
        double end = rangeAxis.valueToJava2D(
                endValue, dataArea, plot.getRangeAxisEdge());

        Shape[] faces = createHorizontalBlock(
                barX, barWidth, start, end, inverted);

        drawHorizontalBlock(g2, faces, series, column);
        labels.add(new StackItemLabel(
                series, faces[5].getBounds2D(), startValue < getBase()));

        addHorizontalBlockEntity(
                state, dataset, series, column, faces[5]);
    }

    drawStackItemLabels(g2, dataset, plot, column, labels);
}

private int resolveSeries(Object[] previous, Object[] current) {
    if (current[0] == null) {
        return -((Integer) previous[0]).intValue() - 1;
    }

    int series = ((Integer) current[0]).intValue();
    return series < 0
            ? -((Integer) previous[0]).intValue() - 1
            : series;
}

private void drawHorizontalBlock(Graphics2D g2, Shape[] faces,
        int series, int column) {

    Paint fillPaint = getItemPaint(series, column);
    Paint shadedPaint = createShadedPaint(fillPaint);
    boolean drawOutlines = isDrawBarOutline();
    Paint outlinePaint = null;

    if (drawOutlines) {
        outlinePaint = getItemOutlinePaint(series, column);
        g2.setStroke(getItemOutlineStroke(series, column));
    }

    for (int face = 0; face < faces.length; face++) {
        g2.setPaint(face == faces.length - 1 ? fillPaint : shadedPaint);
        g2.fill(faces[face]);

        if (drawOutlines) {
            g2.setPaint(outlinePaint);
            g2.draw(faces[face]);
        }
    }
}

private Paint createShadedPaint(Paint paint) {
    return paint instanceof Color ? ((Color) paint).darker() : paint;
}

private void addHorizontalBlockEntity(CategoryItemRendererState state,
        CategoryDataset dataset, int series, int column, Shape area) {

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, series, column, area);
    }
}

private void drawStackItemLabels(Graphics2D g2, CategoryDataset dataset,
        CategoryPlot plot, int column, List<StackItemLabel> labels) {

    for (StackItemLabel label : labels) {
        CategoryItemLabelGenerator generator =
                getItemLabelGenerator(label.series, column);

        if (generator != null
                && isItemLabelVisible(label.series, column)) {
            drawItemLabel(
                    g2,
                    dataset,
                    label.series,
                    column,
                    plot,
                    generator,
                    label.bounds,
                    label.negative);
        }
    }
}

private static final class StackItemLabel {

    private final int series;
    private final Rectangle2D bounds;
    private final boolean negative;

    private StackItemLabel(int series, Rectangle2D bounds,
            boolean negative) {
        this.series = series;
        this.bounds = bounds;
        this.negative = negative;
    }
}