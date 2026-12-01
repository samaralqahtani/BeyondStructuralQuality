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

    // Get current, previous and next y-values with their stack values
    YValueContext currentValue = getYValueContext(dataset, row, column, state);
    YValueContext previousValue = getYValueContext(dataset, row, Math.max(column - 1, 0), state);
    YValueContext nextValue = getYValueContext(dataset, row, Math.min(column + 1, dataset.getColumnCount() - 1), state);

    double xx1 = domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    double xx0 = domainAxis.getCategoryStart(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    double xx2 = domainAxis.getCategoryEnd(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());

    // Calculate polygon coordinates
    PolygonCoordinates coords = calculatePolygonCoordinates(currentValue, previousValue, nextValue, 
                                                           xx1, xx0, xx2, rangeAxis, dataArea, plot);

    if (pass == 0) {
        renderPolygons(g2, state, dataset, row, column, coords, entities, dataArea);
    } else if (pass == 1) {
        drawItemLabel(g2, plot.getOrientation(), dataset, row, column, xx1, coords.transY1, currentValue.y < 0.0);
    }
}

private static class YValueContext {
    final double y;
    final double[] stack;
    final double[] stackLeft;
    final double[] stackRight;
    final double[] adjStackLeft;
    final double[] adjStackRight;
    
    YValueContext(double y, double[] stack, double[] stackLeft, double[] stackRight, 
                  double[] adjStackLeft, double[] adjStackRight) {
        this.y = y;
        this.stack = stack;
        this.stackLeft = stackLeft;
        this.stackRight = stackRight;
        this.adjStackLeft = adjStackLeft;
        this.adjStackRight = adjStackRight;
    }
}

private static class PolygonCoordinates {
    final float transY1;
    final float transStack1;
    final float transStackLeft;
    final float transStackRight;
    final GeneralPath left;
    final GeneralPath right;
    
    PolygonCoordinates(float transY1, float transStack1, float transStackLeft, 
                      float transStackRight, GeneralPath left, GeneralPath right) {
        this.transY1 = transY1;
        this.transStack1 = transStack1;
        this.transStackLeft = transStackLeft;
        this.transStackRight = transStackRight;
        this.left = left;
        this.right = right;
    }
}

private YValueContext getYValueContext(CategoryDataset dataset, int row, int column, 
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
    double[] stackPrev = getStackValues(dataset, row, Math.max(column - 1, 0), 
                                       state.getVisibleSeriesArray());
    double[] stackNext = getStackValues(dataset, row, Math.min(column + 1, 
                                                               dataset.getColumnCount() - 1), 
                                       state.getVisibleSeriesArray());
    
    double[] stackLeft = averageStackValues(stackPrev, stack);
    double[] stackRight = averageStackValues(stack, stackNext);
    double[] adjStackLeft = adjustedStackValues(stackPrev, stack);
    double[] adjStackRight = adjustedStackValues(stack, stackNext);
    
    return new YValueContext(y, stack, stackLeft, stackRight, adjStackLeft, adjStackRight);
}

private PolygonCoordinates calculatePolygonCoordinates(YValueContext current, 
                                                       YValueContext previous, 
                                                       YValueContext next,
                                                       double xx1, double xx0, double xx2,
                                                       ValueAxis rangeAxis, Rectangle2D dataArea,
                                                       CategoryPlot plot) {
    RectangleEdge edge = plot.getRangeAxisEdge();
    
    if (current.y >= 0.0) {
        return calculatePositivePolygon(current, previous, next, xx1, xx0, xx2, 
                                        rangeAxis, dataArea, edge);
    } else {
        return calculateNegativePolygon(current, previous, next, xx1, xx0, xx2, 
                                        rangeAxis, dataArea, edge);
    }
}

private PolygonCoordinates calculatePositivePolygon(YValueContext current, 
                                                   YValueContext previous, 
                                                   YValueContext next,
                                                   double xx1, double xx0, double xx2,
                                                   ValueAxis rangeAxis, Rectangle2D dataArea,
                                                   RectangleEdge edge) {
    float transY1 = (float) rangeAxis.valueToJava2D(current.y + current.stack[1], dataArea, edge);
    float transStack1 = (float) rangeAxis.valueToJava2D(current.stack[1], dataArea, edge);
    float transStackLeft = (float) rangeAxis.valueToJava2D(current.adjStackLeft[1], dataArea, edge);
    float transStackRight = (float) rangeAxis.valueToJava2D(current.adjStackRight[1], dataArea, edge);

    GeneralPath left = createPositiveLeftPolygon(xx1, xx0, transY1, transStack1, transStackLeft,
                                                previous.y, current.y, current.stackLeft[1], 
                                                rangeAxis, dataArea, edge);
    GeneralPath right = createPositiveRightPolygon(xx1, xx2, transStack1, transY1, transStackRight,
                                                   next.y, current.y, current.stackRight[1],
                                                   rangeAxis, dataArea, edge);

    return new PolygonCoordinates(transY1, transStack1, transStackLeft, transStackRight, left, right);
}

