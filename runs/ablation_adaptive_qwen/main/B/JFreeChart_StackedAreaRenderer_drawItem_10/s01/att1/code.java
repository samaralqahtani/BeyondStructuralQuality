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

    // Get current, previous and next y-values with stack calculations
    YValueContext context = createYValueContext(dataset, row, column, state);
    
    double xx1 = domainAxis.getCategoryMiddle(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge());

    // Calculate x-coordinates for left and right polygons
    XCoordinateContext xContext = createXCoordinateContext(domainAxis, dataArea, 
            plot, column, dataset.getColumnCount());

    // Calculate stack values for adjacent points
    StackValueContext stackContext = createStackValueContext(dataset, row, column, 
            state, context);

    RectangleEdge edge1 = plot.getRangeAxisEdge();

    // Create the left and right polygons
    PolygonPair polygons = createPolygons(context, stackContext, rangeAxis, 
            dataArea, edge1, xx1, xContext);

    if (pass == 0) {
        Paint itemPaint = getItemPaint(row, column);
        g2.setPaint(itemPaint);
        g2.fill(polygons.left);
        g2.fill(polygons.right);

        // add an entity for the item...
        if (entities != null) {
            GeneralPath gp = new GeneralPath(polygons.left);
            gp.append(polygons.right, false);
            entityArea = gp;
            addItemEntity(entities, dataset, row, column, entityArea);
        }
    }
    else if (pass == 1) {
        drawItemLabel(g2, plot.getOrientation(), dataset, row, column,
                xx1, polygons.transY1, context.y1 < 0.0);
    }
}

private YValueContext createYValueContext(CategoryDataset dataset, int row, 
        int column, CategoryItemRendererState state) {
    double y1 = getValueAsPercentage(dataset, row, column, state);
    double y0 = getValueAsPercentage(dataset, row, Math.max(column - 1, 0), state);
    double y2 = getValueAsPercentage(dataset, row, Math.min(column + 1, 
            dataset.getColumnCount() - 1), state);
    
    return new YValueContext(y1, y0, y2);
}

private double getValueAsPercentage(CategoryDataset dataset, int row, 
        int column, CategoryItemRendererState state) {
    Number n = dataset.getValue(row, column);
    if (n == null) {
        return 0.0;
    }
    
    double value = n.doubleValue();
    if (this.renderAsPercentages) {
        double total = DataUtilities.calculateColumnTotal(dataset, column, 
                state.getVisibleSeriesArray());
        return value / total;
    }
    return value;
}

private XCoordinateContext createXCoordinateContext(CategoryAxis domainAxis, 
        Rectangle2D dataArea, CategoryPlot plot, int column, int columnCount) {
    double xx0 = domainAxis.getCategoryStart(column, columnCount, dataArea, 
            plot.getDomainAxisEdge());
    double xx2 = domainAxis.getCategoryEnd(column, columnCount, dataArea, 
            plot.getDomainAxisEdge());
    
    return new XCoordinateContext(xx0, xx2);
}

private StackValueContext createStackValueContext(CategoryDataset dataset, 
        int row, int column, CategoryItemRendererState state, YValueContext context) {
    int prevColumn = Math.max(column - 1, 0);
    int nextColumn = Math.min(column + 1, dataset.getColumnCount() - 1);
    
    double[] stack1 = getStackValues(dataset, row, column, state.getVisibleSeriesArray());
    double[] stack0 = getStackValues(dataset, row, prevColumn, state.getVisibleSeriesArray());
    double[] stack2 = getStackValues(dataset, row, nextColumn, state.getVisibleSeriesArray());
    
    double[] stackLeft = averageStackValues(stack0, stack1);
    double[] stackRight = averageStackValues(stack1, stack2);
    double[] adjStackLeft = adjustedStackValues(stack0, stack1);
    double[] adjStackRight = adjustedStackValues(stack1, stack2);
    
    return new StackValueContext(stack1, stack0, stack2, stackLeft, stackRight, 
            adjStackLeft, adjStackRight);
}

private PolygonPair createPolygons(YValueContext context, 
        StackValueContext stackContext, ValueAxis rangeAxis, 
        Rectangle2D dataArea, RectangleEdge edge, double xx1, 
        XCoordinateContext xContext) {
    
    float transY1;
    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();
    
    if (context.y1 >= 0.0) {  // handle positive value
        transY1 = createPositiveValuePolygons(left, right, context, stackContext, 
                rangeAxis, dataArea, edge, xx1, xContext);
    } else {  // handle negative value
        transY1 = createNegativeValuePolygons(left, right, context, stackContext, 
                rangeAxis, dataArea, edge, xx1, xContext);
    }
    
    return new PolygonPair(left, right, transY1);
}

