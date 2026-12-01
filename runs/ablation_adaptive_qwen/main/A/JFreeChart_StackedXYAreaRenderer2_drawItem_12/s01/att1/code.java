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

    double xleft = (previousPoint.x + currentPoint.x) / 2.0;
    double xright = (currentPoint.x + nextPoint.x) / 2.0;
    
    double[] stackLeft = averageStackValues(previousPoint.stack, currentPoint.stack);
    double[] stackRight = averageStackValues(currentPoint.stack, nextPoint.stack);
    double[] adjStackLeft = adjustedStackValues(previousPoint.stack, currentPoint.stack);
    double[] adjStackRight = adjustedStackValues(currentPoint.stack, nextPoint.stack);

    // Transform coordinates
    CoordinateTransformer transformer = new CoordinateTransformer(domainAxis, rangeAxis, dataArea, plot);
    TransformedCoordinates coords = transformer.transform(currentPoint, xleft, xright);

    if (this.roundXCoordinates) {
        coords.roundX();
    }

    // Create polygons based on value sign
    PolygonPair polygons = createPolygons(currentPoint, previousPoint, nextPoint, 
                                         stackLeft, stackRight, adjStackLeft, adjStackRight,
                                         coords, orientation, transformer);

    // Render the polygons
    renderPolygons(g2, polygons, series, item, pass);

    // Add entity for the item
    if (entities != null) {
        GeneralPath gp = new GeneralPath(polygons.left);
        gp.append(polygons.right, false);
        entityArea = gp;
        addEntity(entities, entityArea, dataset, series, item, coords.transX1, coords.transY1);
    }
}

// Helper methods to reduce complexity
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
    TableXYDataset tdataset = (TableXYDataset) dataset;
    double[] stack = getStackValues(tdataset, series, item);
    return new DataPoint(x, y, stack);
}

private DataPoint getPreviousDataPoint(XYDataset dataset, int series, int item) {
    int prevIndex = Math.max(item - 1, 0);
    double x = dataset.getXValue(series, prevIndex);
    double y = dataset.getYValue(series, prevIndex);
    if (Double.isNaN(y)) {
        y = 0.0;
    }
    TableXYDataset tdataset = (TableXYDataset) dataset;
    double[] stack = getStackValues(tdataset, series, prevIndex);
    return new DataPoint(x, y, stack);
}

private DataPoint getNextDataPoint(XYDataset dataset, int series, int item) {
    int itemCount = dataset.getItemCount(series);
    int nextIndex = Math.min(item + 1, itemCount - 1);
    double x = dataset.getXValue(series, nextIndex);
    double y = dataset.getYValue(series, nextIndex);
    if (Double.isNaN(y)) {
        y = 0.0;
    }
    TableXYDataset tdataset = (TableXYDataset) dataset;
    double[] stack = getStackValues(tdataset, series, nextIndex);
    return new DataPoint(x, y, stack);
}

private PolygonPair createPolygons(DataPoint current, DataPoint previous, DataPoint next,
                                  double[] stackLeft, double[] stackRight, 
                                  double[] adjStackLeft, double[] adjStackRight,
                                  TransformedCoordinates coords,
                                  PlotOrientation orientation,
                                  CoordinateTransformer transformer) {
    
    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();
    
    if (current.y >= 0.0) {
        createPositiveValuePolygons(left, right, current, previous, next,
                                   stackLeft, stackRight, adjStackLeft, adjStackRight,
                                   coords, orientation, transformer);
    } else {
        createNegativeValuePolygons(left, right, current, previous, next,
                                   stackLeft, stackRight, adjStackLeft, adjStackRight,
                                   coords, orientation, transformer);
    }
    
    return new PolygonPair(left, right);
}

