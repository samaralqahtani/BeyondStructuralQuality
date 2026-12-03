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

    // a list to store the series index and bar region, so we can draw
    // all the labels at the end...
    List itemLabelList = new ArrayList();

    // draw the blocks
    boolean inverted = rangeAxis.isInverted();
    int blockCount = values.size() - 1;
    
    // Draw blocks
    drawBlocks(values, g2, state, dataArea, plot, column, barX0, barW, 
               inverted, blockCount, itemLabelList, dataset);
    
    // Draw labels
    drawLabels(itemLabelList, g2, dataset, plot);
}

private void drawBlocks(List values, Graphics2D g2, CategoryItemRendererState state,
                       Rectangle2D dataArea, CategoryPlot plot, int column,
                       double barX0, double barW, boolean inverted, 
                       int blockCount, List itemLabelList, CategoryDataset dataset) {
    
    for (int k = 0; k < blockCount; k++) {
        int index = (inverted ? blockCount - k - 1 : k);
        Object[] prev = (Object[]) values.get(index);
        Object[] curr = (Object[]) values.get(index + 1);
        
        SeriesInfo seriesInfo = extractSeriesInfo(prev, curr);
        int series = seriesInfo.series;
        
        double v0 = ((Double) prev[1]).doubleValue();
        double vv0 = plot.getRangeAxis().valueToJava2D(v0, dataArea,
                plot.getRangeAxisEdge());

        double v1 = ((Double) curr[1]).doubleValue();
        double vv1 = plot.getRangeAxis().valueToJava2D(v1, dataArea,
                plot.getRangeAxisEdge());

        drawBlock(g2, state, plot, column, series, barX0, barW, vv0, vv1, 
                  inverted, itemLabelList, v0, dataset);
    }
}

private SeriesInfo extractSeriesInfo(Object[] prev, Object[] curr) {
    int series = 0;
    if (curr[0] == null) {
        series = -((Integer) prev[0]).intValue() - 1;
    }
    else {
        series = ((Integer) curr[0]).intValue();
        if (series < 0) {
            series = -((Integer) prev[0]).intValue() - 1;
        }
    }
    return new SeriesInfo(series);
}

private void drawBlock(Graphics2D g2, CategoryItemRendererState state,
                      CategoryPlot plot, int column, int series,
                      double barX0, double barW, double vv0, double vv1,
                      boolean inverted, List itemLabelList, double v0,
                      CategoryDataset dataset) {
    
    Shape[] faces = createHorizontalBlock(barX0, barW, vv0, vv1, inverted);
    
    Paint fillPaint = getItemPaint(series, column);
    Paint fillPaintDark = getDarkerPaint(fillPaint);
    
    boolean drawOutlines = isDrawBarOutline();
    Paint outlinePaint = fillPaint;
    
    if (drawOutlines) {
        outlinePaint = getItemOutlinePaint(series, column);
        g2.setStroke(getItemOutlineStroke(series, column));
    }
    
    drawFaces(g2, faces, fillPaint, fillPaintDark, drawOutlines, outlinePaint);
    
    itemLabelList.add(new Object[] {new Integer(series),
            faces[5].getBounds2D(),
            BooleanUtilities.valueOf(v0 < getBase())});

    // add an item entity, if this information is being collected
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, dataset, series, column, faces[5]);
    }
}

private Paint getDarkerPaint(Paint paint) {
    Paint result = paint;
    if (paint instanceof Color) {
        result = ((Color) paint).darker();
    }
    return result;
}

private void drawFaces(Graphics2D g2, Shape[] faces, Paint fillPaint, 
                      Paint fillPaintDark, boolean drawOutlines, Paint outlinePaint) {
    
    for (int f = 0; f < 6; f++) {
        if (f == 5) {
            g2.setPaint(fillPaint);
        }
        else {
            g2.setPaint(fillPaintDark);
        }
        g2.fill(faces[f]);
        if (drawOutlines) {
            g2.setPaint(outlinePaint);
            g2.draw(faces[f]);
        }
    }
}

private void drawLabels(List itemLabelList, Graphics2D g2, 
                       CategoryDataset dataset, CategoryPlot plot) {
    
    for (int i = 0; i < itemLabelList.size(); i++) {
        Object[] record = (Object[]) itemLabelList.get(i);
        int series = ((Integer) record[0]).intValue();
        Rectangle2D bar = (Rectangle2D) record[1];
        boolean neg = ((Boolean) record[2]).booleanValue();
        CategoryItemLabelGenerator generator
                = getItemLabelGenerator(series, dataset.getColumnIndex(record[0]));
        if (generator != null && isItemLabelVisible(series, dataset.getColumnIndex(record[0]))) {
            drawItemLabel(g2, dataset, series, dataset.getColumnIndex(record[0]), plot, generator,
                    bar, neg);
        }
    }
}

private static class SeriesInfo {
    final int series;
    
    SeriesInfo(int series) {
        this.series = series;
    }
}