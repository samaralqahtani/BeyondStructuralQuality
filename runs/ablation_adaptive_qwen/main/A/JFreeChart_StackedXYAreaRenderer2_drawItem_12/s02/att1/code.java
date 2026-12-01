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

    // Setup for collecting optional entity info...
    EntityCollection entities = setupEntityCollection(info);
    TableXYDataset tdataset = (TableXYDataset) dataset;
    PlotOrientation orientation = plot.getOrientation();

    // Get current data point
    DataPoint currentPoint = getCurrentDataPoint(dataset, series, item);
    
    // Get adjacent points for hotspot calculation
    DataPoint previousPoint = getPreviousDataPoint(dataset, series, item);
    DataPoint nextPoint = getNextDataPoint(dataset, series, item);

    // Calculate intermediate values
    IntermediateValues intermediate = calculateIntermediateValues(
        currentPoint, previousPoint, nextPoint);

    // Transform coordinates
    TransformedCoordinates transformed = transformCoordinates(
        domainAxis, rangeAxis, dataArea, plot, intermediate);

    // Create polygons based on value sign
    PolygonPair polygons = createPolygons(
        currentPoint, previousPoint, nextPoint, intermediate, 
        transformed, orientation, rangeAxis, dataArea);

    // Draw the polygons
    drawPolygons(g2, polygons, series, item, pass);

    // Add entity for the item
    if (entities != null) {
        addEntity(entities, polygons, dataset, series, item,
                  transformed.transX1, transformed.transY1);
    }
}

private EntityCollection setupEntityCollection(PlotRenderingInfo info) {
    if (info != null) {
        return info.getOwner().getEntityCollection();
    }
    return null;
}

private DataPoint getCurrentDataPoint(XYDataset dataset, int series, int item) {
    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    if (Double.isNaN(y1)) {
        y1 = 0.0;
    }
    return new DataPoint(x1, y1, item);
}

private DataPoint getPreviousDataPoint(XYDataset dataset, int series, int item) {
    int prevIndex = Math.max(item - 1, 0);
    double x0 = dataset.getXValue(series, prevIndex);
    double y0 = dataset.getYValue(series, prevIndex);
    if (Double.isNaN(y0)) {
        y0 = 0.0;
    }
    return new DataPoint(x0, y0, prevIndex);
}

private DataPoint getNextDataPoint(XYDataset dataset, int series, int item) {
    int itemCount = dataset.getItemCount(series);
    int nextIndex = Math.min(item + 1, itemCount - 1);
    double x2 = dataset.getXValue(series, nextIndex);
    double y2 = dataset.getYValue(series, nextIndex);
    if (Double.isNaN(y2)) {
        y2 = 0.0;
    }
    return new DataPoint(x2, y2, nextIndex);
}

private IntermediateValues calculateIntermediateValues(
        DataPoint current, DataPoint previous, DataPoint next) {
    
    double xleft = (previous.x + current.x) / 2.0;
    double xright = (current.x + next.x) / 2.0;
    
    // Assuming getStackValues is available in scope
    double[] stackCurrent = getStackValues((TableXYDataset) dataset, series, current.index);
    double[] stackPrev = getStackValues((TableXYDataset) dataset, series, previous.index);
    double[] stackNext = getStackValues((TableXYDataset) dataset, series, next.index);
    
    double[] stackLeft = averageStackValues(stackPrev, stackCurrent);
    double[] stackRight = averageStackValues(stackCurrent, stackNext);
    double[] adjStackLeft = adjustedStackValues(stackPrev, stackCurrent);
    double[] adjStackRight = adjustedStackValues(stackCurrent, stackNext);
    
    return new IntermediateValues(xleft, xright, stackCurrent, stackPrev, stackNext,
                                  stackLeft, stackRight, adjStackLeft, adjStackRight);
}

private TransformedCoordinates transformCoordinates(ValueAxis domainAxis,
                                                   ValueAxis rangeAxis,
                                                   Rectangle2D dataArea,
                                                   XYPlot plot,
                                                   IntermediateValues intermediate) {
    
    RectangleEdge edge0 = plot.getDomainAxisEdge();
    float transX1 = (float) domainAxis.valueToJava2D(intermediate.current.x, dataArea, edge0);
    float transXLeft = (float) domainAxis.valueToJava2D(intermediate.xleft, dataArea, edge0);
    float transXRight = (float) domainAxis.valueToJava2D(intermediate.xright, dataArea, edge0);

    if (this.roundXCoordinates) {
        transX1 = Math.round(transX1);
        transXLeft = Math.round(transXLeft);
        transXRight = Math.round(transXRight);
    }
    
    RectangleEdge edge1 = plot.getRangeAxisEdge();
    
    return new TransformedCoordinates(transX1, transXLeft, transXRight, edge1);
}

