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
    TableXYDataset tableDataset = (TableXYDataset) dataset;

    int previousItem = Math.max(item - 1, 0);
    int nextItem = Math.min(item + 1, dataset.getItemCount(series) - 1);

    StackedPoint previous = getStackedPoint(
            tableDataset, dataset, series, previousItem);
    StackedPoint current = getStackedPoint(
            tableDataset, dataset, series, item);
    StackedPoint next = getStackedPoint(
            tableDataset, dataset, series, nextItem);

    double xLeft = average(previous.x, current.x);
    double xRight = average(current.x, next.x);

    double[] stackLeft = averageStackValues(previous.stack, current.stack);
    double[] stackRight = averageStackValues(current.stack, next.stack);
    double[] adjustedStackLeft =
            adjustedStackValues(previous.stack, current.stack);
    double[] adjustedStackRight =
            adjustedStackValues(current.stack, next.stack);

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();
    PlotOrientation orientation = plot.getOrientation();

    float transX = transformDomainValue(
            domainAxis, current.x, dataArea, domainEdge);
    float transXLeft = transformDomainValue(
            domainAxis, xLeft, dataArea, domainEdge);
    float transXRight = transformDomainValue(
            domainAxis, xRight, dataArea, domainEdge);

    int stackIndex = current.y >= 0.0 ? 1 : 0;
    float transY = transformRangeValue(
            rangeAxis,
            current.y + current.stack[stackIndex],
            dataArea,
            rangeEdge);
    float transStack = transformRangeValue(
            rangeAxis,
            current.stack[stackIndex],
            dataArea,
            rangeEdge);

    GeneralPath left = createHalfPolygon(
            true,
            current.y,
            previous.y,
            transX,
            transXLeft,
            transY,
            transStack,
            stackLeft[stackIndex],
            adjustedStackLeft[stackIndex],
            rangeAxis,
            dataArea,
            rangeEdge,
            orientation);

    GeneralPath right = createHalfPolygon(
            false,
            current.y,
            next.y,
            transX,
            transXRight,
            transY,
            transStack,
            stackRight[stackIndex],
            adjustedStackRight[stackIndex],
            rangeAxis,
            dataArea,
            rangeEdge,
            orientation);

    if (pass == 0) {
        g2.setPaint(getItemPaint(series, item));
        g2.fill(left);
        g2.fill(right);
    }

    if (entities != null) {
        GeneralPath entityArea = new GeneralPath(left);
        entityArea.append(right, false);
        addEntity(entities, entityArea, dataset, series, item, transX, transY);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return info == null ? null : info.getOwner().getEntityCollection();
}

private StackedPoint getStackedPoint(TableXYDataset tableDataset,
                                     XYDataset dataset,
                                     int series,
                                     int item) {
    return new StackedPoint(
            dataset.getXValue(series, item),
            normalizedY(dataset.getYValue(series, item)),
            getStackValues(tableDataset, series, item));
}

private double normalizedY(double value) {
    return Double.isNaN(value) ? 0.0 : value;
}

private double average(double first, double second) {
    return (first + second) / 2.0;
}

private float transformDomainValue(ValueAxis axis,
                                   double value,
                                   Rectangle2D dataArea,
                                   RectangleEdge edge) {
    float transformed = (float) axis.valueToJava2D(value, dataArea, edge);
    return this.roundXCoordinates ? Math.round(transformed) : transformed;
}

private float transformRangeValue(ValueAxis axis,
                                  double value,
                                  Rectangle2D dataArea,
                                  RectangleEdge edge) {
    return (float) axis.valueToJava2D(value, dataArea, edge);
}

private GeneralPath createHalfPolygon(boolean leftSide,
                                      double currentY,
                                      double adjacentY,
                                      float currentX,
                                      float boundaryX,
                                      float currentTransY,
                                      float currentTransStack,
                                      double boundaryStack,
                                      double adjustedBoundaryStack,
                                      ValueAxis rangeAxis,
                                      Rectangle2D dataArea,
                                      RectangleEdge rangeEdge,
                                      PlotOrientation orientation) {

    boolean sameSign = hasSameSign(currentY, adjacentY);
    float boundaryTransStack = transformRangeValue(
            rangeAxis, adjustedBoundaryStack, dataArea, rangeEdge);

    Float boundaryTransY = null;
    if (sameSign) {
        boundaryTransY = transformRangeValue(
                rangeAxis,
                average(currentY, adjacentY) + boundaryStack,
                dataArea,
                rangeEdge);
    }

    GeneralPath path = new GeneralPath();
    if (leftSide) {
        appendLeftHalf(
                path,
                currentX,
                boundaryX,
                currentTransY,
                currentTransStack,
                boundaryTransY,
                boundaryTransStack,
                orientation);
    } else {
        appendRightHalf(
                path,
                currentX,
                boundaryX,
                currentTransY,
                currentTransStack,
                boundaryTransY,
                boundaryTransStack,
                orientation);
    }
    path.closePath();
    return path;
}

private boolean hasSameSign(double first, double second) {
    return (first >= 0.0) == (second >= 0.0);
}

private void appendLeftHalf(GeneralPath path,
                            float currentX,
                            float boundaryX,
                            float currentY,
                            float currentStack,
                            Float boundaryY,
                            float boundaryStack,
                            PlotOrientation orientation) {

    if (boundaryY != null) {
        moveTo(path, currentX, currentY, orientation);
        lineTo(path, currentX, currentStack, orientation);
        lineTo(path, boundaryX, boundaryStack, orientation);
        lineTo(path, boundaryX, boundaryY, orientation);
    } else {
        moveTo(path, currentX, currentStack, orientation);
        lineTo(path, currentX, currentY, orientation);
        lineTo(path, boundaryX, boundaryStack, orientation);
    }
}

private void appendRightHalf(GeneralPath path,
                             float currentX,
                             float boundaryX,
                             float currentY,
                             float currentStack,
                             Float boundaryY,
                             float boundaryStack,
                             PlotOrientation orientation) {

    moveTo(path, currentX, currentStack, orientation);
    lineTo(path, currentX, currentY, orientation);
    if (boundaryY != null) {
        lineTo(path, boundaryX, boundaryY, orientation);
    }
    lineTo(path, boundaryX, boundaryStack, orientation);
}

private void moveTo(GeneralPath path,
                    float domain,
                    float range,
                    PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        path.moveTo(domain, range);
    } else {
        path.moveTo(range, domain);
    }
}

private void lineTo(GeneralPath path,
                    float domain,
                    float range,
                    PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        path.lineTo(domain, range);
    } else {
        path.lineTo(range, domain);
    }
}

private static final class StackedPoint {

    private final double x;
    private final double y;
    private final double[] stack;

    private StackedPoint(double x, double y, double[] stack) {
        this.x = x;
        this.y = y;
        this.stack = stack;
    }
}