private void createPositiveValuePolygons(GeneralPath left, GeneralPath right,
                                        DataPoint current, DataPoint previous, DataPoint next,
                                        double[] stackLeft, double[] stackRight,
                                        double[] adjStackLeft, double[] adjStackRight,
                                        TransformedCoordinates coords,
                                        PlotOrientation orientation,
                                        CoordinateTransformer transformer) {
    
    // Left polygon for positive value
    if (previous.y >= 0.0) {
        double yleft = (previous.y + current.y) / 2.0 + stackLeft[1];
        float transYLeft = transformer.transformY(yleft);
        createLeftPolygonPositive(left, coords, transYLeft, adjStackLeft, orientation);
    } else {
        createLeftPolygonNegativeTransition(left, coords, adjStackLeft, orientation);
    }

    // Right polygon for positive value
    if (next.y >= 0.0) {
        double yright = (current.y + next.y) / 2.0 + stackRight[1];
        float transYRight = transformer.transformY(yright);
        createRightPolygonPositive(right, coords, transYRight, adjStackRight, orientation);
    } else {
        createRightPolygonNegativeTransition(right, coords, adjStackRight, orientation);
    }
}

private void createNegativeValuePolygons(GeneralPath left, GeneralPath right,
                                       DataPoint current, DataPoint previous, DataPoint next,
                                       double[] stackLeft, double[] stackRight,
                                       double[] adjStackLeft, double[] adjStackRight,
                                       TransformedCoordinates coords,
                                       PlotOrientation orientation,
                                       CoordinateTransformer transformer) {
    
    // Left polygon for negative value
    if (previous.y >= 0.0) {
        createLeftPolygonFromPositive(left, coords, adjStackLeft, orientation);
    } else {
        double yleft = (previous.y + current.y) / 2.0 + stackLeft[0];
        float transYLeft = transformer.transformY(yleft);
        createLeftPolygonNegative(left, coords, transYLeft, adjStackLeft, orientation);
    }

    // Right polygon for negative value
    if (next.y >= 0.0) {
        createRightPolygonToPositive(right, coords, adjStackRight, orientation);
    } else {
        double yright = (current.y + next.y) / 2.0 + stackRight[0];
        float transYRight = transformer.transformY(yright);
        createRightPolygonNegative(right, coords, transYRight, adjStackRight, orientation);
    }
}

private void renderPolygons(Graphics2D g2, PolygonPair polygons, int series, int item, int pass) {
    if (pass == 0) {
        Paint itemPaint = getItemPaint(series, item);
        g2.setPaint(itemPaint);
        g2.fill(polygons.left);
        g2.fill(polygons.right);
    }
}

private void createLeftPolygonPositive(GeneralPath path, TransformedCoordinates coords,
                                     float transYLeft, double[] adjStackLeft,
                                     PlotOrientation orientation) {
    float transStackLeft = (float) coords.transformer.rangeAxis.valueToJava2D(
            adjStackLeft[1], coords.transformer.dataArea, coords.transformer.edge1);
    
    if (orientation == PlotOrientation.VERTICAL) {
        path.moveTo(coords.transX1, coords.transY1);
        path.lineTo(coords.transX1, coords.transStack1);
        path.lineTo(coords.transXLeft, transStackLeft);
        path.lineTo(coords.transXLeft, transYLeft);
    } else {
        path.moveTo(coords.transY1, coords.transX1);
        path.lineTo(coords.transStack1, coords.transX1);
        path.lineTo(transStackLeft, coords.transXLeft);
        path.lineTo(transYLeft, coords.transXLeft);
    }
    path.closePath();
}

private void createLeftPolygonNegativeTransition(GeneralPath path, TransformedCoordinates coords,
                                               double[] adjStackLeft, PlotOrientation orientation) {
    float transStackLeft = (float) coords.transformer.rangeAxis.valueToJava2D(
            adjStackLeft[1], coords.transformer.dataArea, coords.transformer.edge1);
    
    if (orientation == PlotOrientation.VERTICAL) {
        path.moveTo(coords.transX1, coords.transStack1);
        path.lineTo(coords.transX1, coords.transY1);
        path.lineTo(coords.transXLeft, transStackLeft);
    } else {
        path.moveTo(coords.transStack1, coords.transX1);
        path.lineTo(coords.transY1, coords.transX1);
        path.lineTo(transStackLeft, coords.transXLeft);
    }
    path.closePath();
}

