public void drawItem(Graphics2D g2,
                     XYItemRendererState state,
                     Rectangle2D dataArea,
                     PlotRenderingInfo info,
                     XYPlot plot,
                     ValueAxis domainAxis,
                     ValueAxis rangeAxis,
                     XYDataset dataset,
                     int series,
                     int item,
                     CrosshairState crosshairState,
                     int pass) {

    // setup for collecting optional entity info...
    Shape entityArea = null;
    EntityCollection entities = null;
    if (info != null) {
        entities = info.getOwner().getEntityCollection();
    }

    TableXYDataset tdataset = (TableXYDataset) dataset;
    PlotOrientation orientation = plot.getOrientation();

    // get the data points and stack values
    DataPointPoints points = getDataPointPoints(dataset, series, item);
    StackValues stacks = getStackValuesForPoints(tdataset, series, item, points);

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();

    // calculate transformed coordinates
    TransformedCoordinates coords = transformCoordinates(domainAxis, rangeAxis, dataArea, 
                                                          domainEdge, rangeEdge, points, stacks);

    // create polygons
    PolygonPair polygons = createPolygons(coords, stacks, orientation);

    // Get series Paint and Stroke
    Paint itemPaint = getItemPaint(series, item);
    if (pass == 0) {
        g2.setPaint(itemPaint);
        g2.fill(polygons.left);
        g2.fill(polygons.right);
    }

    // add an entity for the item...
    if (entities != null) {
        GeneralPath gp = new GeneralPath(polygons.left);
        gp.append(polygons.right, false);
        entityArea = gp;
        addEntity(entities, entityArea, dataset, series, item,
                  coords.transX1, coords.transY1);
    }
}

private DataPointPoints getDataPointPoints(XYDataset dataset, int series, int item) {
    int itemCount = dataset.getItemCount(series);
    
    // current point
    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    if (Double.isNaN(y1)) {
        y1 = 0.0;
    }
    
    // previous point
    int prevIndex = Math.max(item - 1, 0);
    double x0 = dataset.getXValue(series, prevIndex);
    double y0 = dataset.getYValue(series, prevIndex);
    if (Double.isNaN(y0)) {
        y0 = 0.0;
    }
    
    // next point
    int nextIndex = Math.min(item + 1, itemCount - 1);
    double x2 = dataset.getXValue(series, nextIndex);
    double y2 = dataset.getYValue(series, nextIndex);
    if (Double.isNaN(y2)) {
        y2 = 0.0;
    }
    
    // calculate averages
    double xleft = (x0 + x1) / 2.0;
    double xright = (x1 + x2) / 2.0;
    
    return new DataPointPoints(x0, y0, x1, y1, x2, y2, xleft, xright, prevIndex, nextIndex);
}

private StackValues getStackValuesForPoints(TableXYDataset tdataset, int series, int item, 
                                          DataPointPoints points) {
    double[] stack1 = getStackValues(tdataset, series, item);
    double[] stack0 = getStackValues(tdataset, series, points.prevIndex);
    double[] stack2 = getStackValues(tdataset, series, points.nextIndex);
    
    double[] stackLeft = averageStackValues(stack0, stack1);
    double[] stackRight = averageStackValues(stack1, stack2);
    double[] adjStackLeft = adjustedStackValues(stack0, stack1);
    double[] adjStackRight = adjustedStackValues(stack1, stack2);
    
    return new StackValues(stack0, stack1, stack2, stackLeft, stackRight, 
                           adjStackLeft, adjStackRight);
}

private TransformedCoordinates transformCoordinates(ValueAxis domainAxis, ValueAxis rangeAxis,
                                                 Rectangle2D dataArea, RectangleEdge domainEdge,
                                                 RectangleEdge rangeEdge, DataPointPoints points,
                                                 StackValues stacks) {
    float transX1 = (float) domainAxis.valueToJava2D(points.x1, dataArea, domainEdge);
    float transXLeft = (float) domainAxis.valueToJava2D(points.xleft, dataArea, domainEdge);
    float transXRight = (float) domainAxis.valueToJava2D(points.xright, dataArea, domainEdge);

    if (this.roundXCoordinates) {
        transX1 = Math.round(transX1);
        transXLeft = Math.round(transXLeft);
        transXRight = Math.round(transXRight);
    }
    
    float transY1;
    if (points.y1 >= 0.0) {
        transY1 = (float) rangeAxis.valueToJava2D(points.y1 + stacks.stack1[1], dataArea, rangeEdge);
    } else {
        transY1 = (float) rangeAxis.valueToJava2D(points.y1 + stacks.stack1[0], dataArea, rangeEdge);
    }
    
    float transStack1 = (float) rangeAxis.valueToJava2D(
        points.y1 >= 0.0 ? stacks.stack1[1] : stacks.stack1[0], dataArea, rangeEdge);
    float transStackLeft = (float) rangeAxis.valueToJava2D(
        points.y1 >= 0.0 ? stacks.adjStackLeft[1] : stacks.adjStackLeft[0], dataArea, rangeEdge);
    float transStackRight = (float) rangeAxis.valueToJava2D(
        points.y1 >= 0.0 ? stacks.adjStackRight[1] : stacks.adjStackRight[0], dataArea, rangeEdge);
        
    return new TransformedCoordinates(transX1, transXLeft, transXRight, transY1, 
                                     transStack1, transStackLeft, transStackRight);
}

