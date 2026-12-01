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
    double y1 = getValue(dataset, row, column, state);
    double[] stack1 = getStackValues(dataset, row, column, state.getVisibleSeriesArray());
    
    double y0 = getValue(dataset, row, Math.max(column - 1, 0), state);
    double[] stack0 = getStackValues(dataset, row, Math.max(column - 1, 0), state.getVisibleSeriesArray());

    int itemCount = dataset.getColumnCount();
    double y2 = getValue(dataset, row, Math.min(column + 1, itemCount - 1), state);
    double[] stack2 = getStackValues(dataset, row, Math.min(column + 1, itemCount - 1), state.getVisibleSeriesArray());

    // Calculate x coordinates
    double xx1 = domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    double xx0 = domainAxis.getCategoryStart(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    double xx2 = domainAxis.getCategoryEnd(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    double xxLeft = xx0;
    double xxRight = xx2;

    // Calculate averaged stack values
    double[] stackLeft = averageStackValues(stack0, stack1);
    double[] stackRight = averageStackValues(stack1, stack2);
    double[] adjStackLeft = adjustedStackValues(stack0, stack1);
    double[] adjStackRight = adjustedStackValues(stack1, stack2);

    RectangleEdge edge1 = plot.getRangeAxisEdge();

    // Create polygons
    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();
    
    float transY1;
    if (y1 >= 0.0) {
        transY1 = createPositivePolygons(left, right, y1, y0, y2, stack1, stack0, stack2, 
                                        stackLeft, stackRight, adjStackLeft, adjStackRight,
                                        xx1, xxLeft, xxRight, rangeAxis, dataArea, edge1);
    } else {
        transY1 = createNegativePolygons(left, right, y1, y0, y2, stack1, stack0, stack2, 
                                        stackLeft, stackRight, adjStackLeft, adjStackRight,
                                        xx1, xxLeft, xxRight, rangeAxis, dataArea, edge1);
    }

    if (pass == 0) {
        Paint itemPaint = getItemPaint(row, column);
        g2.setPaint(itemPaint);
        g2.fill(left);
        g2.fill(right);

        // add an entity for the item...
        if (entities != null) {
            GeneralPath gp = new GeneralPath(left);
            gp.append(right, false);
            entityArea = gp;
            addItemEntity(entities, dataset, row, column, entityArea);
        }
    }
    else if (pass == 1) {
        drawItemLabel(g2, plot.getOrientation(), dataset, row, column,
                      xx1, transY1, y1 < 0.0);
    }
}

private double getValue(CategoryDataset dataset, int row, int column,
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
    return y;
}

private float createPositivePolygons(GeneralPath left, GeneralPath right,
                                   double y1, double y0, double y2,
                                   double[] stack1, double[] stack0, double[] stack2,
                                   double[] stackLeft, double[] stackRight,
                                   double[] adjStackLeft, double[] adjStackRight,
                                   double xx1, double xxLeft, double xxRight,
                                   ValueAxis rangeAxis, Rectangle2D dataArea, 
                                   RectangleEdge edge) {
    
    float transY1 = (float) rangeAxis.valueToJava2D(y1 + stack1[1], dataArea, edge);
    float transStack1 = (float) rangeAxis.valueToJava2D(stack1[1], dataArea, edge);
    float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[1], dataArea, edge);

    // LEFT POLYGON
    if (y0 >= 0.0) {
        double yleft = (y0 + y1) / 2.0 + stackLeft[1];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge);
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

    float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[1], dataArea, edge);
    // RIGHT POLYGON
    if (y2 >= 0.0) {
        double yright = (y1 + y2) / 2.0 + stackRight[1];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge);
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
    
    return transY1;
}

private float createNegativePolygons(GeneralPath left, GeneralPath right,
                                   double y1, double y0, double y2,
                                   double[] stack1, double[] stack0, double[] stack2,
                                   double[] stackLeft, double[] stackRight,
                                   double[] adjStackLeft, double[] adjStackRight,
                                   double xx1, double xxLeft, double xxRight,
                                   ValueAxis rangeAxis, Rectangle2D dataArea, 
                                   RectangleEdge edge) {
    
    float transY1 = (float) rangeAxis.valueToJava2D(y1 + stack1[0], dataArea, edge);
    float transStack1 = (float) rangeAxis.valueToJava2D(stack1[0], dataArea, edge);
    float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[0], dataArea, edge);

    // LEFT POLYGON
    if (y0 >= 0.0) {
        left.moveTo((float) xx1, transStack1);
        left.lineTo((float) xx1, transY1);
        left.lineTo((float) xxLeft, transStackLeft);
        left.closePath();
    }
    else {
        double yleft = (y0 + y1) / 2.0 + stackLeft[0];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge);
        left.moveTo((float) xx1, transY1);
        left.lineTo((float) xx1, transStack1);
        left.lineTo((float) xxLeft, transStackLeft);
        left.lineTo((float) xxLeft, transYLeft);
        left.closePath();
    }
    
    float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[0], dataArea, edge);

    // RIGHT POLYGON
    if (y2 >= 0.0) {
        right.moveTo((float) xx1, transStack1);
        right.lineTo((float) xx1, transY1);
        right.lineTo((float) xxRight, transStackRight);
        right.closePath();
    }
    else {
        double yright = (y1 + y2) / 2.0 + stackRight[0];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge);
        right.moveTo((float) xx1, transStack1);
        right.lineTo((float) xx1, transY1);
        right.lineTo((float) xxRight, transYRight);
        right.lineTo((float) xxRight, transStackRight);
        right.closePath();
    }
    
    return transY1;
}