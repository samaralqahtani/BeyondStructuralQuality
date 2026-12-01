protected void drawStackHorizontal(List<Object[]> values, Comparable category,
            Graphics2D g2, CategoryItemRendererState state,
            Rectangle2D dataArea, CategoryPlot plot,
            CategoryAxis domainAxis, ValueAxis rangeAxis,
            CategoryDataset dataset) {

        int column = dataset.getColumnIndex(category);
        double barX0 = calculateBarX0(domainAxis, dataArea, plot, state, column, dataset.getColumnCount());
        double barW = state.getBarWidth();

        List<Object[]> itemLabelList = new ArrayList<>();

        boolean inverted = rangeAxis.isInverted();
        int blockCount = values.size() - 1;
        for (int k = 0; k < blockCount; k++) {
            int index = calculateIndex(inverted, blockCount, k);
            int series = calculateSeries(values, index);
            double vv0 = calculateValue(rangeAxis, dataArea, plot, values, index);
            double vv1 = calculateValue(rangeAxis, dataArea, plot, values, index + 1);

            Shape[] faces = createHorizontalBlock(barX0, barW, vv0, vv1, inverted);
            Paint[] paints = calculatePaints(series, column, faces);
            drawFaces(g2, faces, paints, isDrawBarOutline());

            itemLabelList.add(new Object[] {series, faces[5].getBounds2D(), v0 < getBase()});

            EntityCollection entities = state.getEntityCollection();
            if (entities != null) {
                addItemEntity(entities, dataset, series, column, faces[5]);
            }
        }

        drawItemLabels(g2, dataset, plot, column, itemLabelList);
    }

    private double calculateBarX0(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, CategoryItemRendererState state, int column, int columnCount) {
        return domainAxis.getCategoryMiddle(column, columnCount, dataArea, plot.getDomainAxisEdge()) - state.getBarWidth() / 2.0;
    }

    private int calculateIndex(boolean inverted, int blockCount, int k) {
        return inverted ? blockCount - k - 1 : k;
    }

    private int calculateSeries(List<Object[]> values, int index) {
        Object[] prev = values.get(index);
        Object[] curr = values.get(index + 1);
        if (curr[0] == null) {
            return -((Integer) prev[0]).intValue() - 1;
        } else {
            int series = ((Integer) curr[0]).intValue();
            return series < 0 ? -((Integer) prev[0]).intValue() - 1 : series;
        }
    }

    private double calculateValue(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, List<Object[]> values, int index) {
        double v = ((Double) values.get(index)[1]).doubleValue();
        return rangeAxis.valueToJava2D(v, dataArea, plot.getRangeAxisEdge());
    }

    private Paint[] calculatePaints(int series, int column, Shape[] faces) {
        Paint fillPaint = getItemPaint(series, column);
        Paint fillPaintDark = fillPaint instanceof Color ? ((Color) fillPaint).darker() : fillPaint;
        Paint outlinePaint = isDrawBarOutline() ? getItemOutlinePaint(series, column) : fillPaint;
        return new Paint[] {fillPaint, fillPaintDark, outlinePaint};
    }

    private void drawFaces(Graphics2D g2, Shape[] faces, Paint[] paints, boolean drawOutlines) {
        for (int f = 0; f < 6; f++) {
            g2.setPaint(f == 5 ? paints[0] : paints[1]);
            g2.fill(faces[f]);
            if (drawOutlines) {
                g2.setPaint(paints[2]);
                g2.draw(faces[f]);
            }
        }
    }

    private void drawItemLabels(Graphics2D g2, CategoryDataset dataset, CategoryPlot plot, int column, List<Object[]> itemLabelList) {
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