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

    // Get data points and stack values
    double[] xValues = getXValues(dataset, series, item);
    double[] yValues = getYValues(dataset, series, item);
    double[][] stackValues = getStackValuesForPoints(tdataset, series, item);

    // Calculate intermediate points
    double[] xMidPoints = calculateMidPoints(xValues);
    double[][] stackMidPoints = calculateMidStackValues(stackValues);
    double[][] adjStackMidPoints = calculateAdjustedStackValues(stackValues);

    // Transform coordinates
    float[] transformedX = transformXCoordinates(domainAxis, dataArea, plot, xValues, xMidPoints);
    float[][] transformedY = transformYCoordinates(rangeAxis, dataArea, plot, yValues, stackValues, stackMidPoints, adjStackMidPoints);

    // Draw polygons
    GeneralPath leftPolygon = createPolygon(orientation, transformedX[1], transformedX[0], transformedY[0], transformedY[1], true);
    GeneralPath rightPolygon = createPolygon(orientation, transformedX[1], transformedX[2], transformedY[0], transformedY[2], false);

    // Fill polygons
    if (pass == 0) {
        g2.setPaint(getItemPaint(series, item));
        g2.fill(leftPolygon);
        g2.fill(rightPolygon);
    }

    // Add entity
    if (entities != null) {
        GeneralPath combinedPath = new GeneralPath(leftPolygon);
        combinedPath.append(rightPolygon, false);
        addEntity(entities, combinedPath, dataset, series, item, transformedX[1], transformedY[0][0]);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return (info != null) ? info.getOwner().getEntityCollection() : null;
}

private double[] getXValues(XYDataset dataset, int series, int item) {
    double x1 = dataset.getXValue(series, item);
    double x0 = dataset.getXValue(series, Math.max(item - 1, 0));
    double x2 = dataset.getXValue(series, Math.min(item + 1, dataset.getItemCount(series) - 1));
    return new double[]{x0, x1, x2};
}

private double[] getYValues(XYDataset dataset, int series, int item) {
    double y1 = dataset.getYValue(series, item);
    double y0 = dataset.getYValue(series, Math.max(item - 1, 0));
    double y2 = dataset.getYValue(series, Math.min(item + 1, dataset.getItemCount(series) - 1));
    return new double[]{sanitizeNaN(y0), sanitizeNaN(y1), sanitizeNaN(y2)};
}

private double sanitizeNaN(double value) {
    return Double.isNaN(value) ? 0.0 : value;
}

private double[][] getStackValuesForPoints(TableXYDataset dataset, int series, int item) {
    return new double[][]{
        getStackValues(dataset, series, Math.max(item - 1, 0)),
        getStackValues(dataset, series, item),
        getStackValues(dataset, series, Math.min(item + 1, dataset.getItemCount(series) - 1))
    };
}

private double[] calculateMidPoints(double[] values) {
    return new double[]{(values[0] + values[1]) / 2.0, (values[1] + values[2]) / 2.0};
}

private double[][] calculateMidStackValues(double[][] stackValues) {
    return new double[][]{
        averageStackValues(stackValues[0], stackValues[1]),
        averageStackValues(stackValues[1], stackValues[2])
    };
}

private double[][] calculateAdjustedStackValues(double[][] stackValues) {
    return new double[][]{
        adjustedStackValues(stackValues[0], stackValues[1]),
        adjustedStackValues(stackValues[1], stackValues[2])
    };
}

private float[] transformXCoordinates(ValueAxis domainAxis, Rectangle2D dataArea, XYPlot plot, double[] xValues, double[] xMidPoints) {
    RectangleEdge edge = plot.getDomainAxisEdge();
    float transX1 = (float) domainAxis.valueToJava2D(xValues[1], dataArea, edge);
    float transXLeft = (float) domainAxis.valueToJava2D(xMidPoints[0], dataArea, edge);
    float transXRight = (float) domainAxis.valueToJava2D(xMidPoints[1], dataArea, edge);

    if (this.roundXCoordinates) {
        transX1 = Math.round(transX1);
        transXLeft = Math.round(transXLeft);
        transXRight = Math.round(transXRight);
    }
    return new float[]{transXLeft, transX1, transXRight};
}

private float[][] transformYCoordinates(ValueAxis rangeAxis, Rectangle2D dataArea, XYPlot plot, double[] yValues, double[][] stackValues, double[][] stackMidPoints, double[][] adjStackMidPoints) {
    RectangleEdge edge = plot.getRangeAxisEdge();
    float transY1 = (float) rangeAxis.valueToJava2D(yValues[1] + stackValues[1][1], dataArea, edge);
    float transStack1 = (float) rangeAxis.valueToJava2D(stackValues[1][1], dataArea, edge);
    float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackMidPoints[0][1], dataArea, edge);
    float transStackRight = (float) rangeAxis.valueToJava2D(adjStackMidPoints[1][1], dataArea, edge);

    return new float[][]{
        {transY1, transStack1, transStackLeft, transStackRight}
    };
}

private GeneralPath createPolygon(PlotOrientation orientation, float x1, float x2, float[] yValues, float[] stackValues, boolean isLeft) {
    GeneralPath polygon = new GeneralPath();
    if (orientation == PlotOrientation.VERTICAL) {
        polygon.moveTo(x1, yValues[0]);
        polygon.lineTo(x1, stackValues[0]);
        polygon.lineTo(x2, stackValues[1]);
        if (isLeft) {
            polygon.lineTo(x2, yValues[1]);
        }
    } else {
        polygon.moveTo(yValues[0], x1);
        polygon.lineTo(stackValues[0], x1);
        polygon.lineTo(stackValues[1], x2);
        if (isLeft) {
            polygon.lineTo(yValues[1], x2);
        }
    }
    polygon.closePath();
    return polygon;
}