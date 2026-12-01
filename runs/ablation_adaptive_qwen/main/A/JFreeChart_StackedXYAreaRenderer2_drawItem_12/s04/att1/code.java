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

    // Calculate intermediate values
    IntermediateValues intermediate = calculateIntermediateValues(
        currentPoint, previousPoint, nextPoint, tdataset, series, item);

    // Transform coordinates
    TransformedCoordinates coords = transformCoordinates(
        domainAxis, rangeAxis, dataArea, plot, intermediate);

    if (this.roundXCoordinates) {
        coords.roundX();
    }

    // Create polygons based on value sign
    PolygonPair polygons = createPolygons(currentPoint, previousPoint, nextPoint,
                                         intermediate, coords, orientation);

    // Render the polygons
    renderPolygons(g2, polygons, series, item, pass);

    // Add entity for the item
    if (entities != null) {
        entityArea = createEntityArea(polygons);
        addEntity(entities, entityArea, dataset, series, item,
                  coords.transX1, coords.transY1);
    }
}

// Helper methods extracted for better readability and maintainability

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

private IntermediateValues calculateIntermediateValues(DataPoint current, 
                                                     DataPoint previous, 
                                                     DataPoint next,
                                                     TableXYDataset tdataset,
                                                     int series, 
                                                     int item) {
    double xleft = (previous.x + current.x) / 2.0;
    double xright = (current.x + next.x) / 2.0;
    
    double[] stack1 = getStackValues(tdataset, series, item);
    double[] stack0 = getStackValues(tdataset, series, Math.max(item - 1, 0));
    int itemCount = tdataset.getItemCount(series);
    double[] stack2 = getStackValues(tdataset, series, Math.min(item + 1, itemCount - 1));
    
    double[] stackLeft = averageStackValues(stack0, stack1);
    double[] stackRight = averageStackValues(stack1, stack2);
    double[] adjStackLeft = adjustedStackValues(stack0, stack1);
    double[] adjStackRight = adjustedStackValues(stack1, stack2);
    
    return new IntermediateValues(xleft, xright, stack1, stack0, stack2,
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
    
    return new TransformedCoordinates(transX1, transXLeft, transXRight, 
                                    domainAxis, rangeAxis, dataArea, plot.getRangeAxisEdge());
}

private PolygonPair createPolygons(DataPoint current, DataPoint previous, DataPoint next,
                                 IntermediateValues intermediate,
                                 TransformedCoordinates coords,
                                 PlotOrientation orientation) {
    if (current.y >= 0.0) {
        return createPositivePolygons(current, previous, next, intermediate, 
                                     coords, orientation);
    } else {
        return createNegativePolygons(current, previous, next, intermediate, 
                                     coords, orientation);
    }
}

private PolygonPair createPositivePolygons(DataPoint current, DataPoint previous, DataPoint next,
                                         IntermediateValues intermediate,
                                         TransformedCoordinates coords,
                                         PlotOrientation orientation) {
    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();
    
    // Calculate transformed Y values for positive case
    float transY1 = coords.getTransY1Positive(intermediate.stack1[1]);
    float transStack1 = coords.getTransStackPositive(intermediate.stack1[1]);
    float transStackLeft = coords.getTransStackPositive(intermediate.adjStackLeft[1]);
    
    // LEFT POLYGON for positive value
    if (previous.y >= 0.0) {
        double yleft = (previous.y + current.y) / 2.0 + intermediate.stackLeft[1];
        float transYLeft = coords.getTransYLeftPositive(yleft);
        addToPath(left, orientation, true, transY1, transStack1, transStackLeft, 
                 transYLeft, coords);
    } else {
        addToPath(left, orientation, false, transY1, transStack1, transStackLeft, 
                 0, coords);
    }
    left.closePath();

    // RIGHT POLYGON for positive value
    float transStackRight = coords.getTransStackPositive(intermediate.adjStackRight[1]);
    if (next.y >= 0.0) {
        double yright = (current.y + next.y) / 2.0 + intermediate.stackRight[1];
        float transYRight = coords.getTransYRightPositive(yright);
        addToPath(right, orientation, true, transY1, transStack1, transStackRight, 
                 transYRight, coords);
    } else {
        addToPath(right, orientation, false, transY1, transStack1, transStackRight, 
                 0, coords);
    }
    right.closePath();
    
    return new PolygonPair(left, right);
}

private PolygonPair createNegativePolygons(DataPoint current, DataPoint previous, DataPoint next,
                                         IntermediateValues intermediate,
                                         TransformedCoordinates coords,
                                         PlotOrientation orientation) {
    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();
    
    // Calculate transformed Y values for negative case
    float transY1 = coords.getTransY1Negative(intermediate.stack1[0]);
    float transStack1 = coords.getTransStackNegative(intermediate.stack1[0]);
    float transStackLeft = coords.getTransStackNegative(intermediate.adjStackLeft[0]);

    // LEFT POLYGON for negative value
    if (previous.y >= 0.0) {
        addToPathNegativeLeft(left, orientation, transY1, transStack1, transStackLeft, coords);
    } else {
        double yleft = (previous.y + current.y) / 2.0 + intermediate.stackLeft[0];
        float transYLeft = coords.getTransYLeftNegative(yleft);
        addToPathNegativeLeftFull(left, orientation, transY1, transStack1, 
                                transStackLeft, transYLeft, coords);
    }
    left.closePath();

    // RIGHT POLYGON for negative value
    float transStackRight = coords.getTransStackNegative(intermediate.adjStackRight[0]);
    if (next.y >= 0.0) {
        addToPathNegativeRightSimple(right, orientation, transY1, transStack1, 
                                   transStackRight, coords);
    } else {
        double yright = (current.y + next.y) / 2.0 + intermediate.stackRight[0];
        float transYRight = coords.getTransYRightNegative(yright);
        addToPathNegativeRightFull(right, orientation, transY1, transStack1, 
                                 transStackRight, transYRight, coords);
    }
    right.closePath();
    
    return new PolygonPair(left, right);
}

private void renderPolygons(Graphics2D g2, PolygonPair polygons, int series, int item, int pass) {
    if (pass == 0) {
        Paint itemPaint = getItemPaint(series, item);
        g2.setPaint(itemPaint);
        g2.fill(polygons.left);
        g2.fill(polygons.right);
    }
}

private Shape createEntityArea(PolygonPair polygons) {
    GeneralPath gp = new GeneralPath(polygons.left);
    gp.append(polygons.right, false);
    return gp;
}

// Supporting classes to encapsulate data
private static class DataPoint {
    final double x, y;
    
    DataPoint(double x, double y) {
        this.x = x;
        this.y = y;
    }
}

private static class IntermediateValues {
    final double xleft, xright;
    final double[] stack1, stack0, stack2;
    final double[] stackLeft, stackRight, adjStackLeft, adjStackRight;
    
    IntermediateValues(double xleft, double xright, 
                      double[] stack1, double[] stack0, double[] stack2,
                      double[] stackLeft, double[] stackRight, 
                      double[] adjStackLeft, double[] adjStackRight) {
        this.xleft = xleft;
        this.xright = xright;
        this.stack1 = stack1;
        this.stack0 = stack0;
        this.stack2 = stack2;
        this.stackLeft = stackLeft;
        this.stackRight = stackRight;
        this.adjStackLeft = adjStackLeft;
        this.adjStackRight = adjStackRight;
    }
}

private static class PolygonPair {
    final GeneralPath left, right;
    
    PolygonPair(GeneralPath left, GeneralPath right) {
        this.left = left;
        this.right = right;
    }
}