private PolygonPair createPolygons(TransformedCoordinates coords, StackValues stacks,
                                 PlotOrientation orientation) {
    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();
    
    // determine if handling positive or negative value
    boolean isPositive = coords.transY1 <= coords.transStack1; // y1 >= 0 case
    
    createLeftPolygon(left, coords, stacks, orientation, isPositive);
    createRightPolygon(right, coords, stacks, orientation, isPositive);
    
    return new PolygonPair(left, right);
}

private void createLeftPolygon(GeneralPath left, TransformedCoordinates coords,
                              StackValues stacks, PlotOrientation orientation, 
                              boolean isPositive) {
    if (isPositive) {
        createPositiveLeftPolygon(left, coords, stacks, orientation);
    } else {
        createNegativeLeftPolygon(left, coords, stacks, orientation);
    }
}

private void createPositiveLeftPolygon(GeneralPath left, TransformedCoordinates coords,
                                      StackValues stacks, PlotOrientation orientation) {
    if (stacks.stack0[1] >= 0.0) { // y0 >= 0.0
        double yleft = (stacks.stack0[1] + stacks.stack1[1]) / 2.0 + stacks.stackLeft[1];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, rangeEdge);
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(coords.transX1, coords.transY1);
            left.lineTo(coords.transX1, coords.transStack1);
            left.lineTo(coords.transXLeft, coords.transStackLeft);
            left.lineTo(coords.transXLeft, transYLeft);
        } else {
            left.moveTo(coords.transY1, coords.transX1);
            left.lineTo(coords.transStack1, coords.transX1);
            left.lineTo(coords.transStackLeft, coords.transXLeft);
            left.lineTo(transYLeft, coords.transXLeft);
        }
        left.closePath();
    } else {
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(coords.transX1, coords.transStack1);
            left.lineTo(coords.transX1, coords.transY1);
            left.lineTo(coords.transXLeft, coords.transStackLeft);
        } else {
            left.moveTo(coords.transStack1, coords.transX1);
            left.lineTo(coords.transY1, coords.transX1);
            left.lineTo(coords.transStackLeft, coords.transXLeft);
        }
        left.closePath();
    }
}

private void createNegativeLeftPolygon(GeneralPath left, TransformedCoordinates coords,
                                      StackValues stacks, PlotOrientation orientation) {
    if (stacks.stack0[1] >= 0.0) { // y0 >= 0.0
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(coords.transX1, coords.transStack1);
            left.lineTo(coords.transX1, coords.transY1);
            left.lineTo(coords.transXLeft, coords.transStackLeft);
        } else {
            left.moveTo(coords.transStack1, coords.transX1);
            left.lineTo(coords.transY1, coords.transX1);
            left.lineTo(coords.transStackLeft, coords.transXLeft);
        }
        left.closePath();
    } else {
        double yleft = (stacks.stack0[0] + stacks.stack1[0]) / 2.0 + stacks.stackLeft[0];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, rangeEdge);
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(coords.transX1, coords.transY1);
            left.lineTo(coords.transX1, coords.transStack1);
            left.lineTo(coords.transXLeft, coords.transStackLeft);
            left.lineTo(coords.transXLeft, transYLeft);
        } else {
            left.moveTo(coords.transY1, coords.transX1);
            left.lineTo(coords.transStack1, coords.transX1);
            left.lineTo(coords.transStackLeft, coords.transXLeft);
            left.lineTo(transYLeft, coords.transXLeft);
        }
        left.closePath();
    }
}

private void createRightPolygon(GeneralPath right, TransformedCoordinates coords,
                               StackValues stacks, PlotOrientation orientation,
                               boolean isPositive) {
    if (isPositive) {
        createPositiveRightPolygon(right, coords, stacks, orientation);
    } else {
        createNegativeRightPolygon(right, coords, stacks, orientation);
    }
}