private PolygonPair createPolygons(DataPoint current, DataPoint previous, DataPoint next,
                                  IntermediateValues intermediate,
                                  TransformedCoordinates transformed,
                                  PlotOrientation orientation,
                                  ValueAxis rangeAxis,
                                  Rectangle2D dataArea) {
    
    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();
    
    if (current.y >= 0.0) {
        createPositiveValuePolygons(left, right, current, previous, next,
                                   intermediate, transformed, orientation,
                                   rangeAxis, dataArea);
    } else {
        createNegativeValuePolygons(left, right, current, previous, next,
                                   intermediate, transformed, orientation,
                                   rangeAxis, dataArea);
    }
    
    return new PolygonPair(left, right);
}

private void createPositiveValuePolygons(GeneralPath left, GeneralPath right,
                                         DataPoint current, DataPoint previous, DataPoint next,
                                         IntermediateValues intermediate,
                                         TransformedCoordinates transformed,
                                         PlotOrientation orientation,
                                         ValueAxis rangeAxis,
                                         Rectangle2D dataArea) {
    
    float transY1 = (float) rangeAxis.valueToJava2D(current.y + intermediate.stackCurrent[1], 
                                                   dataArea, transformed.edge1);
    float transStack1 = (float) rangeAxis.valueToJava2D(intermediate.stackCurrent[1],
                                                        dataArea, transformed.edge1);
    float transStackLeft = (float) rangeAxis.valueToJava2D(
        intermediate.adjStackLeft[1], dataArea, transformed.edge1);
    
    // LEFT POLYGON for positive value
    if (previous.y >= 0.0) {
        double yleft = (previous.y + current.y) / 2.0 + intermediate.stackLeft[1];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, transformed.edge1);
        createLeftPolygonForPositiveWithPositivePrevious(left, transformed, transY1, 
                                                        transStack1, transStackLeft, 
                                                        transYLeft, orientation);
    } else {
        createLeftPolygonForPositiveWithNegativePrevious(left, transformed, 
                                                        transStack1, transY1, 
                                                        transStackLeft, orientation);
    }
    left.closePath();
    
    float transStackRight = (float) rangeAxis.valueToJava2D(
        intermediate.adjStackRight[1], dataArea, transformed.edge1);
    
    // RIGHT POLYGON for positive value
    if (next.y >= 0.0) {
        double yright = (current.y + next.y) / 2.0 + intermediate.stackRight[1];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, transformed.edge1);
        createRightPolygonForPositiveWithPositiveNext(right, transformed,
                                                     transStack1, transY1,
                                                     transYRight, transStackRight,
                                                     orientation);
    } else {
        createRightPolygonForPositiveWithNegativeNext(right, transformed,
                                                     transStack1, transY1,
                                                     transStackRight, orientation);
    }
    right.closePath();
}

private void createNegativeValuePolygons(GeneralPath left, GeneralPath right,
                                        DataPoint current, DataPoint previous, DataPoint next,
                                        IntermediateValues intermediate,
                                        TransformedCoordinates transformed,
                                        PlotOrientation orientation,
                                        ValueAxis rangeAxis,
                                        Rectangle2D dataArea) {
    
    float transY1 = (float) rangeAxis.valueToJava2D(current.y + intermediate.stackCurrent[0],
                                                   dataArea, transformed.edge1);
    float transStack1 = (float) rangeAxis.valueToJava2D(intermediate.stackCurrent[0],
                                                        dataArea, transformed.edge1);
    float transStackLeft = (float) rangeAxis.valueToJava2D(
        intermediate.adjStackLeft[0], dataArea, transformed.edge1);
    
    // LEFT POLYGON for negative value
    if (previous.y >= 0.0) {
        createLeftPolygonForNegativeWithPositivePrevious(left, transformed,
                                                        transStack1, transY1,
                                                        transStackLeft, orientation);
    } else {
        double yleft = (previous.y + current.y) / 2.0 + intermediate.stackLeft[0];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, transformed.edge1);
        createLeftPolygonForNegativeWithNegativePrevious(left, transformed,
                                                         transY1, transStack1,
                                                         transStackLeft, transYLeft,
                                                         orientation);
    }
    left.closePath();
    
    float transStackRight = (float) rangeAxis.valueToJava2D(
        intermediate.adjStackRight[0], dataArea, transformed.edge1);
    
    // RIGHT POLYGON for negative value
    if (next.y >= 0.0) {
        createRightPolygonForNegativeWithPositiveNext(right, transformed,
                                                      transStack1, transY1,
                                                      transStackRight, orientation);
    } else {
        double yright = (current.y + next.y) / 2.0 + intermediate.stackRight[0];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, transformed.edge1);
        createRightPolygonForNegativeWithNegativeNext(right, transformed,
                                                     transStack1, transY1,
                                                     transYRight, transStackRight,
                                                     orientation);
    }
    right.closePath();
}

