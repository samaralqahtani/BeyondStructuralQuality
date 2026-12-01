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

    // Get current, previous and next data points
    DataPoint currentPoint = getDataPoint(dataset, row, column, state, true);
    DataPoint previousPoint = getDataPoint(dataset, row, Math.max(column - 1, 0), state, false);
    DataPoint nextPoint = getDataPoint(dataset, row, Math.min(column + 1, dataset.getColumnCount() - 1), state, false);

    // Calculate x coordinates
    double xx1 = domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    double xx0 = domainAxis.getCategoryStart(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    double xx2 = domainAxis.getCategoryEnd(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    double xxLeft = xx0;
    double xxRight = xx2;

    // Calculate stack values
    double[] stackLeft = averageStackValues(previousPoint.stackValues, currentPoint.stackValues);
    double[] stackRight = averageStackValues(currentPoint.stackValues, nextPoint.stackValues);
    double[] adjStackLeft = adjustedStackValues(previousPoint.stackValues, currentPoint.stackValues);
    double[] adjStackRight = adjustedStackValues(currentPoint.stackValues, nextPoint.stackValues);

    RectangleEdge edge1 = plot.getRangeAxisEdge();

    // Create polygons for rendering
    PolygonPair polygons = createPolygons(currentPoint, previousPoint, nextPoint,
                                         xx1, xxLeft, xxRight, 
                                         stackLeft, stackRight, adjStackLeft, adjStackRight,
                                         rangeAxis, dataArea, edge1);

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
                      xx1, polygons.transY1, currentPoint.yValue < 0.0);
    }
}

private static class DataPoint {
    double yValue;
    double[] stackValues;
    
    DataPoint(double yValue, double[] stackValues) {
        this.yValue = yValue;
        this.stackValues = stackValues;
    }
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

private DataPoint getDataPoint(CategoryDataset dataset, int row, int column,
                              CategoryItemRendererState state, boolean isCurrent) {
    double yValue = 0.0;
    Number n = dataset.getValue(row, column);
    if (n != null) {
        yValue = n.doubleValue();
        if (this.renderAsPercentages && isCurrent) {
            double total = DataUtilities.calculateColumnTotal(dataset, column, 
                            state.getVisibleSeriesArray());
            yValue = yValue / total;
        }
    }
    double[] stackValues = getStackValues(dataset, row, column, state.getVisibleSeriesArray());
    return new DataPoint(yValue, stackValues);
}

private PolygonPair createPolygons(DataPoint currentPoint, DataPoint previousPoint, DataPoint nextPoint,
                                  double xx1, double xxLeft, double xxRight,
                                  double[] stackLeft, double[] stackRight, 
                                  double[] adjStackLeft, double[] adjStackRight,
                                  ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge1) {
    
    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();
    float transY1;
    
    if (currentPoint.yValue >= 0.0) {  // handle positive value
        transY1 = (float) rangeAxis.valueToJava2D(currentPoint.yValue + currentPoint.stackValues[1], 
                                                  dataArea, edge1);
        float transStack1 = (float) rangeAxis.valueToJava2D(currentPoint.stackValues[1], 
                                                           dataArea, edge1);
        float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[1], 
                                                              dataArea, edge1);

        // LEFT POLYGON
        if (previousPoint.yValue >= 0.0) {
            double yleft = (previousPoint.yValue + currentPoint.yValue) / 2.0 + stackLeft[1];
            float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge1);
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

        float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[1], 
                                                               dataArea, edge1);
        // RIGHT POLYGON
        if (nextPoint.yValue >= 0.0) {
            double yright = (currentPoint.yValue + nextPoint.yValue) / 2.0 + stackRight[1];
            float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge1);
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
    } else {  // handle negative value
        transY1 = (float) rangeAxis.valueToJava2D(currentPoint.yValue + currentPoint.stackValues[0], 
                                                  dataArea, edge1);
        float transStack1 = (float) rangeAxis.valueToJava2D(currentPoint.stackValues[0], 
                                                           dataArea, edge1);
        float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[0], 
                                                              dataArea, edge1);

        // LEFT POLYGON
        if (previousPoint.yValue >= 0.0) {
            left.moveTo((float) xx1, transStack1);
            left.lineTo((float) xx1, transY1);
            left.lineTo((float) xxLeft, transStackLeft);
            left.closePath();
        } else {
            double yleft = (previousPoint.yValue + currentPoint.yValue) / 2.0 + stackLeft[0];
            float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge1);
            left.moveTo((float) xx1, transY1);
            left.lineTo((float) xx1, transStack1);
            left.lineTo((float) xxLeft, transStackLeft);
            left.lineTo((float) xxLeft, transYLeft);
            left.closePath();
        }
        
        float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[0], 
                                                                dataArea, edge1);

        // RIGHT POLYGON
        if (nextPoint.yValue >= 0.0) {
            right.moveTo((float) xx1, transStack1);
            right.lineTo((float) xx1, transY1);
            right.lineTo((float) xxRight, transStackRight);
            right.closePath();
        } else {
            double yright = (currentPoint.yValue + nextPoint.yValue) / 2.0 + stackRight[0];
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