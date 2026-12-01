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

    // Get current, previous and next values with proper percentage handling
    double y1 = getValue(dataset, row, column, state, this.renderAsPercentages);
    double y0 = getValue(dataset, row, Math.max(column - 1, 0), state, this.renderAsPercentages);
    int itemCount = dataset.getColumnCount();
    double y2 = getValue(dataset, row, Math.min(column + 1, itemCount - 1), state, this.renderAsPercentages);

    // Get stack values
    double[] stack1 = getStackValues(dataset, row, column, state.getVisibleSeriesArray());
    double[] stack0 = getStackValues(dataset, row, Math.max(column - 1, 0), state.getVisibleSeriesArray());
    double[] stack2 = getStackValues(dataset, row, Math.min(column + 1, itemCount - 1), state.getVisibleSeriesArray());

    // Calculate x coordinates
    double xx1 = domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    double xx0 = domainAxis.getCategoryStart(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    double xx2 = domainAxis.getCategoryEnd(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    double xxLeft = xx0;
    double xxRight = xx2;

    // Calculate averaged and adjusted stack values
    double[] stackLeft = averageStackValues(stack0, stack1);
    double[] stackRight = averageStackValues(stack1, stack2);
    double[] adjStackLeft = adjustedStackValues(stack0, stack1);
    double[] adjStackRight = adjustedStackValues(stack1, stack2);

    // Create polygons for positive/negative values
    PolygonPair polygons = createPolygons(y1, y0, y2, stack1, stack0, stack2, 
                                          stackLeft, stackRight, adjStackLeft, adjStackRight,
                                          xx1, xxLeft, xxRight, rangeAxis, dataArea, plot);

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
                      xx1, polygons.transY1, y1 < 0.0);
    }
}

private double getValue(CategoryDataset dataset, int row, int column, 
                       CategoryItemRendererState state, boolean asPercentage) {
    double value = 0.0;
    Number n = dataset.getValue(row, column);
    if (n != null) {
        value = n.doubleValue();
        if (asPercentage) {
            double total = DataUtilities.calculateColumnTotal(dataset, column, 
                            state.getVisibleSeriesArray());
            value = value / total;
        }
    }
    return value;
}

private static class PolygonPair {
    GeneralPath left;
    GeneralPath right;
    float transY1;
    
    PolygonPair(GeneralPath left, GeneralPath right, float transY1) {
        this.left = left;
        this.right = right;
        this.transY1 = transY1;
    }
}

private PolygonPair createPolygons(double y1, double y0, double y2,
                                   double[] stack1, double[] stack0, double[] stack2,
                                   double[] stackLeft, double[] stackRight,
                                   double[] adjStackLeft, double[] adjStackRight,
                                   double xx1, double xxLeft, double xxRight,
                                   ValueAxis rangeAxis, Rectangle2D dataArea,
                                   CategoryPlot plot) {
    
    RectangleEdge edge1 = plot.getRangeAxisEdge();
    float transY1;
    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();

    if (y1 >= 0.0) {  // handle positive value
        transY1 = (float) rangeAxis.valueToJava2D(y1 + stack1[1], dataArea, edge1);
        float transStack1 = (float) rangeAxis.valueToJava2D(stack1[1], dataArea, edge1);
        float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[1], dataArea, edge1);

        // LEFT POLYGON
        if (y0 >= 0.0) {
            double yleft = (y0 + y1) / 2.0 + stackLeft[1];
            float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge1);
            left.moveTo((float) xx1, transY1);
            left.lineTo((float) xx1, transStack1);
            left.lineTo((float) xxLeft, transStackLeft);
            left.lineTo((float) xxLeft, transYLeft);
            left.closePath();
        }
        else {
            left.moveTo((float) xx1, transStack1);
            left.lineTo((float) xx1, transY1);
            left.lineTo((float) xxLeft, transStackLeft);
            left.closePath();
        }

        float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[1], dataArea, edge1);
        // RIGHT POLYGON
        if (y2 >= 0.0) {
            double yright = (y1 + y2) / 2.0 + stackRight[1];
            float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge1);
            right.moveTo((float) xx1, transStack1);
            right.lineTo((float) xx1, transY1);
            right.lineTo((float) xxRight, transYRight);
            right.lineTo((float) xxRight, transStackRight);
            right.closePath();
        }
        else {
            right.moveTo((float) xx1, transStack1);
            right.lineTo((float) xx1, transY1);
            right.lineTo((float) xxRight, transStackRight);
            right.closePath();
        }
    }
    else {  // handle negative value
        transY1 = (float) rangeAxis.valueToJava2D(y1 + stack1[0], dataArea, edge1);
        float transStack1 = (float) rangeAxis.valueToJava2D(stack1[0], dataArea, edge1);
        float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[0], dataArea, edge1);

        // LEFT POLYGON
        if (y0 >= 0.0) {
            left.moveTo((float) xx1, transStack1);
            left.lineTo((float) xx1, transY1);
            left.lineTo((float) xxLeft, transStackLeft);
            left.closePath();
        }
        else {
            double yleft = (y0 + y1) / 2.0 + stackLeft[0];
            float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge1);
            left.moveTo((float) xx1, transY1);
            left.lineTo((float) xx1, transStack1);
            left.lineTo((float) xxLeft, transStackLeft);
            left.lineTo((float) xxLeft, transYLeft);
            left.closePath();
        }
        float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[0], dataArea, edge1);

        // RIGHT POLYGON
        if (y2 >= 0.0) {
            right.moveTo((float) xx1, transStack1);
            right.lineTo((float) xx1, transY1);
            right.lineTo((float) xxRight, transStackRight);
            right.closePath();
        }
        else {
            double yright = (y1 + y2) / 2.0 + stackRight[0];
            float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge1);
            right.moveTo((float) xx1, transStack1);
            right.lineTo((float) xx1, transY1);
            right.lineTo((float) xxRight, transYRight);
            right.lineTo((float) xxRight, transStackRight);
            right.closePath();
        }
    }
    
    return new PolygonPair(left, right, transY1);
}