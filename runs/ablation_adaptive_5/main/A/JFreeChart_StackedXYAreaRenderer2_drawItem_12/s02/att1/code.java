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
            tableDataset, series, previousItem);
    StackedPoint current = getStackedPoint(
            tableDataset, series, item);
    StackedPoint next = getStackedPoint(
            tableDataset, series, nextItem);

    double xLeft = average(previous.x, current.x);
    double xRight = average(current.x, next.x);

    double[] stackLeft = averageStackValues(
            previous.stack, current.stack);
    double[] stackRight = averageStackValues(
            current.stack, next.stack);
    double[] adjustedStackLeft = adjustedStackValues(
            previous.stack, current.stack);
    double[] adjustedStackRight = adjustedStackValues(
            current.stack, next.stack);

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    float transX = transformX(
            domainAxis, current.x, dataArea, domainEdge);
    float transXLeft = transformX(
            domainAxis, xLeft, dataArea, domainEdge);
    float transXRight = transformX(
            domainAxis, xRight, dataArea, domainEdge);

    RectangleEdge rangeEdge = plot.getRangeAxisEdge();
    int stackIndex = current.y >= 0.0 ? 1 : 0;

    float transY = transform(
            rangeAxis,
            current.y + current.stack[stackIndex],
            dataArea,
            rangeEdge);
    float transStack = transform(
            rangeAxis,
            current.stack[stackIndex],
            dataArea,
            rangeEdge);

    GeneralPath left = createHalfPath(
            plot.getOrientation(),
            true,
            current.y >= 0.0 == previous.y >= 0.0,
            transX,
            transXLeft,
            transY,
            transStack,
            transform(rangeAxis, adjustedStackLeft[stackIndex],
                    dataArea, rangeEdge),
            transform(rangeAxis,
                    average(previous.y, current.y) + stackLeft[stackIndex],
                    dataArea, rangeEdge));

    GeneralPath right = createHalfPath(
            plot.getOrientation(),
            false,
            current.y >= 0.0 == next.y >= 0.0,
            transX,
            transXRight,
            transY,
            transStack,
            transform(rangeAxis, adjustedStackRight[stackIndex],
                    dataArea, rangeEdge),
            transform(rangeAxis,
                    average(current.y, next.y) + stackRight[stackIndex],
                    dataArea, rangeEdge));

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

private StackedPoint getStackedPoint(TableXYDataset dataset,
                                     int series,
                                     int item) {
    double y = dataset.getYValue(series, item);
    return new StackedPoint(
            dataset.getXValue(series, item),
            Double.isNaN(y) ? 0.0 : y,
            getStackValues(dataset, series, item));
}

private float transformX(ValueAxis axis,
                         double value,
                         Rectangle2D dataArea,
                         RectangleEdge edge) {
    float transformed = transform(axis, value, dataArea, edge);
    return this.roundXCoordinates ? Math.round(transformed) : transformed;
}

private static float transform(ValueAxis axis,
                               double value,
                               Rectangle2D dataArea,
                               RectangleEdge edge) {
    return (float) axis.valueToJava2D(value, dataArea, edge);
}

private static GeneralPath createHalfPath(PlotOrientation orientation,
                                          boolean leftHalf,
                                          boolean sameSign,
                                          float centerX,
                                          float outerX,
                                          float centerY,
                                          float centerStack,
                                          float outerStack,
                                          float outerY) {
    GeneralPath path = new GeneralPath();

    if (leftHalf && sameSign) {
        moveTo(path, orientation, centerX, centerY);
        lineTo(path, orientation, centerX, centerStack);
        lineTo(path, orientation, outerX, outerStack);
        lineTo(path, orientation, outerX, outerY);
    } else {
        moveTo(path, orientation, centerX, centerStack);
        lineTo(path, orientation, centerX, centerY);

        if (!leftHalf && sameSign) {
            lineTo(path, orientation, outerX, outerY);
        }

        lineTo(path, orientation, outerX, outerStack);

        if (leftHalf && sameSign) {
            lineTo(path, orientation, outerX, outerY);
        }
    }

    path.closePath();
    return path;
}

private static void moveTo(GeneralPath path,
                           PlotOrientation orientation,
                           float x,
                           float y) {
    if (orientation == PlotOrientation.VERTICAL) {
        path.moveTo(x, y);
    } else {
        path.moveTo(y, x);
    }
}

private static void lineTo(GeneralPath path,
                           PlotOrientation orientation,
                           float x,
                           float y) {
    if (orientation == PlotOrientation.VERTICAL) {
        path.lineTo(x, y);
    } else {
        path.lineTo(y, x);
    }
}

private static double average(double first, double second) {
    return (first + second) / 2.0;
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