private void createPositiveRightPolygon(GeneralPath right, TransformedCoordinates coords,
                                       StackValues stacks, PlotOrientation orientation) {
    if (stacks.stack2[1] >= 0.0) { // y2 >= 0.0
        double yright = (stacks.stack1[1] + stacks.stack2[1]) / 2.0 + stacks.stackRight[1];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, rangeEdge);
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(coords.transX1, coords.transStack1);
            right.lineTo(coords.transX1, coords.transY1);
            right.lineTo(coords.transXRight, transYRight);
            right.lineTo(coords.transXRight, coords.transStackRight);
        } else {
            right.moveTo(coords.transStack1, coords.transX1);
            right.lineTo(coords.transY1, coords.transX1);
            right.lineTo(transYRight, coords.transXRight);
            right.lineTo(coords.transStackRight, coords.transXRight);
        }
        right.closePath();
    } else {
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(coords.transX1, coords.transStack1);
            right.lineTo(coords.transX1, coords.transY1);
            right.lineTo(coords.transXRight, coords.transStackRight);
        } else {
            right.moveTo(coords.transStack1, coords.transX1);
            right.lineTo(coords.transY1, coords.transX1);
            right.lineTo(coords.transStackRight, coords.transXRight);
        }
        right.closePath();
    }
}

private void createNegativeRightPolygon(GeneralPath right, TransformedCoordinates coords,
                                        StackValues stacks, PlotOrientation orientation) {
    if (stacks.stack2[1] >= 0.0) { // y2 >= 0.0
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(coords.transX1, coords.transStack1);
            right.lineTo(coords.transX1, coords.transY1);
            right.lineTo(coords.transXRight, coords.transStackRight);
        } else {
            right.moveTo(coords.transStack1, coords.transX1);
            right.lineTo(coords.transY1, coords.transX1);
            right.lineTo(coords.transStackRight, coords.transXRight);
        }
        right.closePath();
    } else {
        double yright = (stacks.stack1[0] + stacks.stack2[0]) / 2.0 + stacks.stackRight[0];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, rangeEdge);
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(coords.transX1, coords.transStack1);
            right.lineTo(coords.transX1, coords.transY1);
            right.lineTo(coords.transXRight, transYRight);
            right.lineTo(coords.transXRight, coords.transStackRight);
        } else {
            right.moveTo(coords.transStack1, coords.transX1);
            right.lineTo(coords.transY1, coords.transX1);
            right.lineTo(transYRight, coords.transXRight);
            right.lineTo(coords.transStackRight, coords.transXRight);
        }
        right.closePath();
    }
}

// Helper classes
private static class DataPointPoints {
    final double x0, y0, x1, y1, x2, y2, xleft, xright;
    final int prevIndex, nextIndex;
    
    DataPointPoints(double x0, double y0, double x1, double y1, double x2, double y2,
                   double xleft, double xright, int prevIndex, int nextIndex) {
        this.x0 = x0;
        this.y0 = y0;
        this.x1 = x1;
        this.y1 = y1;
        this.x2 = x2;
        this.y2 = y2;
        this.xleft = xleft;
        this.xright = xright;
        this.prevIndex = prevIndex;
        this.nextIndex = nextIndex;
    }
}

private static class StackValues {
    final double[] stack0, stack1, stack2, stackLeft, stackRight, adjStackLeft, adjStackRight;
    
    StackValues(double[] stack0, double[] stack1, double[] stack2,
               double[] stackLeft, double[] stackRight,
               double[] adjStackLeft, double[] adjStackRight) {
        this.stack0 = stack0;
        this.stack1 = stack1;
        this.stack2 = stack2;
        this.stackLeft = stackLeft;
        this.stackRight = stackRight;
        this.adjStackLeft = adjStackLeft;
        this.adjStackRight = adjStackRight;
    }
}

private static class TransformedCoordinates {
    final float transX1, transXLeft, transXRight, transY1, transStack1, transStackLeft, transStackRight;
    
    TransformedCoordinates(float transX1, float transXLeft, float transXRight,
                          float transY1, float transStack1, float transStackLeft, 
                          float transStackRight) {
        this.transX1 = transX1;
        this.transXLeft = transXLeft;
        this.transXRight = transXRight;
        this.transY1 = transY1;
        this.transStack1 = transStack1;
        this.transStackLeft = transStackLeft;
        this.transStackRight = transStackRight;
    }
}

private static class PolygonPair {
    final GeneralPath left;
    final GeneralPath right;
    
    PolygonPair(GeneralPath left, GeneralPath right) {
        this.left = left;
        this.right = right;
    }
}