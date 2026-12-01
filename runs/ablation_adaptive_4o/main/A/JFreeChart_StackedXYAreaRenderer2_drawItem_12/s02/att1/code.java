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

    DataPoint currentPoint = getDataPoint(dataset, tdataset, series, item);
    DataPoint previousPoint = getDataPoint(dataset, tdataset, series, Math.max(item - 1, 0));
    DataPoint nextPoint = getDataPoint(dataset, tdataset, series, Math.min(item + 1, dataset.getItemCount(series) - 1));

    double xLeft = (previousPoint.x + currentPoint.x) / 2.0;
    double xRight = (currentPoint.x + nextPoint.x) / 2.0;

    double[] stackLeft = averageStackValues(previousPoint.stack, currentPoint.stack);
    double[] stackRight = averageStackValues(currentPoint.stack, nextPoint.stack);
    double[] adjStackLeft = adjustedStackValues(previousPoint.stack, currentPoint.stack);
    double[] adjStackRight = adjustedStackValues(currentPoint.stack, nextPoint.stack);

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();

    TransformedCoordinates coords = getTransformedCoordinates(domainAxis, rangeAxis, dataArea, domainEdge, rangeEdge, 
                                                              currentPoint, xLeft, xRight, adjStackLeft, adjStackRight);

    GeneralPath leftPolygon = createPolygon(coords, orientation, true, previousPoint, currentPoint, stackLeft, adjStackLeft, rangeAxis, dataArea, rangeEdge);
    GeneralPath rightPolygon = createPolygon(coords, orientation, false, currentPoint, nextPoint, stackRight, adjStackRight, rangeAxis, dataArea, rangeEdge);

    if (pass == 0) {
        Paint itemPaint = getItemPaint(series, item);
        g2.setPaint(itemPaint);
        g2.fill(leftPolygon);
        g2.fill(rightPolygon);
    }

    if (entities != null) {
        addEntityForItem(entities, dataset, series, item, leftPolygon, rightPolygon, coords.transX1, coords.transY1);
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

private TransformedCoordinates getTransformedCoordinates(ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea,
                                                         RectangleEdge domainEdge, RectangleEdge rangeEdge,
                                                         DataPoint currentPoint, double xLeft, double xRight,
                                                         double[] adjStackLeft, double[] adjStackRight) {
    float transX1 = (float) domainAxis.valueToJava2D(currentPoint.x, dataArea, domainEdge);
    float transXLeft = (float) domainAxis.valueToJava2D(xLeft, dataArea, domainEdge);
    float transXRight = (float) domainAxis.valueToJava2D(xRight, dataArea, domainEdge);

    if (this.roundXCoordinates) {
        transX1 = Math.round(transX1);
        transXLeft = Math.round(transXLeft);
        transXRight = Math.round(transXRight);
    }

    return new TransformedCoordinates(transX1, transXLeft, transXRight);
}

private GeneralPath createPolygon(TransformedCoordinates coords, PlotOrientation orientation, boolean isLeft,
                                  DataPoint point1, DataPoint point2, double[] stack, double[] adjStack,
                                  ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge rangeEdge) {
    GeneralPath polygon = new GeneralPath();
    float transY1 = (float) rangeAxis.valueToJava2D(point1.y + point1.stack[isLeft ? 0 : 1], dataArea, rangeEdge);
    float transStack1 = (float) rangeAxis.valueToJava2D(point1.stack[isLeft ? 0 : 1], dataArea, rangeEdge);
    float transStackAdj = (float) rangeAxis.valueToJava2D(adjStack[isLeft ? 0 : 1], dataArea, rangeEdge);

    if (point2.y >= 0.0) {
        double yMid = (point1.y + point2.y) / 2.0 + stack[isLeft ? 0 : 1];
        float transYMid = (float) rangeAxis.valueToJava2D(yMid, dataArea, rangeEdge);
        addPolygonPoints(polygon, coords, orientation, transY1, transStack1, transStackAdj, transYMid, isLeft);
    } else {
        addPolygonPoints(polygon, coords, orientation, transY1, transStack1, transStackAdj, null, isLeft);
    }

    polygon.closePath();
    return polygon;
}

private void addPolygonPoints(GeneralPath polygon, TransformedCoordinates coords, PlotOrientation orientation,
                              float transY1, float transStack1, float transStackAdj, Float transYMid, boolean isLeft) {
    if (orientation == PlotOrientation.VERTICAL) {
        polygon.moveTo(coords.transX1, transY1);
        polygon.lineTo(coords.transX1, transStack1);
        polygon.lineTo(isLeft ? coords.transXLeft : coords.transXRight, transStackAdj);
        if (transYMid != null) {
            polygon.lineTo(isLeft ? coords.transXLeft : coords.transXRight, transYMid);
        }
    } else {
        polygon.moveTo(transY1, coords.transX1);
        polygon.lineTo(transStack1, coords.transX1);
        polygon.lineTo(transStackAdj, isLeft ? coords.transXLeft : coords.transXRight);
        if (transYMid != null) {
            polygon.lineTo(transYMid, isLeft ? coords.transXLeft : coords.transXRight);
        }
    }
}

private void addEntityForItem(EntityCollection entities, XYDataset dataset, int series, int item,
                              GeneralPath leftPolygon, GeneralPath rightPolygon, float transX1, float transY1) {
    GeneralPath combinedPath = new GeneralPath(leftPolygon);
    combinedPath.append(rightPolygon, false);
    addEntity(entities, combinedPath, dataset, series, item, transX1, transY1);
}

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
    final float transXLeft;
    final float transXRight;

    TransformedCoordinates(float transX1, float transXLeft, float transXRight) {
        this.transX1 = transX1;
        this.transXLeft = transXLeft;
        this.transXRight = transXRight;
    }
}