private void drawPolygons(Graphics2D g2, PolygonPair polygons, 
                         int series, int item, int pass) {
    Paint itemPaint = getItemPaint(series, item);
    if (pass == 0) {
        g2.setPaint(itemPaint);
        g2.fill(polygons.left);
        g2.fill(polygons.right);
    }
}

private void addEntity(EntityCollection entities, PolygonPair polygons,
                      XYDataset dataset, int series, int item,
                      float transX1, float transY1) {
    GeneralPath gp = new GeneralPath(polygons.left);
    gp.append(polygons.right, false);
    Shape entityArea = gp;
    addEntity(entities, entityArea, dataset, series, item, transX1, transY1);
}

// Helper classes to encapsulate related data
private static class DataPoint {
    final double x;
    final double y;
    final int index;
    
    DataPoint(double x, double y, int index) {
        this.x = x;
        this.y = y;
        this.index = index;
    }
}

private static class IntermediateValues {
    final double xleft;
    final double xright;
    final double[] stackCurrent;
    final double[] stackPrev;
    final double[] stackNext;
    final double[] stackLeft;
    final double[] stackRight;
    final double[] adjStackLeft;
    final double[] adjStackRight;
    
    IntermediateValues(double xleft, double xright,
                      double[] stackCurrent, double[] stackPrev, double[] stackNext,
                      double[] stackLeft, double[] stackRight,
                      double[] adjStackLeft, double[] adjStackRight) {
        this.xleft = xleft;
        this.xright = xright;
        this.stackCurrent = stackCurrent;
        this.stackPrev = stackPrev;
        this.stackNext = stackNext;
        this.stackLeft = stackLeft;
        this.stackRight = stackRight;
        this.adjStackLeft = adjStackLeft;
        this.adjStackRight = adjStackRight;
    }
}

private static class TransformedCoordinates {
    final float transX1;
    final float transXLeft;
    final float transXRight;
    final RectangleEdge edge1;
    final float transY1;
    
    TransformedCoordinates(float transX1, float transXLeft, float transXRight,
                           RectangleEdge edge1) {
        this.transX1 = transX1;
        this.transXLeft = transXLeft;
        this.transXRight = transXRight;
        this.edge1 = edge1;
        this.transY1 = 0; // Will be calculated later
    }
    
    TransformedCoordinates(float transX1, float transXLeft, float transXRight,
                           RectangleEdge edge1, float transY1) {
        this.transX1 = transX1;
        this.transXLeft = transXLeft;
        this.transXRight = transXRight;
        this.edge1 = edge1;
        this.transY1 = transY1;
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

// Simplified polygon creation methods
private void createLeftPolygonForPositiveWithPositivePrevious(GeneralPath left,
                                                              TransformedCoordinates transformed,
                                                              float transY1, float transStack1,
                                                              float transStackLeft, float transYLeft,
                                                              PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        left.moveTo(transformed.transX1, transY1);
        left.lineTo(transformed.transX1, transStack1);
        left.lineTo(transformed.transXLeft, transStackLeft);
        left.lineTo(transformed.transXLeft, transYLeft);
    } else {
        left.moveTo(transY1, transformed.transX1);
        left.lineTo(transStack1, transformed.transX1);
        left.lineTo(transStackLeft, transformed.transXLeft);
        left.lineTo(transYLeft, transformed.transXLeft);
    }
}

private void createLeftPolygonForPositiveWithNegativePrevious(GeneralPath left,
                                                             TransformedCoordinates transformed,
                                                             float transStack1, float transY1,
                                                             float transStackLeft,
                                                             PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        left.moveTo(transformed.transX1, transStack1);
        left.lineTo(transformed.transX1, transY1);
        left.lineTo(transformed.transXLeft, transStackLeft);
    } else {
        left.moveTo(transStack1, transformed.transX1);
        left.lineTo(transY1, transformed.transX1);
        left.lineTo(transStackLeft, transformed.transXLeft);
    }
}

