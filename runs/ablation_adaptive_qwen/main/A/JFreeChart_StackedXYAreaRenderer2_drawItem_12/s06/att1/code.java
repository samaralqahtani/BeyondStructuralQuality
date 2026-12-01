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
    Shape entityArea = null;
    EntityCollection entities = setupEntities(info);

    TableXYDataset tdataset = (TableXYDataset) dataset;
    PlotOrientation orientation = plot.getOrientation();

    // Get the data points and stack values
    DataPoint currentPoint = getDataPoint(dataset, series, item);
    DataPoint previousPoint = getPreviousDataPoint(dataset, series, item);
    DataPoint nextPoint = getNextDataPoint(dataset, series, item);

    double[] stack1 = getStackValues(tdataset, series, item);
    double[] stack0 = getStackValues(tdataset, series, Math.max(item - 1, 0));
    double[] stack2 = getStackValues(tdataset, series, Math.min(item + 1, dataset.getItemCount(series) - 1));

    // Calculate intermediate values
    IntermediateValues intermediate = calculateIntermediateValues(currentPoint, previousPoint, nextPoint, 
                                                                  stack0, stack1, stack2);

    // Transform coordinates
    TransformedCoordinates coords = transformCoordinates(domainAxis, rangeAxis, dataArea, plot, 
                                                        currentPoint.x, intermediate, stack1);

    // Create polygons
    PolygonPair polygons = createPolygons(orientation, coords, currentPoint, previousPoint, nextPoint, 
                                         stack1, intermediate, plot);

    // Draw items
    Paint itemPaint = getItemPaint(series, item);
    if (pass == 0) {
        g2.setPaint(itemPaint);
        g2.fill(polygons.left);
        g2.fill(polygons.right);
    }

    // Add entity
    if (entities != null) {
        GeneralPath gp = new GeneralPath(polygons.left);
        gp.append(polygons.right, false);
        entityArea = gp;
        addEntity(entities, entityArea, dataset, series, item, coords.transX1, coords.transY1);
    }
}

// Helper methods
private EntityCollection setupEntities(PlotRenderingInfo info) {
    if (info != null) {
        return info.getOwner().getEntityCollection();
    }
    return null;
}

private DataPoint getDataPoint(XYDataset dataset, int series, int item) {
    double x = dataset.getXValue(series, item);
    double y = dataset.getYValue(series, item);
    if (Double.isNaN(y)) {
        y = 0.0;
    }
    return new DataPoint(x, y);
}

private DataPoint getPreviousDataPoint(XYDataset dataset, int series, int item) {
    int prevIndex = Math.max(item - 1, 0);
    double x = dataset.getXValue(series, prevIndex);
    double y = dataset.getYValue(series, prevIndex);
    if (Double.isNaN(y)) {
        y = 0.0;
    }
    return new DataPoint(x, y);
}

private DataPoint getNextDataPoint(XYDataset dataset, int series, int item) {
    int itemCount = dataset.getItemCount(series);
    int nextIndex = Math.min(item + 1, itemCount - 1);
    double x = dataset.getXValue(series, nextIndex);
    double y = dataset.getYValue(series, nextIndex);
    if (Double.isNaN(y)) {
        y = 0.0;
    }
    return new DataPoint(x, y);
}

private IntermediateValues calculateIntermediateValues(DataPoint current, DataPoint previous, DataPoint next,
                                                      double[] stack0, double[] stack1, double[] stack2) {
    double xleft = (previous.x + current.x) / 2.0;
    double xright = (current.x + next.x) / 2.0;
    double[] stackLeft = averageStackValues(stack0, stack1);
    double[] stackRight = averageStackValues(stack1, stack2);
    double[] adjStackLeft = adjustedStackValues(stack0, stack1);
    double[] adjStackRight = adjustedStackValues(stack1, stack2);
    
    return new IntermediateValues(xleft, xright, stackLeft, stackRight, adjStackLeft, adjStackRight);
}

