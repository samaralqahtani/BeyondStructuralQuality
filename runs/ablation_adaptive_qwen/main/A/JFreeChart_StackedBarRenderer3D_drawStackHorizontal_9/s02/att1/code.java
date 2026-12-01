protected void drawStackHorizontal(List values, Comparable category,
        Graphics2D g2, CategoryItemRendererState state,
        Rectangle2D dataArea, CategoryPlot plot,
        CategoryAxis domainAxis, ValueAxis rangeAxis,
        CategoryDataset dataset) {

    StackHorizontalContext context = new StackHorizontalContext(
        values, category, g2, state, dataArea, plot, 
        domainAxis, rangeAxis, dataset
    );
    
    List itemLabelList = new ArrayList();
    boolean inverted = rangeAxis.isInverted();
    int blockCount = values.size() - 1;

    for (int k = 0; k < blockCount; k++) {
        processBlock(context, itemLabelList, inverted, k, blockCount);
    }

    drawItemLabels(g2, dataset, plot, itemLabelList);
}

private void processBlock(StackHorizontalContext context, List itemLabelList, 
        boolean inverted, int k, int blockCount) {
    
    int index = getIndex(inverted, k, blockCount);
    BlockData blockData = createBlockData(context.values, index);
    
    double[] convertedValues = convertValuesToJava2D(
        context.rangeAxis, context.dataArea, context.plot, 
        blockData.v0, blockData.v1
    );
    
    Shape[] faces = createHorizontalBlock(
        context.barX0, context.barW, 
        convertedValues[0], convertedValues[1], 
        context.inverted
    );
    
    SeriesPaintInfo paintInfo = createSeriesPaintInfo(
        context.state, blockData.series, context.column
    );
    
    drawBlockFaces(context.g2, faces, paintInfo);
    
    Rectangle2D barBounds = faces[5].getBounds2D();
    itemLabelList.add(new Object[] {
        new Integer(blockData.series), 
        barBounds,
        BooleanUtilities.valueOf(blockData.v0 < getBase())
    });
    
    // Add item entity if collecting
    EntityCollection entities = context.state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, context.dataset, blockData.series, 
                     context.column, faces[5]);
    }
}

private int getIndex(boolean inverted, int k, int blockCount) {
    return inverted ? blockCount - k - 1 : k;
}

private BlockData createBlockData(List values, int index) {
    Object[] prev = (Object[]) values.get(index);
    Object[] curr = (Object[]) values.get(index + 1);
    
    int series = extractSeries(prev, curr);
    double v0 = ((Double) prev[1]).doubleValue();
    double v1 = ((Double) curr[1]).doubleValue();
    
    return new BlockData(series, v0, v1);
}

private int extractSeries(Object[] prev, Object[] curr) {
    if (curr[0] == null) {
        return -((Integer) prev[0]).intValue() - 1;
    }
    
    int series = ((Integer) curr[0]).intValue();
    if (series < 0) {
        series = -((Integer) prev[0]).intValue() - 1;
    }
    return series;
}

private double[] convertValuesToJava2D(ValueAxis rangeAxis, 
        Rectangle2D dataArea, CategoryPlot plot, double v0, double v1) {
    
    double vv0 = rangeAxis.valueToJava2D(v0, dataArea, plot.getRangeAxisEdge());
    double vv1 = rangeAxis.valueToJava2D(v1, dataArea, plot.getRangeAxisEdge());
    return new double[]{vv0, vv1};
}

private SeriesPaintInfo createSeriesPaintInfo(CategoryItemRendererState state, 
        int series, int column) {
    
    Paint fillPaint = getItemPaint(series, column);
    Paint fillPaintDark = fillPaint;
    if (fillPaintDark instanceof Color) {
        fillPaintDark = ((Color) fillPaint).darker();
    }
    
    boolean drawOutlines = isDrawBarOutline();
    Paint outlinePaint = fillPaint;
    if (drawOutlines) {
        outlinePaint = getItemOutlinePaint(series, column);
    }
    
    return new SeriesPaintInfo(fillPaint, fillPaintDark, 
                              outlinePaint, drawOutlines);
}

private void drawBlockFaces(Graphics2D g2, Shape[] faces, SeriesPaintInfo paintInfo) {
    Stroke originalStroke = g2.getStroke();
    
    if (paintInfo.drawOutlines) {
        g2.setStroke(getItemOutlineStroke(0, 0)); // series and column needed
    }
    
    for (int f = 0; f < 6; f++) {
        Paint paint = (f == 5) ? paintInfo.fillPaint : paintInfo.fillPaintDark;
        g2.setPaint(paint);
        g2.fill(faces[f]);
        
        if (paintInfo.drawOutlines) {
            g2.setPaint(paintInfo.outlinePaint);
            g2.draw(faces[f]);
        }
    }
    
    g2.setStroke(originalStroke);
}

private void drawItemLabels(Graphics2D g2, CategoryDataset dataset, 
        CategoryPlot plot, List itemLabelList) {
    
    for (int i = 0; i < itemLabelList.size(); i++) {
        Object[] record = (Object[]) itemLabelList.get(i);
        int series = ((Integer) record[0]).intValue();
        Rectangle2D bar = (Rectangle2D) record[1];
        boolean neg = ((Boolean) record[2]).booleanValue();
        
        CategoryItemLabelGenerator generator = 
            getItemLabelGenerator(series, 0); // column needed
        
        if (generator != null && isItemLabelVisible(series, 0)) { // column needed
            drawItemLabel(g2, dataset, series, 0, plot, generator, bar, neg);
        }
    }
}

// Helper classes to encapsulate data
private static class StackHorizontalContext {
    final List values;
    final Graphics2D g2;
    final CategoryItemRendererState state;
    final Rectangle2D dataArea;
    final CategoryPlot plot;
    final CategoryAxis domainAxis;
    final ValueAxis rangeAxis;
    final CategoryDataset dataset;
    final double barX0;
    final double barW;
    final int column;
    final boolean inverted;
    
    StackHorizontalContext(List values, Comparable category, Graphics2D g2,
            CategoryItemRendererState state, Rectangle2D dataArea,
            CategoryPlot plot, CategoryAxis domainAxis, 
            ValueAxis rangeAxis, CategoryDataset dataset) {
        
        this.values = values;
        this.g2 = g2;
        this.state = state;
        this.dataArea = dataArea;
        this.plot = plot;
        this.domainAxis = domainAxis;
        this.rangeAxis = rangeAxis;
        this.dataset = dataset;
        this.column = dataset.getColumnIndex(category);
        
        this.barX0 = domainAxis.getCategoryMiddle(this.column,
                dataset.getColumnCount(), dataArea, plot.getDomainAxisEdge())
                - state.getBarWidth() / 2.0;
        this.barW = state.getBarWidth();
        this.inverted = rangeAxis.isInverted();
    }
}

private static class BlockData {
    final int series;
    final double v0;
    final double v1;
    
    BlockData(int series, double v0, double v1) {
        this.series = series;
        this.v0 = v0;
        this.v1 = v1;
    }
}

private static class SeriesPaintInfo {
    final Paint fillPaint;
    final Paint fillPaintDark;
    final Paint outlinePaint;
    final boolean drawOutlines;
    
    SeriesPaintInfo(Paint fillPaint, Paint fillPaintDark, 
                   Paint outlinePaint, boolean drawOutlines) {
        this.fillPaint = fillPaint;
        this.fillPaintDark = fillPaintDark;
        this.outlinePaint = outlinePaint;
        this.drawOutlines = drawOutlines;
    }
}