private void createRightPolygonPositive(GeneralPath path, TransformedCoordinates coords,
                                      float transYRight, double[] adjStackRight,
                                      PlotOrientation orientation) {
    float transStackRight = (float) coords.transformer.rangeAxis.valueToJava2D(
            adjStackRight[1], coords.transformer.dataArea, coords.transformer.edge1);
    
    if (orientation == PlotOrientation.VERTICAL) {
        path.moveTo(coords.transX1, coords.transStack1);
        path.lineTo(coords.transX1, coords.transY1);
        path.lineTo(coords.transXRight, transYRight);
        path.lineTo(coords.transXRight, transStackRight);
    } else {
        path.moveTo(coords.transStack1, coords.transX1);
        path.lineTo(coords.transY1, coords.transX1);
        path.lineTo(transYRight, coords.transXRight);
        path.lineTo(transStackRight, coords.transXRight);
    }
    path.closePath();
}

private void createRightPolygonNegativeTransition(GeneralPath path, TransformedCoordinates coords,
                                                double[] adjStackRight, PlotOrientation orientation) {
    float transStackRight = (float) coords.transformer.rangeAxis.valueToJava2D(
            adjStackRight[1], coords.transformer.dataArea, coords.transformer.edge1);
    
    if (orientation == PlotOrientation.VERTICAL) {
        path.moveTo(coords.transX1, coords.transStack1);
        path.lineTo(coords.transX1, coords.transY1);
        path.lineTo(coords.transXRight, transStackRight);
    } else {
        path.moveTo(coords.transStack1, coords.transX1);
        path.lineTo(coords.transY1, coords.transX1);
        path.lineTo(transStackRight, coords.transXRight);
    }
    path.closePath();
}

private void createLeftPolygonFromPositive(GeneralPath path, TransformedCoordinates coords,
                                         double[] adjStackLeft, PlotOrientation orientation) {
    float transStackLeft = (float) coords.transformer.rangeAxis.valueToJava2D(
            adjStackLeft[0], coords.transformer.dataArea, coords.transformer.edge1);
    
    if (orientation == PlotOrientation.VERTICAL) {
        path.moveTo(coords.transX1, coords.transStack1);
        path.lineTo(coords.transX1, coords.transY1);
        path.lineTo(coords.transXLeft, transStackLeft);
    } else {
        path.moveTo(coords.transStack1, coords.transX1);
        path.lineTo(coords.transY1, coords.transX1);
        path.lineTo(transStackLeft, coords.transXLeft);
    }
    path.closePath();
}

private void createLeftPolygonNegative(GeneralPath path, TransformedCoordinates coords,
                                     float transYLeft, double[] adjStackLeft,
                                     PlotOrientation orientation) {
    float transStackLeft = (float) coords.transformer.rangeAxis.valueToJava2D(
            adjStackLeft[0], coords.transformer.dataArea, coords.transformer.edge1);
    
    if (orientation == PlotOrientation.VERTICAL) {
        path.moveTo(coords.transX1, coords.transY1);
        path.lineTo(coords.transX1, coords.transStack1);
        path.lineTo(coords.transXLeft, transStackLeft);
        path.lineTo(coords.transXLeft, transYLeft);
    } else {
        path.moveTo(coords.transY1, coords.transX1);
        path.lineTo(coords.transStack1, coords.transX1);
        path.lineTo(transStackLeft, coords.transXLeft);
        path.lineTo(transYLeft, coords.transXLeft);
    }
    path.closePath();
}

