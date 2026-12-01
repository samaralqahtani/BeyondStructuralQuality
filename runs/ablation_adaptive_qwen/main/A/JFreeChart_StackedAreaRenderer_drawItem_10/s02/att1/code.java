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

    // Get current point data
    PointData currentPoint = getPointData(dataset, row, column, state, dataArea, domainAxis, plot);
    
    // Get previous point data
    PointData previousPoint = getPointData(dataset, row, Math.max(column - 1, 0), state, dataArea, domainAxis, plot);
    
    // Get next point data
    int itemCount = dataset.getColumnCount();
    PointData nextPoint = getPointData(dataset, row, Math.min(column + 1, itemCount - 1), state, dataArea, domainAxis, plot);

    // Calculate stack values
    double[] stackLeft = averageStackValues(previousPoint.stackValues, currentPoint.stackValues);
    double[] stackRight = averageStackValues(currentPoint.stackValues, nextPoint.stackValues);
    double[] adjStackLeft = adjustedStackValues(previousPoint.stackValues, currentPoint.stackValues);
    double[] adjStackRight = adjustedStackValues(currentPoint.stackValues, nextPoint.stackValues);

    // Create polygons
    PolygonPair polygons = createPolygons(currentPoint, previousPoint, nextPoint, 
                                         stackLeft, stackRight, adjStackLeft, adjStackRight,
                                         rangeAxis, dataArea, plot);

    if (pass == 0) {
        renderPolygons(g2, state, dataset, row, column, polygons, entities);
    } else if (pass == 1) {
        drawItemLabel(g2, plot.getOrientation(), dataset, row, column,
                      currentPoint.x, polygons.transY1, currentPoint.y < 0.0);
    }
}

private PointData getPointData(CategoryDataset dataset, int row, int column, 
                              CategoryItemRendererState state, Rectangle2D dataArea,
                              CategoryAxis domainAxis, CategoryPlot plot) {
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
    
    double[] stackValues = getStackValues(dataset, row, column, state.getVisibleSeriesArray());
    double x = domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, 
                                           plot.getDomainAxisEdge());
    
    return new PointData(x, y, stackValues);
}

private PolygonPair createPolygons(PointData current, PointData previous, PointData next,
                                  double[] stackLeft, double[] stackRight, 
                                  double[] adjStackLeft, double[] adjStackRight,
                                  ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot) {
    
    RectangleEdge edge = plot.getRangeAxisEdge();
    float transY1;
    float transStack1;
    float transStackLeft;
    float transStackRight;
    
    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();
    
    if (current.y >= 0.0) {  // handle positive value
        transY1 = (float) rangeAxis.valueToJava2D(current.y + current.stackValues[1], dataArea, edge);
        transStack1 = (float) rangeAxis.valueToJava2D(current.stackValues[1], dataArea, edge);
        transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[1], dataArea, edge);
        transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[1], dataArea, edge);

        // LEFT POLYGON
        if (previous.y >= 0.0) {
            double yleft = (previous.y + current.y) / 2.0 + stackLeft[1];
            float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge);
            left.moveTo((float) current.x, transY1);
            left.lineTo((float) current.x, transStack1);
            left.lineTo((float) previous.x, transStackLeft);
            left.lineTo((float) previous.x, transYLeft);
            left.closePath();
        } else {
            left.moveTo((float) current.x, transStack1);
            left.lineTo((float) current.x, transY1);
            left.lineTo((float) previous.x, transStackLeft);
            left.closePath();
        }

        // RIGHT POLYGON
        if (next.y >= 0.0) {
            double yright = (current.y + next.y) / 2.0 + stackRight[1];
            float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge);
            right.moveTo((float) current.x, transStack1);
            right.lineTo((float) current.x, transY1);
            right.lineTo((float) next.x, transYRight);
            right.lineTo((float) next.x, transStackRight);
            right.closePath();
        } else {
            right.moveTo((float) current.x, transStack1);
            right.lineTo((float) current.x, transY1);
            right.lineTo((float) next.x, transStackRight);
            right.closePath();
        }
    } else {  // handle negative value
        transY1 = (float) rangeAxis.valueToJava2D(current.y + current.stackValues[0], dataArea, edge);
        transStack1 = (float) rangeAxis.valueToJava2D(current.stackValues[0], dataArea, edge);
        transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[0], dataArea, edge);
        transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[0], dataArea, edge);

        // LEFT POLYGON
        if (previous.y >= 0.0) {
            left.moveTo((float) current.x, transStack1);
            left.lineTo((float) current.x, transY1);
            left.lineTo((float) previous.x, transStackLeft);
        } else {
            double yleft = (previous.y + current.y) / 2.0 + stackLeft[0];
            float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge);
            left.moveTo((float) current.x, transY1);
            left.lineTo((float) current.x, transStack1);
            left.lineTo((float) previous.x, transStackLeft);
            left.lineTo((float) previous.x, transYLeft);
            left.closePath();
        }

        // RIGHT POLYGON
        if (next.y >= 0.0) {
            right.moveTo((float) current.x, transStack1);
            right.lineTo((float) current.x, transY1);
            right.lineTo((float) next.x, transStackRight);
            right.closePath();
        } else {
            double yright = (current.y + next.y) / 2.0 + stackRight[0];
            float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge);
            right.moveTo((float) current.x, transStack1);
            right.lineTo((float) current.x, transY1);
            right.lineTo((float) next.x, transYRight);
            right.lineTo((float) next.x, transStackRight);
            right.closePath();
        }
    }
    
    return new PolygonPair(left, right, transY1, transStack1);
}

private void renderPolygons(Graphics2D g2, CategoryItemRendererState state,
                           CategoryDataset dataset, int row, int column,
                           PolygonPair polygons, EntityCollection entities) {
    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    g2.fill(polygons.left);
    g2.fill(polygons.right);

    // add an entity for the item...
    if (entities != null) {
        GeneralPath gp = new GeneralPath(polygons.left);
        gp.append(polygons.right, false);
        Shape entityArea = gp;
        addItemEntity(entities, dataset, row, column, entityArea);
    }
}

// Helper classes to encapsulate related data
private static class PointData {
    final double x;
    final double y;
    final double[] stackValues;
    
    PointData(double x, double y, double[] stackValues) {
        this.x = x;
        this.y = y;
        this.stackValues = stackValues;
    }
}

private static class PolygonPair {
    final GeneralPath left;
    final GeneralPath right;
    final float transY1;
    final float transStack1;
    
    PolygonPair(GeneralPath left, GeneralPath right, float transY1, float transStack1) {
        this.left = left;
        this.right = right;
        this.transY1 = transY1;
        this.transStack1 = transStack1;
    }
}