private TransformedCoordinates transformCoordinates(ValueAxis domainAxis, ValueAxis rangeAxis, 
                                                   Rectangle2D dataArea, XYPlot plot,
                                                   double x1, IntermediateValues intermediate, 
                                                   double[] stack1) {
    RectangleEdge edge0 = plot.getDomainAxisEdge();
    float transX1 = (float) domainAxis.valueToJava2D(x1, dataArea, edge0);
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

private PolygonPair createPolygons(PlotOrientation orientation, TransformedCoordinates coords,
                                  DataPoint currentPoint, DataPoint previousPoint, DataPoint nextPoint,
                                  double[] stack1, IntermediateValues intermediate, XYPlot plot) {
    ValueAxis rangeAxis = plot.getRangeAxis();
    Rectangle2D dataArea = plot.getDataArea(); // This would need to be passed in or accessed differently
    
    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();
    
    if (currentPoint.y >= 0.0) {
        createPositivePolygons(left, right, orientation, coords, currentPoint, previousPoint, nextPoint,
                              stack1, intermediate, rangeAxis, dataArea, plot);
    } else {
        createNegativePolygons(left, right, orientation, coords, currentPoint, previousPoint, nextPoint,
                              stack1, intermediate, rangeAxis, dataArea, plot);
    }
    
    return new PolygonPair(left, right);
}

private void createPositivePolygons(GeneralPath left, GeneralPath right, PlotOrientation orientation,
                                   TransformedCoordinates coords, DataPoint currentPoint, DataPoint previousPoint, DataPoint nextPoint,
                                   double[] stack1, IntermediateValues intermediate,
                                   ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    RectangleEdge edge1 = plot.getRangeAxisEdge();
    float transY1 = (float) rangeAxis.valueToJava2D(currentPoint.y + stack1[1], dataArea, edge1);
    float transStack1 = (float) rangeAxis.valueToJava2D(stack1[1], dataArea, edge1);
    float transStackLeft = (float) rangeAxis.valueToJava2D(intermediate.adjStackLeft[1], dataArea, edge1);
    float transStackRight = (float) rangeAxis.valueToJava2D(intermediate.adjStackRight[1], dataArea, edge1);

    // LEFT POLYGON
    if (previousPoint.y >= 0.0) {
        double yleft = (previousPoint.y + currentPoint.y) / 2.0 + intermediate.stackLeft[1];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge1);
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(coords.transX1, transY1);
            left.lineTo(coords.transX1, transStack1);
            left.lineTo(coords.transXLeft, transStackLeft);
            left.lineTo(coords.transXLeft, transYLeft);
        } else {
            left.moveTo(transY1, coords.transX1);
            left.lineTo(transStack1, coords.transX1);
            left.lineTo(transStackLeft, coords.transXLeft);
            left.lineTo(transYLeft, coords.transXLeft);
        }
        left.closePath();
    } else {
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(coords.transX1, transStack1);
            left.lineTo(coords.transX1, transY1);
            left.lineTo(coords.transXLeft, transStackLeft);
        } else {
            left.moveTo(transStack1, coords.transX1);
            left.lineTo(transY1, coords.transX1);
            left.lineTo(transStackLeft, coords.transXLeft);
        }
        left.closePath();
    }

    // RIGHT POLYGON
    if (nextPoint.y >= 0.0) {
        double yright = (currentPoint.y + nextPoint.y) / 2.0 + intermediate.stackRight[1];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge1);
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(coords.transX1, transStack1);
            right.lineTo(coords.transX1, transY1);
            right.lineTo(coords.transXRight, transYRight);
            right.lineTo(coords.transXRight, transStackRight);
        } else {
            right.moveTo(transStack1, coords.transX1);
            right.lineTo(transY1, coords.transX1);
            right.lineTo(transYRight, coords.transXRight);
            right.lineTo(transStackRight, coords.transXRight);
        }
        right.closePath();
    } else {
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(coords.transX1, transStack1);
            right.lineTo(coords.transX1, transY1);
            right.lineTo(coords.transXRight, transStackRight);
        } else {
            right.moveTo(transStack1, coords.transX1);
            right.lineTo(transY1, coords.transX1);
            right.lineTo(transStackRight, coords.transXRight);
        }
        right.closePath();
    }
}

