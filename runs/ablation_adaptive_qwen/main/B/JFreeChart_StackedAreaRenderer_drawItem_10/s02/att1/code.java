public void drawItem(Graphics2D g2,
                     CategoryItemRendererState state,
                     Rectangle2D dataArea,
                     CategoryPlot plot,
                     CategoryAxis domainAxis,
                     ValueAxis rangeAxis,
                     CategoryDataset dataset,
                     int row,
                     int column,
                     int pass) {

    if (!isSeriesVisible(row)) {
        return;
    }
    
    // setup for collecting optional entity info...
    Shape entityArea = null;
    EntityCollection entities = state.getEntityCollection();

    // Get current, previous and next y-values with stacking calculations
    YValueContext yContext = createYValueContext(dataset, row, column, state);
    
    // Calculate x-coordinates
    double xx1 = domainAxis.getCategoryMiddle(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge());
    double xx0 = domainAxis.getCategoryStart(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge());
    double xx2 = domainAxis.getCategoryEnd(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge());

    // Create polygon contexts
    PolygonContext polygonContext = createPolygonContext(dataset, plot, rangeAxis, 
            dataArea, row, column, yContext, xx0, xx1, xx2);

    // Draw based on pass
    if (pass == 0) {
        drawPolygons(g2, state, dataset, row, column, polygonContext);
    } else if (pass == 1) {
        drawItemLabel(g2, plot.getOrientation(), dataset, row, column,
                xx1, polygonContext.transY1, yContext.y1 < 0.0);
    }
}

private YValueContext createYValueContext(CategoryDataset dataset, int row, 
        int column, CategoryItemRendererState state) {
    
    YValueContext context = new YValueContext();
    
    // Current value
    context.y1 = getValueAsDouble(dataset, row, column, state);
    
    // Previous value
    int prevColumn = Math.max(column - 1, 0);
    context.y0 = getValueAsDouble(dataset, row, prevColumn, state);
    
    // Next value
    int itemCount = dataset.getColumnCount();
    int nextColumn = Math.min(column + 1, itemCount - 1);
    context.y2 = getValueAsDouble(dataset, row, nextColumn, state);
    
    // Stack values
    context.stack1 = getStackValues(dataset, row, column, state.getVisibleSeriesArray());
    context.stack0 = getStackValues(dataset, row, prevColumn, state.getVisibleSeriesArray());
    context.stack2 = getStackValues(dataset, row, nextColumn, state.getVisibleSeriesArray());
    
    return context;
}

private double getValueAsDouble(CategoryDataset dataset, int row, int column,
        CategoryItemRendererState state) {
    Number n = dataset.getValue(row, column);
    if (n != null) {
        double value = n.doubleValue();
        if (this.renderAsPercentages) {
            double total = DataUtilities.calculateColumnTotal(dataset, column,
                    state.getVisibleSeriesArray());
            return value / total;
        }
        return value;
    }
    return 0.0;
}

private PolygonContext createPolygonContext(CategoryDataset dataset, CategoryPlot plot,
        ValueAxis rangeAxis, Rectangle2D dataArea, int row, int column,
        YValueContext yContext, double xx0, double xx1, double xx2) {
    
    PolygonContext context = new PolygonContext();
    context.transY1 = (float) rangeAxis.valueToJava2D(yContext.y1, dataArea,
            plot.getRangeAxisEdge());
    
    double xxLeft = xx0;
    double xxRight = xx2;
    
    double[] stackLeft = averageStackValues(yContext.stack0, yContext.stack1);
    double[] stackRight = averageStackValues(yContext.stack1, yContext.stack2);
    double[] adjStackLeft = adjustedStackValues(yContext.stack0, yContext.stack1);
    double[] adjStackRight = adjustedStackValues(yContext.stack1, yContext.stack2);
    
    RectangleEdge edge = plot.getRangeAxisEdge();
    
    if (yContext.y1 >= 0.0) {
        createPositivePolygons(context, rangeAxis, dataArea, edge, yContext, 
                xx0, xx1, xx2, xxLeft, xxRight, stackLeft, stackRight, 
                adjStackLeft, adjStackRight);
    } else {
        createNegativePolygons(context, rangeAxis, dataArea, edge, yContext,
                xx0, xx1, xx2, xxLeft, xxRight, stackLeft, stackRight,
                adjStackLeft, adjStackRight);
    }
    
    return context;
}

