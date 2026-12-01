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

    // Get current, previous and next values with their stack information
    ValueStackInfo currentValue = getValueAndStack(dataset, row, column, state);
    ValueStackInfo previousValue = getValueAndStack(dataset, row, Math.max(column - 1, 0), state);
    ValueStackInfo nextValue = getValueAndStack(dataset, row, Math.min(column + 1, dataset.getColumnCount() - 1), state);

    // Calculate x coordinates
    double xx1 = domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    double xx0 = domainAxis.getCategoryStart(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    double xx2 = domainAxis.getCategoryEnd(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    double xxLeft = xx0;
    double xxRight = xx2;

    // Calculate averaged stack values
    double[] stackLeft = averageStackValues(previousValue.stack, currentValue.stack);
    double[] stackRight = averageStackValues(currentValue.stack, nextValue.stack);
    double[] adjStackLeft = adjustedStackValues(previousValue.stack, currentValue.stack);
    double[] adjStackRight = adjustedStackValues(currentValue.stack, nextValue.stack);

    RectangleEdge edge1 = plot.getRangeAxisEdge();

    // Create polygons for positive or negative values
    PolygonPair polygons = createPolygons(currentValue, previousValue, nextValue,
                                         stackLeft, stackRight, adjStackLeft, adjStackRight,
                                         xx1, xxLeft, xxRight, rangeAxis, dataArea, edge1);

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
        float transY1 = calculateTransY1(currentValue, rangeAxis, dataArea, edge1);
        drawItemLabel(g2, plot.getOrientation(), dataset, row, column,
                      xx1, transY1, currentValue.y < 0.0);
    }
}

private static class ValueStackInfo {
    double y;
    double[] stack;
    
    ValueStackInfo(double y, double[] stack) {
        this.y = y;
        this.stack = stack;
    }
}

private static class PolygonPair {
    GeneralPath left;
    GeneralPath right;
    
    PolygonPair(GeneralPath left, GeneralPath right) {
        this.left = left;
        this.right = right;
    }
}

private ValueStackInfo getValueAndStack(CategoryDataset dataset, int row, int column,
                                       CategoryItemRendererState state) {
    double y = 0.0;
    Number n = dataset.getValue(row, column);
    if (n != null) {
        y = n.doubleValue();
        if (this.renderAsPercentages) {
            double total = DataUtilities.calculateColumnTotal(dataset, column, 
                            state.getVisibleSeriesArray());
            y = y / total;
        }
    }
    double[] stack = getStackValues(dataset, row, column, state.getVisibleSeriesArray());
    return new ValueStackInfo(y, stack);
}

private float calculateTransY1(ValueStackInfo valueInfo, ValueAxis rangeAxis, 
                              Rectangle2D dataArea, RectangleEdge edge) {
    if (valueInfo.y >= 0.0) {
        return (float) rangeAxis.valueToJava2D(valueInfo.y + valueInfo.stack[1], 
                                              dataArea, edge);
    } else {
        return (float) rangeAxis.valueToJava2D(valueInfo.y + valueInfo.stack[0], 
                                              dataArea, edge);
    }
}

private PolygonPair createPolygons(ValueStackInfo currentValue, ValueStackInfo previousValue, 
                                  ValueStackInfo nextValue, double[] stackLeft, double[] stackRight,
                                  double[] adjStackLeft, double[] adjStackRight,
                                  double xx1, double xxLeft, double xxRight,
                                  ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge) {
    
    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();
    
    float transY1 = calculateTransY1(currentValue, rangeAxis, dataArea, edge);
    float transStack1 = (float) (currentValue.y >= 0.0 ? 
                                rangeAxis.valueToJava2D(currentValue.stack[1], dataArea, edge) :
                                rangeAxis.valueToJava2D(currentValue.stack[0], dataArea, edge));
    
    if (currentValue.y >= 0.0) {
        createPositivePolygons(left, right, currentValue, previousValue, nextValue,
                               stackLeft, stackRight, adjStackLeft, adjStackRight,
                               xx1, xxLeft, xxRight, transY1, transStack1, rangeAxis, dataArea, edge);
    } else {
        createNegativePolygons(left, right, currentValue, previousValue, nextValue,
                              stackLeft, stackRight, adjStackLeft, adjStackRight,
                              xx1, xxLeft, xxRight, transY1, transStack1, rangeAxis, dataArea, edge);
    }
    
    return new PolygonPair(left, right);
}

