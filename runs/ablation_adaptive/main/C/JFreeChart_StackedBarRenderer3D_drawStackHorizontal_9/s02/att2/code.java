protected void drawStackHorizontal(List values, Comparable category,
            Graphics2D g2, CategoryItemRendererState state,
            Rectangle2D dataArea, CategoryPlot plot,
            CategoryAxis domainAxis, ValueAxis rangeAxis,
            CategoryDataset dataset) {

        int column = dataset.getColumnIndex(category);
        double barX0 = domainAxis.getCategoryMiddle(column,
                dataset.getColumnCount(), dataArea, plot.getDomainAxisEdge())
                - state.getBarWidth() / 2.0;
        double barW = state.getBarWidth();

        List itemLabelList = new ArrayList();

        boolean inverted = rangeAxis.isInverted();
        int blockCount = values.size() - 1;
        for (int k = 0; k < blockCount; k++) {
            int index = (inverted ? blockCount - k - 1 : k);
            Object[] prev = (Object[]) values.get(index);
            Object[] curr = (Object[]) values.get(index + 1);
            int series = getSeries(prev, curr);
            double v0 = ((Double) prev[1]).doubleValue();
            double vv0 = rangeAxis.valueToJava2D(v0, dataArea,
                    plot.getRangeAxisEdge());

            double v1 = ((Double) curr[1]).doubleValue();
            double vv1 = rangeAxis.valueToJava2D(v1, dataArea,
                    plot.getRangeAxisEdge());

            Shape[] faces = createHorizontalBlock(barX0, barW, vv0, vv1,
                    inverted);
            Paint fillPaint = getItemPaint(series, column);
            Paint fillPaintDark = getDarkerPaint(fillPaint);
            boolean drawOutlines = isDrawBarOutline();
            Paint outlinePaint = drawOutlines ? getItemOutlinePaint(series, column) : fillPaint;
            if (drawOutlines) {
                g2.setStroke(getItemOutlineStroke(series, column));
            }
            drawFaces(g2, faces, fillPaint, fillPaintDark, outlinePaint, drawOutlines);

            itemLabelList.add(new Object[] {new Integer(series),
                    faces[5].getBounds2D(),
                    BooleanUtilities.valueOf(v0 < getBase())});

            EntityCollection entities = state.getEntityCollection();
            if (entities != null) {
                addItemEntity(entities, dataset, series, column, faces[5]);
            }

        }

        drawItemLabels(g2, dataset, plot, column, itemLabelList);
    }

    private int getSeries(Object[] prev, Object[] curr) {
        if (curr[0] == null) {
            return -((Integer) prev[0]).intValue() - 1;
        } else {
            int series = ((Integer) curr[0]).intValue();
            return series < 0 ? -((Integer) prev[0]).intValue() - 1 : series;
        }
    }

    private Paint getDarkerPaint(Paint fillPaint) {
        return fillPaint instanceof Color ? ((Color) fillPaint).darker() : fillPaint;
    }

    private void drawFaces(Graphics2D g2, Shape[] faces, Paint fillPaint, Paint fillPaintDark, Paint outlinePaint, boolean drawOutlines) {
        for (int f = 0; f < 6; f++) {
            g2.setPaint(f == 5 ? fillPaint : fillPaintDark);
            g2.fill(faces[f]);
            if (drawOutlines) {
                g2.setPaint(outlinePaint);
                g2.draw(faces[f]);
            }
        }
    }

    private void drawItemLabels(Graphics2D g2, CategoryDataset dataset, CategoryPlot plot, int column, List itemLabelList) {
        for (int i = 0; i < itemLabelList.size(); i++) {
            Object[] record = (Object[]) itemLabelList.get(i);
            int series = ((Integer) record[0]).intValue();
            Rectangle2D bar = (Rectangle2D) record[1];
            boolean neg = ((Boolean) record[2]).booleanValue();
            CategoryItemLabelGenerator generator
                    = getItemLabelGenerator(series, column);
            if (generator != null && isItemLabelVisible(series, column)) {
                drawItemLabel(g2, dataset, series, column, plot, generator,
                        bar, neg);
            }

        }
    }