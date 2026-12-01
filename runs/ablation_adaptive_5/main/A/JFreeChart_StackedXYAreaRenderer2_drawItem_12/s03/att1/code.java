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
    PlotOrientation orientation = plot.getOrientation();

    int previousItem = Math.max(item - 1, 0);
    int nextItem = Math.min(item + 1, dataset.getItemCount(series) - 1);

    double x0 = dataset.getXValue(series, previousItem);
    double x1 = dataset.getXValue(series, item);
    double x2 = dataset.getXValue(series, nextItem);

    double y0 = normalizedY(dataset, series, previousItem);
    double y1 = normalizedY(dataset, series, item);
    double y2 = normalizedY(dataset, series, nextItem);

    double[] stack0 = getStackValues(tableDataset, series, previousItem);
    double[] stack1 = getStackValues(tableDataset, series, item);
    double[] stack2 = getStackValues(tableDataset, series, nextItem);

    double[] stackLeft = averageStackValues(stack0, stack1);
    double[] stackRight = averageStackValues(stack1, stack2);
    double[] adjustedStackLeft = adjustedStackValues(stack0, stack1);
    double[] adjustedStackRight = adjustedStackValues(stack1, stack2);

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    float transX1 = transform(domainAxis, x1, dataArea, domainEdge);
    float transXLeft = transform(domainAxis, (x0 + x1) / 2.0,
            dataArea, domainEdge);
    float transXRight = transform(domainAxis, (x1 + x2) / 2.0,
            dataArea, domainEdge);

    if (this.roundXCoordinates) {
        transX1 = Math.round(transX1);
        transXLeft = Math.round(transXLeft);
        transXRight = Math.round(transXRight);
    }

    int stackIndex = y1 >= 0.0 ? 1 : 0;
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();

    float transY1 = transform(rangeAxis, y1 + stack1[stackIndex],
            dataArea, rangeEdge);
    float transStack1 = transform(rangeAxis, stack1[stackIndex],
            dataArea, rangeEdge);

    GeneralPath left = createHalfArea(
            orientation,
            transX1,
            transXLeft,
            transY1,
            transStack1,
            transform(rangeAxis, adjustedStackLeft[stackIndex],
                    dataArea, rangeEdge),
            sameSign(y1, y0),
            transform(rangeAxis,
                    (y0 + y1) / 2.0 + stackLeft[stackIndex],
                    dataArea, rangeEdge),
            true);

    GeneralPath right = createHalfArea(
            orientation,
            transX1,
            transXRight,
            transY1,
            transStack1,
            transform(rangeAxis, adjustedStackRight[stackIndex],
                    dataArea, rangeEdge),
            sameSign(y1, y2),
            transform(rangeAxis,
                    (y1 + y2) / 2.0 + stackRight[stackIndex],
                    dataArea, rangeEdge),
            false);

    if (pass == 0) {
        g2.setPaint(getItemPaint(series, item));
        g2.fill(left);
        g2.fill(right);
    }

    if (entities != null) {
        GeneralPath entityArea = new GeneralPath(left);
        entityArea.append(right, false);
        addEntity(entities, entityArea, dataset, series, item,
                transX1, transY1);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return info == null ? null : info.getOwner().getEntityCollection();
}

private double normalizedY(XYDataset dataset, int series, int item) {
    double value = dataset.getYValue(series, item);
    return Double.isNaN(value) ? 0.0 : value;
}

private float transform(ValueAxis axis,
                        double value,
                        Rectangle2D dataArea,
                        RectangleEdge edge) {
    return (float) axis.valueToJava2D(value, dataArea, edge);
}

private boolean sameSign(double first, double second) {
    return (first >= 0.0) == (second >= 0.0);
}

private GeneralPath createHalfArea(PlotOrientation orientation,
                                   float currentX,
                                   float edgeX,
                                   float currentY,
                                   float currentStack,
                                   float edgeStack,
                                   boolean sameSign,
                                   float edgeY,
                                   boolean leftHalf) {

    float[] domainCoordinates;
    float[] rangeCoordinates;

    if (!sameSign) {
        domainCoordinates = new float[] {
            currentX, currentX, edgeX
        };
        rangeCoordinates = new float[] {
            currentStack, currentY, edgeStack
        };
    } else if (leftHalf) {
        domainCoordinates = new float[] {
            currentX, currentX, edgeX, edgeX
        };
        rangeCoordinates = new float[] {
            currentY, currentStack, edgeStack, edgeY
        };
    } else {
        domainCoordinates = new float[] {
            currentX, currentX, edgeX, edgeX
        };
        rangeCoordinates = new float[] {
            currentStack, currentY, edgeY, edgeStack
        };
    }

    return createPath(orientation, domainCoordinates, rangeCoordinates);
}

private GeneralPath createPath(PlotOrientation orientation,
                               float[] domainCoordinates,
                               float[] rangeCoordinates) {
    GeneralPath path = new GeneralPath();

    for (int i = 0; i < domainCoordinates.length; i++) {
        float x = orientation == PlotOrientation.VERTICAL
                ? domainCoordinates[i] : rangeCoordinates[i];
        float y = orientation == PlotOrientation.VERTICAL
                ? rangeCoordinates[i] : domainCoordinates[i];

        if (i == 0) {
            path.moveTo(x, y);
        } else {
            path.lineTo(x, y);
        }
    }

    path.closePath();
    return path;
}