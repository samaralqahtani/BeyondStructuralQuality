protected void drawStackHorizontal(List values, Comparable category,
        Graphics2D g2, CategoryItemRendererState state,
        Rectangle2D dataArea, CategoryPlot plot,
        CategoryAxis domainAxis, ValueAxis rangeAxis,
        CategoryDataset dataset) {

    final int column = dataset.getColumnIndex(category);
    final double barWidth = state.getBarWidth();
    final double barX = domainAxis.getCategoryMiddle(column,
            dataset.getColumnCount(), dataArea, plot.getDomainAxisEdge())
            - barWidth / 2.0;
    final boolean inverted = rangeAxis.isInverted();
    final int blockCount = values.size() - 1;
    final EntityCollection entities = state.getEntityCollection();
    final List itemLabels = new ArrayList();

    for (int block = 0; block < blockCount; block++) {
        int index = inverted ? blockCount - block - 1 : block;
        Object[] previous = (Object[]) values.get(index);
        Object[] current = (Object[]) values.get(index + 1);

        Integer previousSeries = (Integer) previous[0];
        Integer currentSeries = (Integer) current[0];
        int series;
        if (currentSeries == null || currentSeries.intValue() < 0) {
            series = -previousSeries.intValue() - 1;
        }
        else {
            series = currentSeries.intValue();
        }

        double previousValue = ((Double) previous[1]).doubleValue();
        double currentValue = ((Double) current[1]).doubleValue();
        double previousJava2D = rangeAxis.valueToJava2D(previousValue,
                dataArea, plot.getRangeAxisEdge());
        double currentJava2D = rangeAxis.valueToJava2D(currentValue,
                dataArea, plot.getRangeAxisEdge());

        Shape[] faces = createHorizontalBlock(barX, barWidth,
                previousJava2D, currentJava2D, inverted);

        Paint itemPaint = getItemPaint(series, column);
        Paint shadedPaint = itemPaint;
        if (itemPaint instanceof Color) {
            shadedPaint = ((Color) itemPaint).darker();
        }

        boolean drawOutlines = isDrawBarOutline();
        Paint outlinePaint = null;
        if (drawOutlines) {
            outlinePaint = getItemOutlinePaint(series, column);
            g2.setStroke(getItemOutlineStroke(series, column));
        }

        int frontFaceIndex = faces.length - 1;
        for (int faceIndex = 0; faceIndex < faces.length; faceIndex++) {
            g2.setPaint(faceIndex == frontFaceIndex
                    ? itemPaint : shadedPaint);
            g2.fill(faces[faceIndex]);

            if (drawOutlines) {
                g2.setPaint(outlinePaint);
                g2.draw(faces[faceIndex]);
            }
        }

        Shape frontFace = faces[frontFaceIndex];
        itemLabels.add(new Object[] {
            new Integer(series),
            frontFace.getBounds2D(),
            BooleanUtilities.valueOf(previousValue < getBase())
        });

        if (entities != null) {
            addItemEntity(entities, dataset, series, column, frontFace);
        }
    }

    for (int i = 0; i < itemLabels.size(); i++) {
        Object[] label = (Object[]) itemLabels.get(i);
        int series = ((Integer) label[0]).intValue();
        CategoryItemLabelGenerator generator =
                getItemLabelGenerator(series, column);

        if (generator != null && isItemLabelVisible(series, column)) {
            drawItemLabel(g2, dataset, series, column, plot, generator,
                    (Rectangle2D) label[1],
                    ((Boolean) label[2]).booleanValue());
        }
    }
}