private PolygonCoordinates calculateNegativePolygon(YValueContext current, 
                                                   YValueContext previous, 
                                                   YValueContext next,
                                                   double xx1, double xx0, double xx2,
                                                   ValueAxis rangeAxis, Rectangle2D dataArea,
                                                   RectangleEdge edge) {
    float transY1 = (float) rangeAxis.valueToJava2D(current.y + current.stack[0], dataArea, edge);
    float transStack1 = (float) rangeAxis.valueToJava2D(current.stack[0], dataArea, edge);
    float transStackLeft = (float) rangeAxis.valueToJava2D(current.adjStackLeft[0], dataArea, edge);
    float transStackRight = (float) rangeAxis.valueToJava2D(current.adjStackRight[0], dataArea, edge);

    GeneralPath left = createNegativeLeftPolygon(xx1, xx0, transY1, transStack1, transStackLeft,
                                                previous.y, current.y, current.stackLeft[0],
                                                rangeAxis, dataArea, edge);
    GeneralPath right = createNegativeRightPolygon(xx1, xx2, transStack1, transY1, transStackRight,
                                                  next.y, current.y, current.stackRight[0],
                                                  rangeAxis, dataArea, edge);

    return new PolygonCoordinates(transY1, transStack1, transStackLeft, transStackRight, left, right);
}

private GeneralPath createPositiveLeftPolygon(double xx1, double xx0, float transY1, 
                                             float transStack1, float transStackLeft,
                                             double y0, double y1, double stackLeftVal,
                                             ValueAxis rangeAxis, Rectangle2D dataArea,
                                             RectangleEdge edge) {
    GeneralPath path = new GeneralPath();
    
    if (y0 >= 0.0) {
        double yleft = (y0 + y1) / 2.0 + stackLeftVal;
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge);
        path.moveTo((float) xx1, transY1);
        path.lineTo((float) xx1, transStack1);
        path.lineTo((float) xx0, transStackLeft);
        path.lineTo((float) xx0, transYLeft);
        path.closePath();
    } else {
        path.moveTo((float) xx1, transStack1);
        path.lineTo((float) xx1, transY1);
        path.lineTo((float) xx0, transStackLeft);
        path.closePath();
    }
    
    return path;
}

private GeneralPath createPositiveRightPolygon(double xx1, double xx2, float transStack1, 
                                              float transY1, float transStackRight,
                                              double y2, double y1, double stackRightVal,
                                              ValueAxis rangeAxis, Rectangle2D dataArea,
                                              RectangleEdge edge) {
    GeneralPath path = new GeneralPath();
    
    if (y2 >= 0.0) {
        double yright = (y1 + y2) / 2.0 + stackRightVal;
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge);
        path.moveTo((float) xx1, transStack1);
        path.lineTo((float) xx1, transY1);
        path.lineTo((float) xx2, transYRight);
        path.lineTo((float) xx2, transStackRight);
        path.closePath();
    } else {
        path.moveTo((float) xx1, transStack1);
        path.lineTo((float) xx1, transY1);
        path.lineTo((float) xx2, transStackRight);
        path.closePath();
    }
    
    return path;
}

private GeneralPath createNegativeLeftPolygon(double xx1, double xx0, float transY1,
                                             float transStack1, float transStackLeft,
                                             double y0, double y1, double stackLeftVal,
                                             ValueAxis rangeAxis, Rectangle2D dataArea,
                                             RectangleEdge edge) {
    GeneralPath path = new GeneralPath();
    
    if (y0 >= 0.0) {
        path.moveTo((float) xx1, transStack1);
        path.lineTo((float) xx1, transY1);
        path.lineTo((float) xx0, transStackLeft);
    } else {
        double yleft = (y0 + y1) / 2.0 + stackLeftVal;
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge);
        path.moveTo((float) xx1, transY1);
        path.lineTo((float) xx1, transStack1);
        path.lineTo((float) xx0, transStackLeft);
        path.lineTo((float) xx0, transYLeft);
        path.closePath();
    }
    
    return path;
}

private GeneralPath createNegativeRightPolygon(double xx1, double xx2, float transStack1,
                                               float transY1, float transStackRight,
                                               double y2, double y1, double stackRightVal,
                                               ValueAxis rangeAxis, Rectangle2D dataArea,
                                               RectangleEdge edge) {
    GeneralPath path = new GeneralPath();
    
    if (y2 >= 0.0) {
        path.moveTo((float) xx1, transStack1);
        path.lineTo((float) xx1, transY1);
        path.lineTo((float) xx2, transStackRight);
        path.closePath();
    } else {
        double yright = (y1 + y2) / 2.0 + stackRightVal;
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge);
        path.moveTo((float) xx1, transStack1);
        path.lineTo((float) xx1, transY1);
        path.lineTo((float) xx2, transYRight);
        path.lineTo((float) xx2, transStackRight);
        path.closePath();
    }
    
    return path;
}

private void renderPolygons(Graphics2D g2, CategoryItemRendererState state,
                           CategoryDataset dataset, int row, int column,
                           PolygonCoordinates coords, EntityCollection entities,
                           Rectangle2D dataArea) {
    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    g2.fill(coords.left);
    g2.fill(coords.right);

    // add an entity for the item...
    if (entities != null) {
        GeneralPath gp = new GeneralPath(coords.left);
        gp.append(coords.right, false);
        Shape entityArea = gp;
        addItemEntity(entities, dataset, row, column, entityArea);
    }
}