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

        Integer currentSeries = (Integer) current[0];
        int series;
        if (currentSeries == null || currentSeries.intValue() < 0) {
            series = -((Integer) previous[0]).intValue() - 1;
        }
        else {
            series = currentSeries.intValue();
        }

        double value0 = ((Double) previous[1]).doubleValue();
        double value1 = ((Double) current[1]).doubleValue();
        double java2DValue0 = rangeAxis.valueToJava2D(value0, dataArea,
                plot.getRangeAxisEdge());
        double java2DValue1 = rangeAxis.valueToJava2D(value1, dataArea,
                plot.getRangeAxisEdge());

        Shape[] faces = createHorizontalBlock(barX, barWidth,
                java2DValue0, java2DValue1, inverted);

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

        int frontFaceIndex = faces.length - 1;
        for (int faceIndex = 0; faceIndex < faces.length; faceIndex++) {
            Shape face = faces[faceIndex];
            g2.setPaint(faceIndex == frontFaceIndex
                    ? fillPaint : shadedPaint);
            g2.fill(face);

            if (drawOutlines) {
                g2.setPaint(outlinePaint);
                g2.draw(face);
            }
        }

        Shape frontFace = faces[frontFaceIndex];
        itemLabels.add(new Object[] {
            new Integer(series),
            frontFace.getBounds2D(),
            BooleanUtilities.valueOf(value0 < getBase())
        });

        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, series, column, frontFace);
        }
    }

    for (int i = 0; i < itemLabels.size(); i++) {
        Object[] itemLabel = (Object[]) itemLabels.get(i);
        int series = ((Integer) itemLabel[0]).intValue();
        Rectangle2D bar = (Rectangle2D) itemLabel[1];
        boolean negative = ((Boolean) itemLabel[2]).booleanValue();

        CategoryItemLabelGenerator generator =
                getItemLabelGenerator(series, column);
        if (generator != null && isItemLabelVisible(series, column)) {
            drawItemLabel(g2, dataset, series, column, plot, generator,
                    bar, negative);
        }
    }
}