private void createPositivePolygons(GeneralPath left, GeneralPath right,
                                   ValueStackInfo currentValue, ValueStackInfo previousValue, ValueStackInfo nextValue,
                                   double[] stackLeft, double[] stackRight, double[] adjStackLeft, double[] adjStackRight,
                                   double xx1, double xxLeft, double xxRight,
                                   float transY1, float transStack1,
                                   ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge) {
    
    float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[1], dataArea, edge);
    float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[1], dataArea, edge);

    // LEFT POLYGON
    if (previousValue.y >= 0.0) {
        double yleft = (previousValue.y + currentValue.y) / 2.0 + stackLeft[1];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge);
        left.moveTo((float) xx1, transY1);
        left.lineTo((float) xx1, transStack1);
        left.lineTo((float) xxLeft, transStackLeft);
        left.lineTo((float) xxLeft, transYLeft);
        left.closePath();
    } else {
        left.moveTo((float) xx1, transStack1);
        left.lineTo((float) xx1, transY1);
        left.lineTo((float) xxLeft, transStackLeft);
        left.closePath();
    }

    // RIGHT POLYGON
    if (nextValue.y >= 0.0) {
        double yright = (currentValue.y + nextValue.y) / 2.0 + stackRight[1];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge);
        right.moveTo((float) xx1, transStack1);
        right.lineTo((float) xx1, transY1);
        right.lineTo((float) xxRight, transYRight);
        right.lineTo((float) xxRight, transStackRight);
        right.closePath();
    } else {
        right.moveTo((float) xx1, transStack1);
        right.lineTo((float) xx1, transY1);
        right.lineTo((float) xxRight, transStackRight);
        right.closePath();
    }
}

private void createNegativePolygons(GeneralPath left, GeneralPath right,
                                   ValueStackInfo currentValue, ValueStackInfo previousValue, ValueStackInfo nextValue,
                                   double[] stackLeft, double[] stackRight, double[] adjStackLeft, double[] adjStackRight,
                                   double xx1, double xxLeft, double xxRight,
                                   float transY1, float transStack1,
                                   ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge) {
    
    float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[0], dataArea, edge);
    float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[0], dataArea, edge);

    // LEFT POLYGON
    if (previousValue.y >= 0.0) {
        left.moveTo((float) xx1, transStack1);
        left.lineTo((float) xx1, transY1);
        left.lineTo((float) xxLeft, transStackLeft);
        left.closePath(); // Note: original had left.clone() which seems incorrect
    } else {
        double yleft = (previousValue.y + currentValue.y) / 2.0 + stackLeft[0];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge);
        left.moveTo((float) xx1, transY1);
        left.lineTo((float) xx1, transStack1);
        left.lineTo((float) xxLeft, transStackLeft);
        left.lineTo((float) xxLeft, transYLeft);
        left.closePath();
    }

    // RIGHT POLYGON
    if (nextValue.y >= 0.0) {
        right.moveTo((float) xx1, transStack1);
        right.lineTo((float) xx1, transY1);
        right.lineTo((float) xxRight, transStackRight);
        right.closePath();
    } else {
        double yright = (currentValue.y + nextValue.y) / 2.0 + stackRight[0];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge);
        right.moveTo((float) xx1, transStack1);
        right.lineTo((float) xx1, transY1);
        right.lineTo((float) xxRight, transYRight);
        right.lineTo((float) xxRight, transStackRight);
        right.closePath();
    }
}