private float createPositiveValuePolygons(GeneralPath left, GeneralPath right, 
        YValueContext context, StackValueContext stackContext, 
        ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge, 
        double xx1, XCoordinateContext xContext) {
    
    float transY1 = (float) rangeAxis.valueToJava2D(context.y1 + stackContext.stack1[1], 
            dataArea, edge);
    float transStack1 = (float) rangeAxis.valueToJava2D(stackContext.stack1[1], 
            dataArea, edge);
    float transStackLeft = (float) rangeAxis.valueToJava2D(
            stackContext.adjStackLeft[1], dataArea, edge);

    // LEFT POLYGON
    if (context.y0 >= 0.0) {
        double yleft = (context.y0 + context.y1) / 2.0 + stackContext.stackLeft[1];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge);
        left.moveTo((float) xx1, transY1);
        left.lineTo((float) xx1, transStack1);
        left.lineTo((float) xContext.xx0, transStackLeft);
        left.lineTo((float) xContext.xx0, transYLeft);
        left.closePath();
    } else {
        left.moveTo((float) xx1, transStack1);
        left.lineTo((float) xx1, transY1);
        left.lineTo((float) xContext.xx0, transStackLeft);
        left.closePath();
    }

    float transStackRight = (float) rangeAxis.valueToJava2D(
            stackContext.adjStackRight[1], dataArea, edge);
            
    // RIGHT POLYGON
    if (context.y2 >= 0.0) {
        double yright = (context.y1 + context.y2) / 2.0 + stackContext.stackRight[1];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge);
        right.moveTo((float) xx1, transStack1);
        right.lineTo((float) xx1, transY1);
        right.lineTo((float) xContext.xx2, transYRight);
        right.lineTo((float) xContext.xx2, transStackRight);
        right.closePath();
    } else {
        right.moveTo((float) xx1, transStack1);
        right.lineTo((float) xx1, transY1);
        right.lineTo((float) xContext.xx2, transStackRight);
        right.closePath();
    }
    
    return transY1;
}

private float createNegativeValuePolygons(GeneralPath left, GeneralPath right, 
        YValueContext context, StackValueContext stackContext, 
        ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge, 
        double xx1, XCoordinateContext xContext) {
    
    float transY1 = (float) rangeAxis.valueToJava2D(context.y1 + stackContext.stack1[0], 
            dataArea, edge);
    float transStack1 = (float) rangeAxis.valueToJava2D(stackContext.stack1[0], 
            dataArea, edge);
    float transStackLeft = (float) rangeAxis.valueToJava2D(
            stackContext.adjStackLeft[0], dataArea, edge);

    // LEFT POLYGON
    if (context.y0 >= 0.0) {
        left.moveTo((float) xx1, transStack1);
        left.lineTo((float) xx1, transY1);
        left.lineTo((float) xContext.xx0, transStackLeft);
        left.closePath();
    } else {
        double yleft = (context.y0 + context.y1) / 2.0 + stackContext.stackLeft[0];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge);
        left.moveTo((float) xx1, transY1);
        left.lineTo((float) xx1, transStack1);
        left.lineTo((float) xContext.xx0, transStackLeft);
        left.lineTo((float) xContext.xx0, transYLeft);
        left.closePath();
    }
    
    float transStackRight = (float) rangeAxis.valueToJava2D(
            stackContext.adjStackRight[0], dataArea, edge);

    // RIGHT POLYGON
    if (context.y2 >= 0.0) {
        right.moveTo((float) xx1, transStack1);
        right.lineTo((float) xx1, transY1);
        right.lineTo((float) xContext.xx2, transStackRight);
        right.closePath();
    } else {
        double yright = (context.y1 + context.y2) / 2.0 + stackContext.stackRight[0];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge);
        right.moveTo((float) xx1, transStack1);
        right.lineTo((float) xx1, transY1);
        right.lineTo((float) xContext.xx2, transYRight);
        right.lineTo((float) xContext.xx2, transStackRight);
        right.closePath();
    }
    
    return transY1;
}

// Helper classes to encapsulate related data
private static class YValueContext {
    final double y1, y0, y2;
    
    YValueContext(double y1, double y0, double y2) {
        this.y1 = y1;
        this.y0 = y0;
        this.y2 = y2;
    }
}

private static class XCoordinateContext {
    final double xx0, xx2;
    
    XCoordinateContext(double xx0, double xx2) {
        this.xx0 = xx0;
        this.xx2 = xx2;
    }
}

private static class StackValueContext {
    final double[] stack1, stack0, stack2;
    final double[] stackLeft, stackRight;
    final double[] adjStackLeft, adjStackRight;
    
    StackValueContext(double[] stack1, double[] stack0, double[] stack2,
            double[] stackLeft, double[] stackRight,
            double[] adjStackLeft, double[] adjStackRight) {
        this.stack1 = stack1;
        this.stack0 = stack0;
        this.stack2 = stack2;
        this.stackLeft = stackLeft;
        this.stackRight = stackRight;
        this.adjStackLeft = adjStackLeft;
        this.adjStackRight = adjStackRight;
    }
}

private static class PolygonPair {
    final GeneralPath left, right;
    final float transY1;
    
    PolygonPair(GeneralPath left, GeneralPath right, float transY1) {
        this.left = left;
        this.right = right;
        this.transY1 = transY1;
    }
}