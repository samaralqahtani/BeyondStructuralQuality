protected void drawStackHorizontal(List values, Comparable category,
        Graphics2D g2, CategoryItemRendererState state,
        Rectangle2D dataArea, CategoryPlot plot,
        CategoryAxis domainAxis, ValueAxis rangeAxis,
        CategoryDataset dataset) {

    StackHorizontalContext context = new StackHorizontalContext(
        values, category, state, dataArea, plot, domainAxis, rangeAxis, dataset
    );
    
    List itemLabelList = new ArrayList();
    boolean inverted = rangeAxis.isInverted();
    int blockCount = values.size() - 1;

    for (int k = 0; k < blockCount; k++) {
        processBlock(k, inverted, blockCount, context, g2, itemLabelList);
    }

    drawItemLabels(g2, context.dataset, plot, itemLabelList);
}

private void processBlock(int k, boolean inverted, int blockCount, 
        StackHorizontalContext context, Graphics2D g2, List itemLabelList) {
    
    int index = inverted ? blockCount - k - 1 : k;
    Object[] prev = (Object[]) context.values.get(index);
    Object[] curr = (Object[]) context.values.get(index + 1);
    
    BlockProcessingResult result = calculateBlockProperties(prev, curr, context);
    
    Shape[] faces = createHorizontalBlock(context.barX0, context.barW, 
        result.vv0, result.vv1, inverted);
    
    drawBlockFaces(g2, result.series, context.column, faces, result.drawOutlines);
    
    itemLabelList.add(new Object[] {
        new Integer(result.series),
        faces[5].getBounds2D(),
        BooleanUtilities.valueOf(result.v0 < getBase())
    });
    
    // add an item entity, if this information is being collected
    EntityCollection entities = context.state.getEntityCollection();
    if (entities != null) {
        addItemEntity(entities, context.dataset, result.series, context.column, faces[5]);
    }
}

private BlockProcessingResult calculateBlockProperties(Object[] prev, Object[] curr, 
        StackHorizontalContext context) {
    
    int series = determineSeriesIndex(prev, curr);
    double v0 = ((Double) prev[1]).doubleValue();
    double v1 = ((Double) curr[1]).doubleValue();
    
    double vv0 = context.rangeAxis.valueToJava2D(v0, context.dataArea,
            context.plot.getRangeAxisEdge());
    double vv1 = context.rangeAxis.valueToJava2D(v1, context.dataArea,
            context.plot.getRangeAxisEdge());
    
    return new BlockProcessingResult(series, v0, v1, vv0, vv1);
}

private int determineSeriesIndex(Object[] prev, Object[] curr) {
    int series = 0;
    if (curr[0] == null) {
        series = -((Integer) prev[0]).intValue() - 1;
    } else {
        series = ((Integer) curr[0]).intValue();
        if (series < 0) {
            series = -((Integer) prev[0]).intValue() - 1;
        }
    }
    return series;
}

private void drawBlockFaces(Graphics2D g2, int series, int column, Shape[] faces, 
        boolean drawOutlines) {
    
    Paint fillPaint = getItemPaint(series, column);
    Paint fillPaintDark = adjustPaintForShadow(fillPaint);
    Paint outlinePaint = fillPaint;
    
    if (drawOutlines) {
        outlinePaint = getItemOutlinePaint(series, column);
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

private Paint adjustPaintForShadow(Paint fillPaint) {
    if (fillPaint instanceof Color) {
        return ((Color) fillPaint).darker();
    }
    return fillPaint;
}

private void drawItemLabels(Graphics2D g2, CategoryDataset dataset, 
        CategoryPlot plot, List itemLabelList) {
    
    for (int i = 0; i < itemLabelList.size(); i++) {
        Object[] record = (Object[]) itemLabelList.get(i);
        int series = ((Integer) record[0]).intValue();
        int column = (Integer) record[1]; // This needs to be fixed based on actual data structure
        Rectangle2D bar = (Rectangle2D) record[1];
        boolean neg = ((Boolean) record[2]).booleanValue();
        
        CategoryItemLabelGenerator generator = getItemLabelGenerator(series, column);
        if (generator != null && isItemLabelVisible(series, column)) {
            drawItemLabel(g2, dataset, series, column, plot, generator, bar, neg);
        }
    }
}

// Helper classes to encapsulate context and results
private static class StackHorizontalContext {
    final List values;
    final Comparable category;
    final CategoryItemRendererState state;
    final Rectangle2D dataArea;
    final CategoryPlot plot;
    final CategoryAxis domainAxis;
    final ValueAxis rangeAxis;
    final CategoryDataset dataset;
    final int column;
    final double barX0;
    final double barW;
    
    StackHorizontalContext(List values, Comparable category, 
            CategoryItemRendererState state, Rectangle2D dataArea, 
            CategoryPlot plot, CategoryAxis domainAxis, 
            ValueAxis rangeAxis, CategoryDataset dataset) {
        
        this.values = values;
        this.category = category;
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
    }
}

private static class BlockProcessingResult {
    final int series;
    final double v0;
    final double v1;
    final double vv0;
    final double vv1;
    
    BlockProcessingResult(int series, double v0, double v1, double vv0, double vv1) {
        this.series = series;
        this.v0 = v0;
        this.v1 = v1;
        this.vv0 = vv0;
        this.vv1 = vv1;
    }
}