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

    // Get current, previous and next values
    ItemValues values = getItemValues(dataset, row, column, state);
    
    // Calculate x coordinates
    double xx1 = domainAxis.getCategoryMiddle(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge());
    double xx0 = domainAxis.getCategoryStart(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge());
    double xx2 = domainAxis.getCategoryEnd(column, getColumnCount(),
            dataArea, plot.getDomainAxisEdge());

    // Calculate stack values for current, previous and next points
    double[] stack1 = getStackValues(dataset, row, column,
            state.getVisibleSeriesArray());
    double[] stack0 = getStackValues(dataset, row, Math.max(column - 1, 0),
            state.getVisibleSeriesArray());
    int itemCount = dataset.getColumnCount();
    double[] stack2 = getStackValues(dataset, row, Math.min(column + 1,
            itemCount - 1), state.getVisibleSeriesArray());

    // Calculate averaged and adjusted stack values
    double[] stackLeft = averageStackValues(stack0, stack1);
    double[] stackRight = averageStackValues(stack1, stack2);
    double[] adjStackLeft = adjustedStackValues(stack0, stack1);
    double[] adjStackRight = adjustedStackValues(stack1, stack2);

    // Create polygons for rendering
    PolygonPair polygons = createPolygons(values, stack1, stackLeft, stackRight, 
                                         adjStackLeft, adjStackRight, xx0, xx1, xx2, 
                                         rangeAxis, dataArea, plot);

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
                xx1, polygons.transY1, values.y1 < 0.0);
    }
}

private static class ItemValues {
    final double y1;
    final double y0;
    final double y2;
    
    ItemValues(double y1, double y0, double y2) {
        this.y1 = y1;
        this.y0 = y0;
        this.y2 = y2;
    }
}

private static class PolygonPair {
    final GeneralPath left;
    final GeneralPath right;
    final float transY1;
    
    PolygonPair(GeneralPath left, GeneralPath right, float transY1) {
        this.left = left;
        this.right = right;
        this.transY1 = transY1;
    }
}

private ItemValues getItemValues(CategoryDataset dataset, int row, int column, 
                                CategoryItemRendererState state) {
    double y1 = getValue(dataset, row, column, state);
    double y0 = getValue(dataset, row, Math.max(column - 1, 0), state);
    int itemCount = dataset.getColumnCount();
    double y2 = getValue(dataset, row, Math.min(column + 1, itemCount - 1), state);
    
    return new ItemValues(y1, y0, y2);
}

private double getValue(CategoryDataset dataset, int row, int column, 
                      CategoryItemRendererState state) {
    Number n = dataset.getValue(row, column);
    if (n != null) {
        double value = n.doubleValue();
        if (this.renderAsPercentages) {
            double total = DataUtilities.calculateColumnTotal(dataset,
                    column, state.getVisibleSeriesArray());
            value = value / total;
        }
        return value;
    }
    return 0.0;
}

private PolygonPair createPolygons(ItemValues values, double[] stack1, 
                                  double[] stackLeft, double[] stackRight,
                                  double[] adjStackLeft, double[] adjStackRight,
                                  double xx0, double xx1, double xx2,
                                  ValueAxis rangeAxis, Rectangle2D dataArea, 
                                  CategoryPlot plot) {
    
    RectangleEdge edge1 = plot.getRangeAxisEdge();
    float transY1;
    
    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();
    
    if (values.y1 >= 0.0) {  // handle positive value
        transY1 = (float) rangeAxis.valueToJava2D(values.y1 + stack1[1], dataArea,
                edge1);
        float transStack1 = (float) rangeAxis.valueToJava2D(stack1[1],
                dataArea, edge1);
        float transStackLeft = (float) rangeAxis.valueToJava2D(
                adjStackLeft[1], dataArea, edge1);

        // LEFT POLYGON
        createPositiveLeftPolygon(left, values.y0, values.y1, stackLeft, 
                                 adjStackLeft, xx0, xx1, transY1, transStack1, 
                                 transStackLeft, rangeAxis, dataArea, edge1);

        float transStackRight = (float) rangeAxis.valueToJava2D(
                adjStackRight[1], dataArea, edge1);
                
        // RIGHT POLYGON
        createPositiveRightPolygon(right, values.y1, values.y2, stackRight, 
                                   adjStackRight, xx1, xx2, transStack1, transY1, 
                                   transStackRight, rangeAxis, dataArea, edge1);
    }
    else {  // handle negative value
        transY1 = (float) rangeAxis.valueToJava2D(values.y1 + stack1[0], dataArea,
                edge1);
        float transStack1 = (float) rangeAxis.valueToJava2D(stack1[0],
                dataArea, edge1);
        float transStackLeft = (float) rangeAxis.valueToJava2D(
                adjStackLeft[0], dataArea, edge1);

        // LEFT POLYGON
        createNegativeLeftPolygon(left, values.y0, values.y1, stackLeft, 
                                 adjStackLeft, xx0, xx1, transStack1, transY1, 
                                 transStackLeft, rangeAxis, dataArea, edge1);

        float transStackRight = (float) rangeAxis.valueToJava2D(
                adjStackRight[0], dataArea, edge1);

        // RIGHT POLYGON
        createNegativeRightPolygon(right, values.y1, values.y2, stackRight, 
                                  adjStackRight, xx1, xx2, transStack1, transY1, 
                                  transStackRight, rangeAxis, dataArea, edge1);
    }
    
    return new PolygonPair(left, right, transY1);
}

