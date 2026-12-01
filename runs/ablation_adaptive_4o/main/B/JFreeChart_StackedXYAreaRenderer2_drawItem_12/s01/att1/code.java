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

    EntityCollection entities = getEntityCollection(info);
    TableXYDataset tdataset = (TableXYDataset) dataset;
    PlotOrientation orientation = plot.getOrientation();

    // Retrieve data points and stack values
    DataPoint currentPoint = getDataPoint(dataset, tdataset, series, item);
    DataPoint previousPoint = getDataPoint(dataset, tdataset, series, Math.max(item - 1, 0));
    DataPoint nextPoint = getDataPoint(dataset, tdataset, series, Math.min(item + 1, dataset.getItemCount(series) - 1));

    // Calculate intermediate values
    IntermediateValues intermediateValues = calculateIntermediateValues(currentPoint, previousPoint, nextPoint);

    // Transform coordinates
    TransformedCoordinates transformedCoordinates = transformCoordinates(domainAxis, rangeAxis, dataArea, plot, intermediateValues);

    // Draw polygons
    GeneralPath left = createPolygon(transformedCoordinates, intermediateValues, orientation, true);
    GeneralPath right = createPolygon(transformedCoordinates, intermediateValues, orientation, false);

    // Fill polygons
    if (pass == 0) {
        g2.setPaint(getItemPaint(series, item));
        g2.fill(left);
        g2.fill(right);
    }

    // Add entity
    if (entities != null) {
        addEntity(entities, createEntityArea(left, right), dataset, series, item, transformedCoordinates.transX1, transformedCoordinates.transY1);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return (info != null) ? info.getOwner().getEntityCollection() : null;
}

private DataPoint getDataPoint(XYDataset dataset, TableXYDataset tdataset, int series, int item) {
    double x = dataset.getXValue(series, item);
    double y = dataset.getYValue(series, item);
    if (Double.isNaN(y)) {
        y = 0.0;
    }
    double[] stack = getStackValues(tdataset, series, item);
    return new DataPoint(x, y, stack);
}

private IntermediateValues calculateIntermediateValues(DataPoint current, DataPoint previous, DataPoint next) {
    double xLeft = (previous.x + current.x) / 2.0;
    double xRight = (current.x + next.x) / 2.0;
    double[] stackLeft = averageStackValues(previous.stack, current.stack);
    double[] stackRight = averageStackValues(current.stack, next.stack);
    double[] adjStackLeft = adjustedStackValues(previous.stack, current.stack);
    double[] adjStackRight = adjustedStackValues(current.stack, next.stack);
    return new IntermediateValues(xLeft, xRight, stackLeft, stackRight, adjStackLeft, adjStackRight);
}

private TransformedCoordinates transformCoordinates(ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot, IntermediateValues values) {
    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();

    float transX1 = (float) domainAxis.valueToJava2D(values.x1, dataArea, domainEdge);
    float transXLeft = (float) domainAxis.valueToJava2D(values.xLeft, dataArea, domainEdge);
    float transXRight = (float) domainAxis.valueToJava2D(values.xRight, dataArea, domainEdge);

    if (this.roundXCoordinates) {
        transX1 = Math.round(transX1);
        transXLeft = Math.round(transXLeft);
        transXRight = Math.round(transXRight);
    }

    return new TransformedCoordinates(transX1, transXLeft, transXRight, rangeEdge);
}

private GeneralPath createPolygon(TransformedCoordinates coords, IntermediateValues values, PlotOrientation orientation, boolean isLeft) {
    GeneralPath polygon = new GeneralPath();
    double[] stack = isLeft ? values.stackLeft : values.stackRight;
    double[] adjStack = isLeft ? values.adjStackLeft : values.adjStackRight;

    float transStack = (float) rangeAxis.valueToJava2D(stack[1], dataArea, coords.rangeEdge);
    float transAdjStack = (float) rangeAxis.valueToJava2D(adjStack[1], dataArea, coords.rangeEdge);

    if (orientation == PlotOrientation.VERTICAL) {
        polygon.moveTo(coords.transX1, transStack);
        polygon.lineTo(coords.transX1, coords.transY1);
        polygon.lineTo(isLeft ? coords.transXLeft : coords.transXRight, transAdjStack);
    } else {
        polygon.moveTo(transStack, coords.transX1);
        polygon.lineTo(coords.transY1, coords.transX1);
        polygon.lineTo(transAdjStack, isLeft ? coords.transXLeft : coords.transXRight);
    }
    polygon.closePath();
    return polygon;
}

private Shape createEntityArea(GeneralPath left, GeneralPath right) {
    GeneralPath entityArea = new GeneralPath(left);
    entityArea.append(right, false);
    return entityArea;
}

// Helper classes for better readability and encapsulation
private static class DataPoint {
    final double x, y;
    final double[] stack;

    DataPoint(double x, double y, double[] stack) {
        this.x = x;
        this.y = y;
        this.stack = stack;
    }
}

private static class IntermediateValues {
    final double xLeft, xRight;
    final double[] stackLeft, stackRight, adjStackLeft, adjStackRight;

    IntermediateValues(double xLeft, double xRight, double[] stackLeft, double[] stackRight, double[] adjStackLeft, double[] adjStackRight) {
        this.xLeft = xLeft;
        this.xRight = xRight;
        this.stackLeft = stackLeft;
        this.stackRight = stackRight;
        this.adjStackLeft = adjStackLeft;
        this.adjStackRight = adjStackRight;
    }
}

private static class TransformedCoordinates {
    final float transX1, transXLeft, transXRight;
    final RectangleEdge rangeEdge;

    TransformedCoordinates(float transX1, float transXLeft, float transXRight, RectangleEdge rangeEdge) {
        this.transX1 = transX1;
        this.transXLeft = transXLeft;
        this.transXRight = transXRight;
        this.rangeEdge = rangeEdge;
    }
}