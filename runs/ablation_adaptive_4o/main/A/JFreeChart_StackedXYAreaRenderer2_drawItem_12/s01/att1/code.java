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

    TransformedPoints transformedPoints = transformPoints(domainAxis, rangeAxis, dataArea, domainEdge, rangeEdge,
            xLeft, xRight, currentPoint, adjStackLeft, adjStackRight);

    GeneralPath leftPolygon = createPolygon(orientation, currentPoint, previousPoint, stackLeft, adjStackLeft, transformedPoints.left, true);
    GeneralPath rightPolygon = createPolygon(orientation, currentPoint, nextPoint, stackRight, adjStackRight, transformedPoints.right, false);

    if (pass == 0) {
        drawPolygons(g2, leftPolygon, rightPolygon, getItemPaint(series, item));
    }

    if (entities != null) {
        addEntity(entities, leftPolygon, rightPolygon, dataset, series, item, transformedPoints.transX1, transformedPoints.transY1);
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

private TransformedPoints transformPoints(ValueAxis domainAxis, ValueAxis rangeAxis, Rectangle2D dataArea,
                                          RectangleEdge domainEdge, RectangleEdge rangeEdge,
                                          double xLeft, double xRight, DataPoint currentPoint,
                                          double[] adjStackLeft, double[] adjStackRight) {
    float transX1 = (float) domainAxis.valueToJava2D(currentPoint.x, dataArea, domainEdge);
    float transXLeft = (float) domainAxis.valueToJava2D(xLeft, dataArea, domainEdge);
    float transXRight = (float) domainAxis.valueToJava2D(xRight, dataArea, domainEdge);

    if (this.roundXCoordinates) {
        transX1 = Math.round(transX1);
        transXLeft = Math.round(transXLeft);
        transXRight = Math.round(transXRight);
    }

    float transY1 = (float) rangeAxis.valueToJava2D(currentPoint.y + currentPoint.stack[1], dataArea, rangeEdge);
    float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[1], dataArea, rangeEdge);
    float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[1], dataArea, rangeEdge);

    return new TransformedPoints(transX1, transXLeft, transXRight, transY1, transStackLeft, transStackRight);
}

private GeneralPath createPolygon(PlotOrientation orientation, DataPoint currentPoint, DataPoint neighborPoint,
                                  double[] stack, double[] adjStack, TransformedPoints.Points points, boolean isLeft) {
    GeneralPath polygon = new GeneralPath();
    if (currentPoint.y >= 0.0) {
        createPositivePolygon(orientation, currentPoint, neighborPoint, stack, adjStack, points, polygon, isLeft);
    } else {
        createNegativePolygon(orientation, currentPoint, neighborPoint, stack, adjStack, points, polygon, isLeft);
    }
    return polygon;
}

private void createPositivePolygon(PlotOrientation orientation, DataPoint currentPoint, DataPoint neighborPoint,
                                   double[] stack, double[] adjStack, TransformedPoints.Points points,
                                   GeneralPath polygon, boolean isLeft) {
    if (neighborPoint.y >= 0.0) {
        double yMid = (currentPoint.y + neighborPoint.y) / 2.0 + stack[1];
        float transYMid = (float) rangeAxis.valueToJava2D(yMid, dataArea, rangeEdge);
        if (orientation == PlotOrientation.VERTICAL) {
            polygon.moveTo(points.transX1, points.transY1);
            polygon.lineTo(points.transX1, points.transStack1);
            polygon.lineTo(points.transXNeighbor, points.transStackNeighbor);
            polygon.lineTo(points.transXNeighbor, transYMid);
        } else {
            polygon.moveTo(points.transY1, points.transX1);
            polygon.lineTo(points.transStack1, points.transX1);
            polygon.lineTo(points.transStackNeighbor, points.transXNeighbor);
            polygon.lineTo(transYMid, points.transXNeighbor);
        }
    } else {
        if (orientation == PlotOrientation.VERTICAL) {
            polygon.moveTo(points.transX1, points.transStack1);
            polygon.lineTo(points.transX1, points.transY1);
            polygon.lineTo(points.transXNeighbor, points.transStackNeighbor);
        } else {
            polygon.moveTo(points.transStack1, points.transX1);
            polygon.lineTo(points.transY1, points.transX1);
            polygon.lineTo(points.transStackNeighbor, points.transXNeighbor);
        }
    }
    polygon.closePath();
}

private void createNegativePolygon(PlotOrientation orientation, DataPoint currentPoint, DataPoint neighborPoint,
                                   double[] stack, double[] adjStack, TransformedPoints.Points points,
                                   GeneralPath polygon, boolean isLeft) {
    if (neighborPoint.y >= 0.0) {
        if (orientation == PlotOrientation.VERTICAL) {
            polygon.moveTo(points.transX1, points.transStack1);
            polygon.lineTo(points.transX1, points.transY1);
            polygon.lineTo(points.transXNeighbor, points.transStackNeighbor);
        } else {
            polygon.moveTo(points.transStack1, points.transX1);
            polygon.lineTo(points.transY1, points.transX1);
            polygon.lineTo(points.transStackNeighbor, points.transXNeighbor);
        }
    } else {
        double yMid = (currentPoint.y + neighborPoint.y) / 2.0 + stack[0];
        float transYMid = (float) rangeAxis.valueToJava2D(yMid, dataArea, rangeEdge);
        if (orientation == PlotOrientation.VERTICAL) {
            polygon.moveTo(points.transX1, points.transY1);
            polygon.lineTo(points.transX1, points.transStack1);
            polygon.lineTo(points.transXNeighbor, points.transStackNeighbor);
            polygon.lineTo(points.transXNeighbor, transYMid);
        } else {
            polygon.moveTo(points.transY1, points.transX1);
            polygon.lineTo(points.transStack1, points.transX1);
            polygon.lineTo(points.transStackNeighbor, points.transXNeighbor);
            polygon.lineTo(transYMid, points.transXNeighbor);
        }
    }
    polygon.closePath();
}

private void drawPolygons(Graphics2D g2, GeneralPath leftPolygon, GeneralPath rightPolygon, Paint paint) {
    g2.setPaint(paint);
    g2.fill(leftPolygon);
    g2.fill(rightPolygon);
}

private void addEntity(EntityCollection entities, GeneralPath leftPolygon, GeneralPath rightPolygon,
                       XYDataset dataset, int series, int item, float transX1, float transY1) {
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

private static class TransformedPoints {
    final float transX1;
    final float transXLeft;
    final float transXRight;
    final float transY1;
    final float transStackLeft;
    final float transStackRight;

    TransformedPoints(float transX1, float transXLeft, float transXRight, float transY1,
                      float transStackLeft, float transStackRight) {
        this.transX1 = transX1;
        this.transXLeft = transXLeft;
        this.transXRight = transXRight;
        this.transY1 = transY1;
        this.transStackLeft = transStackLeft;
        this.transStackRight = transStackRight;
    }

    static class Points {
        final float transX1;
        final float transY1;
        final float transStack1;
        final float transXNeighbor;
        final float transStackNeighbor;

        Points(float transX1, float transY1, float transStack1, float transXNeighbor, float transStackNeighbor) {
            this.transX1 = transX1;
            this.transY1 = transY1;
            this.transStack1 = transStack1;
            this.transXNeighbor = transXNeighbor;
            this.transStackNeighbor = transStackNeighbor;
        }
    }
}