private void createRightPolygonForPositiveWithPositiveNext(GeneralPath right,
                                                          TransformedCoordinates transformed,
                                                          float transStack1, float transY1,
                                                          float transYRight, float transStackRight,
                                                          PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        right.moveTo(transformed.transX1, transStack1);
        right.lineTo(transformed.transX1, transY1);
        right.lineTo(transformed.transXRight, transYRight);
        right.lineTo(transformed.transXRight, transStackRight);
    } else {
        right.moveTo(transStack1, transformed.transX1);
        right.lineTo(transY1, transformed.transX1);
        right.lineTo(transYRight, transformed.transXRight);
        right.lineTo(transStackRight, transformed.transXRight);
    }
}

private void createRightPolygonForPositiveWithNegativeNext(GeneralPath right,
                                                          TransformedCoordinates transformed,
                                                          float transStack1, float transY1,
                                                          float transStackRight,
                                                          PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        right.moveTo(transformed.transX1, transStack1);
        right.lineTo(transformed.transX1, transY1);
        right.lineTo(transformed.transXRight, transStackRight);
    } else {
        right.moveTo(transStack1, transformed.transX1);
        right.lineTo(transY1, transformed.transX1);
        right.lineTo(transStackRight, transformed.transXRight);
    }
}

private void createLeftPolygonForNegativeWithPositivePrevious(GeneralPath left,
                                                             TransformedCoordinates transformed,
                                                             float transStack1, float transY1,
                                                             float transStackLeft,
                                                             PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        left.moveTo(transformed.transX1, transStack1);
        left.lineTo(transformed.transX1, transY1);
        left.lineTo(transformed.transXLeft, transStackLeft);
    } else {
        left.moveTo(transStack1, transformed.transX1);
        left.lineTo(transY1, transformed.transX1);
        left.lineTo(transStackLeft, transformed.transXLeft);
    }
}

private void createLeftPolygonForNegativeWithNegativePrevious(GeneralPath left,
                                                            TransformedCoordinates transformed,
                                                            float transY1, float transStack1,
                                                            float transStackLeft, float transYLeft,
                                                            PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        left.moveTo(transformed.transX1, transY1);
        left.lineTo(transformed.transX1, transStack1);
        left.lineTo(transformed.transXLeft, transStackLeft);
        left.lineTo(transformed.transXLeft, transYLeft);
    } else {
        left.moveTo(transY1, transformed.transX1);
        left.lineTo(transStack1, transformed.transX1);
        left.lineTo(transStackLeft, transformed.transXLeft);
        left.lineTo(transYLeft, transformed.transXLeft);
    }
}

private void createRightPolygonForNegativeWithPositiveNext(GeneralPath right,
                                                          TransformedCoordinates transformed,
                                                          float transStack1, float transY1,
                                                          float transStackRight,
                                                          PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        right.moveTo(transformed.transX1, transStack1);
        right.lineTo(transformed.transX1, transY1);
        right.lineTo(transformed.transXRight, transStackRight);
    } else {
        right.moveTo(transStack1, transformed.transX1);
        right.lineTo(transY1, transformed.transX1);
        right.lineTo(transStackRight, transformed.transXRight);
    }
}

private void createRightPolygonForNegativeWithNegativeNext(GeneralPath right,
                                                           TransformedCoordinates transformed,
                                                           float transStack1, float transY1,
                                                           float transYRight, float transStackRight,
                                                           PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        right.moveTo(transformed.transX1, transStack1);
        right.lineTo(transformed.transX1, transY1);
        right.lineTo(transformed.transXRight, transYRight);
        right.lineTo(transformed.transXRight, transStackRight);
    } else {
        right.moveTo(transStack1, transformed.transX1);
        right.lineTo(transY1, transformed.transX1);
        right.lineTo(transYRight, transformed.transXRight);
        right.lineTo(transStackRight, transformed.transXRight);
    }
}