private void createPositivePolygons(PolygonContext context, ValueAxis rangeAxis,
        Rectangle2D dataArea, RectangleEdge edge, YValueContext yContext,
        double xx0, double xx1, double xx2, double xxLeft, double xxRight,
        double[] stackLeft, double[] stackRight, double[] adjStackLeft,
        double[] adjStackRight) {
    
    context.transY1 = (float) rangeAxis.valueToJava2D(yContext.y1 + yContext.stack1[1],
            dataArea, edge);
    float transStack1 = (float) rangeAxis.valueToJava2D(yContext.stack1[1], dataArea, edge);
    float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[1], dataArea, edge);
    
    // LEFT POLYGON for positive value
    if (yContext.y0 >= 0.0) {
        double yleft = (yContext.y0 + yContext.y1) / 2.0 + stackLeft[1];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge);
        context.left.moveTo((float) xx1, context.transY1);
        context.left.lineTo((float) xx1, transStack1);
        context.left.lineTo((float) xxLeft, transStackLeft);
        context.left.lineTo((float) xxLeft, transYLeft);
        context.left.closePath();
    } else {
        context.left.moveTo((float) xx1, transStack1);
        context.left.lineTo((float) xx1, context.transY1);
        context.left.lineTo((float) xxLeft, transStackLeft);
        context.left.closePath();
    }
    
    float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[1], dataArea, edge);
    
    // RIGHT POLYGON for positive value
    if (yContext.y2 >= 0.0) {
        double yright = (yContext.y1 + yContext.y2) / 2.0 + stackRight[1];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge);
        context.right.moveTo((float) xx1, transStack1);
        context.right.lineTo((float) xx1, context.transY1);
        context.right.lineTo((float) xxRight, transYRight);
        context.right.lineTo((float) xxRight, transStackRight);
        context.right.closePath();
    } else {
        context.right.moveTo((float) xx1, transStack1);
        context.right.lineTo((float) xx1, context.transY1);
        context.right.lineTo((float) xxRight, transStackRight);
        context.right.closePath();
    }
}

private void createNegativePolygons(PolygonContext context, ValueAxis rangeAxis,
        Rectangle2D dataArea, RectangleEdge edge, YValueContext yContext,
        double xx0, double xx1, double xx2, double xxLeft, double xxRight,
        double[] stackLeft, double[] stackRight, double[] adjStackLeft,
        double[] adjStackRight) {
    
    context.transY1 = (float) rangeAxis.valueToJava2D(yContext.y1 + yContext.stack1[0],
            dataArea, edge);
    float transStack1 = (float) rangeAxis.valueToJava2D(yContext.stack1[0], dataArea, edge);
    float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[0], dataArea, edge);
    
    // LEFT POLYGON for negative value
    if (yContext.y0 >= 0.0) {
        context.left.moveTo((float) xx1, transStack1);
        context.left.lineTo((float) xx1, context.transY1);
        context.left.lineTo((float) xxLeft, transStackLeft);
        context.left.closePath();
    } else {
        double yleft = (yContext.y0 + yContext.y1) / 2.0 + stackLeft[0];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge);
        context.left.moveTo((float) xx1, context.transY1);
        context.left.lineTo((float) xx1, transStack1);
        context.left.lineTo((float) xxLeft, transStackLeft);
        context.left.lineTo((float) xxLeft, transYLeft);
        context.left.closePath();
    }
    
    float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[0], dataArea, edge);
    
    // RIGHT POLYGON for negative value
    if (yContext.y2 >= 0.0) {
        context.right.moveTo((float) xx1, transStack1);
        context.right.lineTo((float) xx1, context.transY1);
        context.right.lineTo((float) xxRight, transStackRight);
        context.right.closePath();
    } else {
        double yright = (yContext.y1 + yContext.y2) / 2.0 + stackRight[0];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge);
        context.right.moveTo((float) xx1, transStack1);
        context.right.lineTo((float) xx1, context.transY1);
        context.right.lineTo((float) xxRight, transYRight);
        context.right.lineTo((float) xxRight, transStackRight);
        context.right.closePath();
    }
}

private void drawPolygons(Graphics2D g2, CategoryItemRendererState state,
        CategoryDataset dataset, int row, int column, PolygonContext context) {
    
    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    g2.fill(context.left);
    g2.fill(context.right);
    
    // add an entity for the item...
    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        GeneralPath gp = new GeneralPath(context.left);
        gp.append(context.right, false);
        Shape entityArea = gp;
        addItemEntity(entities, dataset, row, column, entityArea);
    }
}

// Helper classes to encapsulate related data
private static class YValueContext {
    double y0, y1, y2;
    double[] stack0, stack1, stack2;
}

private static class PolygonContext {
    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();
    float transY1;
}