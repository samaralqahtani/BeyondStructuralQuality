protected void drawStackHorizontal(List values, Comparable category,
            Graphics2D g2, CategoryItemRendererState state,
            Rectangle2D dataArea, CategoryPlot plot,
            CategoryAxis domainAxis, ValueAxis rangeAxis,
            CategoryDataset dataset) {

        int column = dataset.getColumnIndex(category);
        double barX0 = calculateBarX0(domainAxis, column, dataset, dataArea, plot, state);
        double barW = state.getBarWidth();

        List itemLabelList = new ArrayList();
        boolean inverted = rangeAxis.isInverted();
        int blockCount = values.size() - 1;
        for (int k = 0; k < blockCount; k++) {
            int index = calculateIndex(inverted, blockCount, k);
            int series = calculateSeries(values, index);
            double vv0 = calculateValueToJava2D(values, index, rangeAxis, dataArea, plot);
            double vv1 = calculateValueToJava2D(values, index + 1, rangeAxis, dataArea, plot);

            Shape[] faces = createHorizontalBlock(barX0, barW, vv0, vv1, inverted);
            Paint[] paints = calculatePaints(series, column, faces, g2);
            drawFaces(faces, paints, g2);

            itemLabelList.add(new Object[] {new Integer(series),
                    faces[5].getBounds2D(),
                    BooleanUtilities.valueOf(vv0 < getBase())});

            addEntity(state, dataset, series, column, faces);
        }

        drawItemLabels(itemLabelList, g2, dataset, column, plot);
    }

    private double calculateBarX0(CategoryAxis domainAxis, int column, CategoryDataset dataset, Rectangle2D dataArea, CategoryPlot plot, CategoryItemRendererState state) {
        return domainAxis.getCategoryMiddle(column, dataset.getColumnCount(), dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
    }

    private int calculateIndex(boolean inverted, int blockCount, int k) {
        return inverted ? blockCount - k - 1 : k;
    }

    private int calculateSeries(List values, int index) {
        Object[] prev = (Object[]) values.get(index);
        Object[] curr = (Object[]) values.get(index + 1);
        if (curr[0] == null) {
            return -((Integer) prev[0]).intValue() - 1;
        } else {
            int series = ((Integer) curr[0]).intValue();
            return series < 0 ? -((Integer) prev[0]).intValue() - 1 : series;
        }
    }

    private double calculateValueToJava2D(List values, int index, ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot) {
        double v = ((Double) ((Object[]) values.get(index))[1]).doubleValue();
        return rangeAxis.valueToJava2D(v, dataArea, plot.getRangeAxisEdge());
    }

    private Paint[] calculatePaints(int series, int column, Shape[] faces, Graphics2D g2) {
        Paint fillPaint = getItemPaint(series, column);
        Paint fillPaintDark = fillPaint instanceof Color ? ((Color) fillPaint).darker() : fillPaint;
        Paint outlinePaint = isDrawBarOutline() ? getItemOutlinePaint(series, column) : fillPaint;
        if (isDrawBarOutline()) {
            g2.setStroke(getItemOutlineStroke(series, column));
        }
        return new Paint[] {fillPaint, fillPaintDark, outlinePaint};
    }

    private void drawFaces(Shape[] faces, Paint[] paints, Graphics2D g2) {
        for (int f = 0; f < 6; f++) {
            g2.setPaint(f == 5 ? paints[0] : paints[1]);
            g2.fill(faces[f]);
            if (isDrawBarOutline()) {
                g2.setPaint(paints[2]);
                g2.draw(faces[f]);
            }
        }
    }

    private void addEntity(CategoryItemRendererState state, CategoryDataset dataset, int series, int column, Shape[] faces) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, series, column, faces[5]);
        }
    }

    private void drawItemLabels(List itemLabelList, Graphics2D g2, CategoryDataset dataset, int column, CategoryPlot plot) {
        for (Object o : itemLabelList) {
            Object[] record = (Object[]) o;
            int series = ((Integer) record[0]).intValue();
            Rectangle2D bar = (Rectangle2D) record[1];
            boolean neg = ((Boolean) record[2]).booleanValue();
            CategoryItemLabelGenerator generator = getItemLabelGenerator(series, column);
            if (generator != null && isItemLabelVisible(series, column)) {
                drawItemLabel(g2, dataset, series, column, plot, generator, bar, neg);
            }
        }
    }