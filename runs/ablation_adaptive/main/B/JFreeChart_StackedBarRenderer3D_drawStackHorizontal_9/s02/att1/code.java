protected void drawStackHorizontal(List<Object[]> values, Comparable category,
            Graphics2D g2, CategoryItemRendererState state,
            Rectangle2D dataArea, CategoryPlot plot,
            CategoryAxis domainAxis, ValueAxis rangeAxis,
            CategoryDataset dataset) {

        int column = dataset.getColumnIndex(category);
        double barX0 = calculateBarX0(domainAxis, dataArea, plot, column, state);
        double barW = state.getBarWidth();

        List<Object[]> itemLabelList = new ArrayList<>();

        drawBlocks(values, g2, state, dataArea, plot, rangeAxis, column, barX0, barW, itemLabelList);

        drawItemLabels(itemLabelList, g2, dataset, plot, column);
    }

    private double calculateBarX0(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, int column, CategoryItemRendererState state) {
        return domainAxis.getCategoryMiddle(column, dataset.getColumnCount(), dataArea, plot.getDomainAxisEdge())
                - state.getBarWidth() / 2.0;
    }

    private void drawBlocks(List<Object[]> values, Graphics2D g2, CategoryItemRendererState state, Rectangle2D dataArea, CategoryPlot plot, ValueAxis rangeAxis, int column, double barX0, double barW, List<Object[]> itemLabelList) {
        boolean inverted = rangeAxis.isInverted();
        int blockCount = values.size() - 1;
        for (int k = 0; k < blockCount; k++) {
            int index = (inverted ? blockCount - k - 1 : k);
            Object[] prev = values.get(index);
            Object[] curr = values.get(index + 1);
            int series = calculateSeries(prev, curr);

            double vv0 = calculateValueToJava2D(prev, rangeAxis, dataArea, plot);
            double vv1 = calculateValueToJava2D(curr, rangeAxis, dataArea, plot);

            Shape[] faces = createHorizontalBlock(barX0, barW, vv0, vv1, inverted);
            drawFaces(faces, g2, series, column);

            itemLabelList.add(new Object[] {series, faces[5].getBounds2D(), isNegative(prev)});

            addEntity(state, dataset, series, column, faces);
        }
    }

    private int calculateSeries(Object[] prev, Object[] curr) {
        if (curr[0] == null) {
            return -((Integer) prev[0]) - 1;
        } else {
            int series = ((Integer) curr[0]);
            if (series < 0) {
                return -((Integer) prev[0]) - 1;
            } else {
                return series;
            }
        }
    }

    private double calculateValueToJava2D(Object[] value, ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot) {
        double v = ((Double) value[1]);
        return rangeAxis.valueToJava2D(v, dataArea, plot.getRangeAxisEdge());
    }

    private void drawFaces(Shape[] faces, Graphics2D g2, int series, int column) {
        Paint fillPaint = getItemPaint(series, column);
        Paint fillPaintDark = fillPaint instanceof Color ? ((Color) fillPaint).darker() : fillPaint;
        boolean drawOutlines = isDrawBarOutline();
        Paint outlinePaint = drawOutlines ? getItemOutlinePaint(series, column) : fillPaint;
        if (drawOutlines) {
            g2.setStroke(getItemOutlineStroke(series, column));
        }
        for (int f = 0; f < 6; f++) {
            g2.setPaint(f == 5 ? fillPaint : fillPaintDark);
            g2.fill(faces[f]);
            if (drawOutlines) {
                g2.setPaint(outlinePaint);
                g2.draw(faces[f]);
            }
        }
    }

    private boolean isNegative(Object[] value) {
        return ((Double) value[1]) < getBase();
    }

    private void addEntity(CategoryItemRendererState state, CategoryDataset dataset, int series, int column, Shape[] faces) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, series, column, faces[5]);
        }
    }

    private void drawItemLabels(List<Object[]> itemLabelList, Graphics2D g2, CategoryDataset dataset, CategoryPlot plot, int column) {
        for (Object[] record : itemLabelList) {
            int series = (int) record[0];
            Rectangle2D bar = (Rectangle2D) record[1];
            boolean neg = (boolean) record[2];
            CategoryItemLabelGenerator generator = getItemLabelGenerator(series, column);
            if (generator != null && isItemLabelVisible(series, column)) {
                drawItemLabel(g2, dataset, series, column, plot, generator, bar, neg);
            }
        }
    }