private void createRightPolygonToPositive(GeneralPath path, TransformedCoordinates coords,
                                        double[] adjStackRight, PlotOrientation orientation) {
    float transStackRight = (float) coords.transformer.rangeAxis.valueToJava2D(
            adjStackRight[0], coords.transformer.dataArea, coords.transformer.edge1);
    
    if (orientation == PlotOrientation.VERTICAL) {
        path.moveTo(coords.transX1, coords.transStack1);
        path.lineTo(coords.transX1, coords.transY1);
        path.lineTo(coords.transXRight, transStackRight);
    } else {
        path.moveTo(coords.transStack1, coords.transX1);
        path.lineTo(coords.transY1, coords.transX1);
        path.lineTo(transStackRight, coords.transXRight);
    }
    path.closePath();
}

private void createRightPolygonNegative(GeneralPath path, TransformedCoordinates coords,
                                      float transYRight, double[] adjStackRight,
                                      PlotOrientation orientation) {
    float transStackRight = (float) coords.transformer.rangeAxis.valueToJava2D(
            adjStackRight[0], coords.transformer.dataArea, coords.transformer.edge1);
    
    if (orientation == PlotOrientation.VERTICAL) {
        path.moveTo(coords.transX1, coords.transStack1);
        path.lineTo(coords.transX1, coords.transY1);
        path.lineTo(coords.transXRight, transYRight);
        path.lineTo(coords.transXRight, transStackRight);
    } else {
        path.moveTo(coords.transStack1, coords.transX1);
        path.lineTo(coords.transY1, coords.transX1);
        path.lineTo(transYRight, coords.transXRight);
        path.lineTo(transStackRight, coords.transXRight);
    }
    path.closePath();
}

// Helper classes to encapsulate data
private static class DataPoint {
    final double x;
    final double y;
    final double[] stack;
    
    DataPoint(double x, double y, double[] stack) {
        this.x = x;
        this.y = y;
        this.stack = stack;
    }
}

private static class TransformedCoordinates {
    final float transX1;
    final float transY1;
    final float transXLeft;
    final float transXRight;
    final float transStack1;
    final CoordinateTransformer transformer;
    
    TransformedCoordinates(float transX1, float transY1, float transXLeft, float transXRight, 
                          float transStack1, CoordinateTransformer transformer) {
        this.transX1 = transX1;
        this.transY1 = transY1;
        this.transXLeft = transXLeft;
        this.transXRight = transXRight;
        this.transStack1 = transStack1;
        this.transformer = transformer;
    }
    
    void roundX() {
        // Rounding logic would be implemented here if needed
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

private static class CoordinateTransformer {
    final ValueAxis domainAxis;
    final ValueAxis rangeAxis;
    final Rectangle2D dataArea;
    final XYPlot plot;
    final RectangleEdge edge0;
    final RectangleEdge edge1;
    
    CoordinateTransformer(ValueAxis domainAxis, ValueAxis rangeAxis, 
                         Rectangle2D dataArea, XYPlot plot) {
        this.domainAxis = domainAxis;
        this.rangeAxis = rangeAxis;
        this.dataArea = dataArea;
        this.plot = plot;
        this.edge0 = plot.getDomainAxisEdge();
        this.edge1 = plot.getRangeAxisEdge();
    }
    
    TransformedCoordinates transform(DataPoint point, double xleft, double xright) {
        float transX1 = (float) domainAxis.valueToJava2D(point.x, dataArea, edge0);
        float transXLeft = (float) domainAxis.valueToJava2D(xleft, dataArea, edge0);
        float transXRight = (float) domainAxis.valueToJava2D(xright, dataArea, edge0);
        float transY1 = (float) rangeAxis.valueToJava2D(point.y, dataArea, edge1);
        float transStack1 = (float) rangeAxis.valueToJava2D(point.stack[1], dataArea, edge1);
        
        return new TransformedCoordinates(transX1, transY1, transXLeft, transXRight, transStack1, this);
    }
    
    float transformY(double y) {
        return (float) rangeAxis.valueToJava2D(y, dataArea, edge1);
    }
}