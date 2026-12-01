protected void drawStackHorizontal(List values, Comparable category,
            Graphics2D g2, CategoryItemRendererState state,
            Rectangle2D dataArea, CategoryPlot plot,
            CategoryAxis domainAxis, ValueAxis rangeAxis,
            CategoryDataset dataset) {

        int column = dataset.getColumnIndex(category);
        double barX0 = calculateBarX0(domainAxis, dataArea, plot, state, column, dataset);
        double barW = state.getBarWidth();

        List itemLabelList = new ArrayList();

        boolean inverted = rangeAxis.isInverted();
        int blockCount = values.size() - 1;
        for (int k = 0; k < blockCount; k++) {
            int index = calculateIndex(inverted, blockCount, k);
            int series = calculateSeries(values, index);
            double vv0 = calculateValue(rangeAxis, dataArea, plot, values, index);
            double vv1 = calculateValue(rangeAxis, dataArea, plot, values, index + 1);

            Shape[] faces = createHorizontalBlock(barX0, barW, vv0, vv1, inverted);
            Paint fillPaint = getItemPaint(series, column);
            Paint fillPaintDark = getDarkerPaint(fillPaint);
            boolean drawOutlines = isDrawBarOutline();
            Paint outlinePaint = getOutlinePaint(drawOutlines, fillPaint, series, column, g2);
            drawFaces(g2, faces, fillPaint, fillPaintDark, drawOutlines, outlinePaint);

            itemLabelList.add(new Object[] {new Integer(series), faces[5].getBounds2D(), BooleanUtilities.valueOf(vv0 < getBase())});
            addEntity(state, dataset, series, column, faces);
        }

        drawItemLabels(itemLabelList, g2, dataset, plot, column);
    }

    private double calculateBarX0(CategoryAxis domainAxis, Rectangle2D dataArea, CategoryPlot plot, CategoryItemRendererState state, int column, CategoryDataset dataset) {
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

    private double calculateValue(ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, List values, int index) {
        double v = ((Double) ((Object[]) values.get(index))[1]).doubleValue();
        return rangeAxis.valueToJava2D(v, dataArea, plot.getRangeAxisEdge());
    }

    private Paint getDarkerPaint(Paint fillPaint) {
        return fillPaint instanceof Color ? ((Color) fillPaint).darker() : fillPaint;
    }

    private Paint getOutlinePaint(boolean drawOutlines, Paint fillPaint, int series, int column, Graphics2D g2) {
        if (drawOutlines) {
            g2.setStroke(getItemOutlineStroke(series, column));
            return getItemOutlinePaint(series, column);
        }
        return fillPaint;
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

    private void addEntity(CategoryItemRendererState state, CategoryDataset dataset, int series, int column, Shape[] faces) {
        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            addItemEntity(entities, dataset, series, column, faces[5]);
        }
    }

    private void drawItemLabels(List itemLabelList, Graphics2D g2, CategoryDataset dataset, CategoryPlot plot, int column) {
        for (int i = 0; i < itemLabelList.size(); i++) {
            Object[] record = (Object[]) itemLabelList.get(i);
            int series = ((Integer) record[0]).intValue();
            Rectangle2D bar = (Rectangle2D) record[1];
            boolean neg = ((Boolean) record[2]).booleanValue();
            CategoryItemLabelGenerator generator = getItemLabelGenerator(series, column);
            if (generator != null && isItemLabelVisible(series, column)) {
                drawItemLabel(g2, dataset, series, column, plot, generator, bar, neg);
            }
        }
    }