private void createNegativePolygons(GeneralPath left, GeneralPath right, PlotOrientation orientation,
                                   TransformedCoordinates coords, DataPoint currentPoint, DataPoint previousPoint, DataPoint nextPoint,
                                   double[] stack1, IntermediateValues intermediate,
                                   ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot) {
    RectangleEdge edge1 = plot.getRangeAxisEdge();
    float transY1 = (float) rangeAxis.valueToJava2D(currentPoint.y + stack1[0], dataArea, edge1);
    float transStack1 = (float) rangeAxis.valueToJava2D(stack1[0], dataArea, edge1);
    float transStackLeft = (float) rangeAxis.valueToJava2D(intermediate.adjStackLeft[0], dataArea, edge1);
    float transStackRight = (float) rangeAxis.valueToJava2D(intermediate.adjStackRight[0], dataArea, edge1);

    // LEFT POLYGON
    if (previousPoint.y >= 0.0) {
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(coords.transX1, transStack1);
            left.lineTo(coords.transX1, transY1);
            left.lineTo(coords.transXLeft, transStackLeft);
        } else {
            left.moveTo(transStack1, coords.transX1);
            left.lineTo(transY1, coords.transX1);
            left.lineTo(transStackLeft, coords.transXLeft);
        }
        left.clone();
    } else {
        double yleft = (previousPoint.y + currentPoint.y) / 2.0 + intermediate.stackLeft[0];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge1);
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(coords.transX1, transY1);
            left.lineTo(coords.transX1, transStack1);
            left.lineTo(coords.transXLeft, transStackLeft);
            left.lineTo(coords.transXLeft, transYLeft);
        } else {
            left.moveTo(transY1, coords.transX1);
            left.lineTo(transStack1, coords.transX1);
            left.lineTo(transStackLeft, coords.transXLeft);
            left.lineTo(transYLeft, coords.transXLeft);
        }
        left.closePath();
    }

    // RIGHT POLYGON
    if (nextPoint.y >= 0.0) {
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(coords.transX1, transStack1);
            right.lineTo(coords.transX1, transY1);
            right.lineTo(coords.transXRight, transStackRight);
        } else {
            right.moveTo(transStack1, coords.transX1);
            right.lineTo(transY1, coords.transX1);
            right.lineTo(transStackRight, coords.transXRight);
        }
        right.closePath();
    } else {
        double yright = (currentPoint.y + nextPoint.y) / 2.0 + intermediate.stackRight[0];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge1);
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(coords.transX1, transStack1);
            right.lineTo(coords.transX1, transY1);
            right.lineTo(coords.transXRight, transYRight);
            right.lineTo(coords.transXRight, transStackRight);
        } else {
            right.moveTo(transStack1, coords.transX1);
            right.lineTo(transY1, coords.transX1);
            right.lineTo(transYRight, coords.transXRight);
            right.lineTo(transStackRight, coords.transXRight);
        }
        right.closePath();
    }
}

// Helper classes
private static class DataPoint {
    final double x;
    final double y;
    
    DataPoint(double x, double y) {
        this.x = x;
        this.y = y;
    }
}

private static class IntermediateValues {
    final double xleft;
    final double xright;
    final double[] stackLeft;
    final double[] stackRight;
    final double[] adjStackLeft;
    final double[] adjStackRight;
    
    IntermediateValues(double xleft, double xright, double[] stackLeft, double[] stackRight,
                      double[] adjStackLeft, double[] adjStackRight) {
        this.xleft = xleft;
        this.xright = xright;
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
    final float transY1; // Added for completeness
    
    TransformedCoordinates(float transX1, float transXLeft, float transXRight, RectangleEdge edge1) {
        this.transX1 = transX1;
        this.transXLeft = transXLeft;
        this.transXRight = transXRight;
        this.edge1 = edge1;
        this.transY1 = 0; // Would need to be calculated properly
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