protected void drawStackHorizontal(List<Object[]> values, Comparable category,
            Graphics2D g2, CategoryItemRendererState state,
            Rectangle2D dataArea, CategoryPlot plot,
            CategoryAxis domainAxis, ValueAxis rangeAxis,
            CategoryDataset dataset) {

        int column = dataset.getColumnIndex(category);
        double barX0 = domainAxis.getCategoryMiddle(column,
                dataset.getColumnCount(), dataArea, plot.getDomainAxisEdge())
                - state.getBarWidth() / 2.0;
        double barW = state.getBarWidth();

        List<ItemLabelPosition> itemLabelList = new ArrayList<>();

        boolean inverted = rangeAxis.isInverted();
        int blockCount = values.size() - 1;
        for (int k = 0; k < blockCount; k++) {
            int index = (inverted ? blockCount - k - 1 : k);
            Object[] prev = values.get(index);
            Object[] curr = values.get(index + 1);
            int series = getSeries(prev, curr);
            double vv0 = getJava2DValue(rangeAxis, dataArea, plot, (Double) prev[1]);
            double vv1 = getJava2DValue(rangeAxis, dataArea, plot, (Double) curr[1]);

            Shape[] faces = createHorizontalBlock(barX0, barW, vv0, vv1, inverted);
            Paint fillPaint = getItemPaint(series, column);
            Paint fillPaintDark = getDarkerPaint(fillPaint);
            boolean drawOutlines = isDrawBarOutline();
            Paint outlinePaint = drawOutlines ? getItemOutlinePaint(series, column) : fillPaint;
            if (drawOutlines) {
                g2.setStroke(getItemOutlineStroke(series, column));
            }
            drawFaces(g2, faces, fillPaint, fillPaintDark, drawOutlines, outlinePaint);

            itemLabelList.add(new ItemLabelPosition(series, faces[5].getBounds2D(), v0 < getBase()));

            EntityCollection entities = state.getEntityCollection();
            if (entities != null) {
                addItemEntity(entities, dataset, series, column, faces[5]);
            }
        }

        drawItemLabels(itemLabelList, g2, dataset, plot, column);
    }

    private int getSeries(Object[] prev, Object[] curr) {
        if (curr[0] == null) {
            return -((Integer) prev[0]).intValue() - 1;
        } else {
            int series = ((Integer) curr[0]).intValue();
            return series < 0 ? -((Integer) prev[0]).intValue() - 1 : series;
        }
    }

    private double getJava2DValue(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, Double value) {
        return rangeAxis.valueToJava2D(value, dataArea, plot.getRangeAxisEdge());
    }

    private Paint getDarkerPaint(Paint fillPaint) {
        return fillPaint instanceof Color ? ((Color) fillPaint).darker() : fillPaint;
    }

    private void drawFaces(Graphics2D g2, Shape[] faces, Paint fillPaint, Paint fillPaintDark, boolean drawOutlines, Paint outlinePaint) {
        for (int f = 0; f < 6; f++) {
            g2.setPaint(f == 5 ? fillPaint : fillPaintDark);
            g2.fill(faces[f]);
            if (drawOutlines) {
                g2.setPaint(outlinePaint);
                g2.draw(faces[f]);
            }
        }
    }

    private void drawItemLabels(List<ItemLabelPosition> itemLabelList, Graphics2D g2, CategoryDataset dataset, CategoryPlot plot, int column) {
        for (ItemLabelPosition record : itemLabelList) {
            int series = record.getSeries();
            Rectangle2D bar = record.getBar();
            boolean neg = record.isNegative();
            CategoryItemLabelGenerator generator = getItemLabelGenerator(series, column);
            if (generator != null && isItemLabelVisible(series, column)) {
                drawItemLabel(g2, dataset, series, column, plot, generator, bar, neg);
            }
        }
    }