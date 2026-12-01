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

    // Setup for collecting optional entity info
    EntityCollection entities = (info != null) ? info.getOwner().getEntityCollection() : null;

    TableXYDataset tdataset = (TableXYDataset) dataset;
    PlotOrientation orientation = plot.getOrientation();

    // Retrieve data points and stack values
    DataPoint currentPoint = getDataPoint(dataset, tdataset, series, item);
    DataPoint previousPoint = getDataPoint(dataset, tdataset, series, Math.max(item - 1, 0));
    DataPoint nextPoint = getDataPoint(dataset, tdataset, series, Math.min(item + 1, dataset.getItemCount(series) - 1));

    // Calculate intermediate values
    IntermediateValues intermediateValues = calculateIntermediateValues(domainAxis, rangeAxis, dataArea, plot, currentPoint, previousPoint, nextPoint);

    // Create polygons for left and right areas
    GeneralPath leftPolygon = createPolygon(intermediateValues, orientation, true);
    GeneralPath rightPolygon = createPolygon(intermediateValues, orientation, false);

    // Draw the polygons
    if (pass == 0) {
        g2.setPaint(getItemPaint(series, item));
        g2.fill(leftPolygon);
        g2.fill(rightPolygon);
    }

    // Add entity for the item
    if (entities != null) {
        GeneralPath combinedPath = new GeneralPath(leftPolygon);
        combinedPath.append(rightPolygon, false);
        addEntity(entities, combinedPath, dataset, series, item,
                  intermediateValues.transX1, intermediateValues.transY1);
    }
}

private DataPoint getDataPoint(XYDataset dataset, TableXYDataset tdataset, int series, int item) {
    double x = dataset.getXValue(series, item);
    double y = dataset.getYValue(series, item);
    y = Double.isNaN(y) ? 0.0 : y;
    double[] stack = getStackValues(tdataset, series, item);
    return new DataPoint(x, y, stack);
}

private IntermediateValues calculateIntermediateValues(ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot, DataPoint current, DataPoint previous, DataPoint next) {
    double xLeft = (previous.x + current.x) / 2.0;
    double xRight = (current.x + next.x) / 2.0;

    double[] stackLeft = averageStackValues(previous.stack, current.stack);
    double[] stackRight = averageStackValues(current.stack, next.stack);
    double[] adjStackLeft = adjustedStackValues(previous.stack, current.stack);
    double[] adjStackRight = adjustedStackValues(current.stack, next.stack);

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();

    float transX1 = (float) domainAxis.valueToJava2D(current.x, dataArea, domainEdge);
    float transXLeft = (float) domainAxis.valueToJava2D(xLeft, dataArea, domainEdge);
    float transXRight = (float) domainAxis.valueToJava2D(xRight, dataArea, domainEdge);

    if (this.roundXCoordinates) {
        transX1 = Math.round(transX1);
        transXLeft = Math.round(transXLeft);
        transXRight = Math.round(transXRight);
    }

    return new IntermediateValues(transX1, transXLeft, transXRight, stackLeft, stackRight, adjStackLeft, adjStackRight, rangeAxis, dataArea, rangeEdge, current);
}

private GeneralPath createPolygon(IntermediateValues values, PlotOrientation orientation, boolean isLeft) {
    GeneralPath polygon = new GeneralPath();

    double[] stack = isLeft ? values.stackLeft : values.stackRight;
    double[] adjStack = isLeft ? values.adjStackLeft : values.adjStackRight;

    float transStack = (float) values.rangeAxis.valueToJava2D(adjStack[1], values.dataArea, values.rangeEdge);
    float transY = (float) values.rangeAxis.valueToJava2D(values.currentPoint.y + values.currentPoint.stack[1], values.dataArea, values.rangeEdge);

    if (orientation == PlotOrientation.VERTICAL) {
        polygon.moveTo(values.transX1, transY);
        polygon.lineTo(values.transX1, transStack);
        polygon.lineTo(isLeft ? values.transXLeft : values.transXRight, transStack);
    } else {
        polygon.moveTo(transY, values.transX1);
        polygon.lineTo(transStack, values.transX1);
        polygon.lineTo(transStack, isLeft ? values.transXLeft : values.transXRight);
    }
    polygon.closePath();

    return polygon;
}

// Helper classes for encapsulating data
private static class DataPoint {
    double x;
    double y;
    double[] stack;

    DataPoint(double x, double y, double[] stack) {
        this.x = x;
        this.y = y;
        this.stack = stack;
    }
}

private static class IntermediateValues {
    float transX1;
    float transXLeft;
    float transXRight;
    double[] stackLeft;
    double[] stackRight;
    double[] adjStackLeft;
    double[] adjStackRight;
    ValueAxis rangeAxis;
    Rectangle2D dataArea;
    RectangleEdge rangeEdge;
    DataPoint currentPoint;

    IntermediateValues(float transX1, float transXLeft, float transXRight, double[] stackLeft, double[] stackRight,
                       double[] adjStackLeft, double[] adjStackRight, ValueAxis rangeAxis, Rectangle2D dataArea,
                       RectangleEdge rangeEdge, DataPoint currentPoint) {
        this.transX1 = transX1;
        this.transXLeft = transXLeft;
        this.transXRight = transXRight;
        this.stackLeft = stackLeft;
        this.stackRight = stackRight;
        this.adjStackLeft = adjStackLeft;
        this.adjStackRight = adjStackRight;
        this.rangeAxis = rangeAxis;
        this.dataArea = dataArea;
        this.rangeEdge = rangeEdge;
        this.currentPoint = currentPoint;
    }
}