private void createPositiveLeftPolygon(GeneralPath left, double y0, double y1, 
                                      double[] stackLeft, double[] adjStackLeft,
                                      double xx0, double xx1, float transY1, 
                                      float transStack1, float transStackLeft,
                                      ValueAxis rangeAxis, Rectangle2D dataArea, 
                                      RectangleEdge edge1) {
    if (y0 >= 0.0) {
        double yleft = (y0 + y1) / 2.0 + stackLeft[1];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge1);
        left.moveTo((float) xx1, transY1);
        left.lineTo((float) xx1, transStack1);
        left.lineTo((float) xx0, transStackLeft);
        left.lineTo((float) xx0, transYLeft);
        left.closePath();
    }
    else {
        left.moveTo((float) xx1, transStack1);
        left.lineTo((float) xx1, transY1);
        left.lineTo((float) xx0, transStackLeft);
        left.closePath();
    }
}

private void createPositiveRightPolygon(GeneralPath right, double y1, double y2,
                                        double[] stackRight, double[] adjStackRight,
                                        double xx1, double xx2, float transStack1, 
                                        float transY1, float transStackRight,
                                        ValueAxis rangeAxis, Rectangle2D dataArea, 
                                        RectangleEdge edge1) {
    if (y2 >= 0.0) {
        double yright = (y1 + y2) / 2.0 + stackRight[1];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge1);
        right.moveTo((float) xx1, transStack1);
        right.lineTo((float) xx1, transY1);
        right.lineTo((float) xx2, transYRight);
        right.lineTo((float) xx2, transStackRight);
        right.closePath();
    }
    else {
        right.moveTo((float) xx1, transStack1);
        right.lineTo((float) xx1, transY1);
        right.lineTo((float) xx2, transStackRight);
        right.closePath();
    }
}

private void createNegativeLeftPolygon(GeneralPath left, double y0, double y1,
                                      double[] stackLeft, double[] adjStackLeft,
                                      double xx0, double xx1, float transStack1, 
                                      float transY1, float transStackLeft,
                                      ValueAxis rangeAxis, Rectangle2D dataArea, 
                                      RectangleEdge edge1) {
    if (y0 >= 0.0) {
        left.moveTo((float) xx1, transStack1);
        left.lineTo((float) xx1, transY1);
        left.lineTo((float) xx0, transStackLeft);
        left.closePath();
    }
    else {
        double yleft = (y0 + y1) / 2.0 + stackLeft[0];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge1);
        left.moveTo((float) xx1, transY1);
        left.lineTo((float) xx1, transStack1);
        left.lineTo((float) xx0, transStackLeft);
        left.lineTo((float) xx0, transYLeft);
        left.closePath();
    }
}

private void createNegativeRightPolygon(GeneralPath right, double y1, double y2,
                                        double[] stackRight, double[] adjStackRight,
                                        double xx1, double xx2, float transStack1, 
                                        float transY1, float transStackRight,
                                        ValueAxis rangeAxis, Rectangle2D dataArea, 
                                        RectangleEdge edge1) {
    if (y2 >= 0.0) {
        right.moveTo((float) xx1, transStack1);
        right.lineTo((float) xx1, transY1);
        right.lineTo((float) xx2, transStackRight);
        right.closePath();
    }
    else {
        double yright = (y1 + y2) / 2.0 + stackRight[0];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge1);
        right.moveTo((float) xx1, transStack1);
        right.lineTo((float) xx1, transY1);
        right.lineTo((float) xx2, transYRight);
        right.lineTo((float) xx2, transStackRight);
        right.closePath();
    }
}