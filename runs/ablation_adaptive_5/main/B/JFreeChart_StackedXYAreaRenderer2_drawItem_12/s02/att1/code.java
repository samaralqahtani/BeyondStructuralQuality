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

    EntityCollection entities = null;
    if (info != null) {
        entities = info.getOwner().getEntityCollection();
    }

    TableXYDataset tableDataset = (TableXYDataset) dataset;
    PlotOrientation orientation = plot.getOrientation();

    int previousItem = Math.max(item - 1, 0);
    int nextItem = Math.min(item + 1,
            dataset.getItemCount(series) - 1);

    double x0 = dataset.getXValue(series, previousItem);
    double x1 = dataset.getXValue(series, item);
    double x2 = dataset.getXValue(series, nextItem);

    double y0 = getNonNaNValue(dataset, series, previousItem);
    double y1 = getNonNaNValue(dataset, series, item);
    double y2 = getNonNaNValue(dataset, series, nextItem);

    double[] stack0 = getStackValues(tableDataset, series, previousItem);
    double[] stack1 = getStackValues(tableDataset, series, item);
    double[] stack2 = getStackValues(tableDataset, series, nextItem);

    double[] stackLeft = averageStackValues(stack0, stack1);
    double[] stackRight = averageStackValues(stack1, stack2);
    double[] adjustedStackLeft = adjustedStackValues(stack0, stack1);
    double[] adjustedStackRight = adjustedStackValues(stack1, stack2);

    double xLeft = (x0 + x1) / 2.0;
    double xRight = (x1 + x2) / 2.0;

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    float transX1 = translateValue(domainAxis, x1, dataArea, domainEdge);
    float transXLeft = translateValue(
            domainAxis, xLeft, dataArea, domainEdge);
    float transXRight = translateValue(
            domainAxis, xRight, dataArea, domainEdge);

    if (this.roundXCoordinates) {
        transX1 = Math.round(transX1);
        transXLeft = Math.round(transXLeft);
        transXRight = Math.round(transXRight);
    }

    int stackIndex = y1 >= 0.0 ? 1 : 0;
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();

    float transY1 = translateValue(
            rangeAxis, y1 + stack1[stackIndex], dataArea, rangeEdge);
    float transStack1 = translateValue(
            rangeAxis, stack1[stackIndex], dataArea, rangeEdge);
    float transStackLeft = translateValue(
            rangeAxis, adjustedStackLeft[stackIndex], dataArea, rangeEdge);
    float transStackRight = translateValue(
            rangeAxis, adjustedStackRight[stackIndex], dataArea, rangeEdge);

    boolean leftOnSameSide = isOnSameSide(y1, y0);
    boolean rightOnSameSide = isOnSameSide(y1, y2);

    float transYLeft = 0.0f;
    if (leftOnSameSide) {
        double yLeft = (y0 + y1) / 2.0 + stackLeft[stackIndex];
        transYLeft = translateValue(
                rangeAxis, yLeft, dataArea, rangeEdge);
    }

    float transYRight = 0.0f;
    if (rightOnSameSide) {
        double yRight = (y1 + y2) / 2.0 + stackRight[stackIndex];
        transYRight = translateValue(
                rangeAxis, yRight, dataArea, rangeEdge);
    }

    GeneralPath left = createLeftPolygon(
            orientation,
            transX1,
            transXLeft,
            transY1,
            transStack1,
            transStackLeft,
            transYLeft,
            leftOnSameSide);

    GeneralPath right = createRightPolygon(
            orientation,
            transX1,
            transXRight,
            transY1,
            transStack1,
            transStackRight,
            transYRight,
            rightOnSameSide);

    Paint itemPaint = getItemPaint(series, item);
    if (pass == 0) {
        g2.setPaint(itemPaint);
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

private double getNonNaNValue(XYDataset dataset, int series, int item) {
    double value = dataset.getYValue(series, item);
    if (Double.isNaN(value)) {
        return 0.0;
    }
    return value;
}

private float translateValue(ValueAxis axis,
                             double value,
                             Rectangle2D dataArea,
                             RectangleEdge edge) {
    return (float) axis.valueToJava2D(value, dataArea, edge);
}

private boolean isOnSameSide(double value1, double value2) {
    return (value1 >= 0.0) == (value2 >= 0.0);
}

private GeneralPath createLeftPolygon(PlotOrientation orientation,
                                      float currentX,
                                      float leftX,
                                      float currentY,
                                      float currentStack,
                                      float leftStack,
                                      float leftY,
                                      boolean sameSide) {
    GeneralPath path = new GeneralPath();

    if (sameSide) {
        moveTo(path, orientation, currentX, currentY);
        lineTo(path, orientation, currentX, currentStack);
        lineTo(path, orientation, leftX, leftStack);
        lineTo(path, orientation, leftX, leftY);
    }
    else {
        moveTo(path, orientation, currentX, currentStack);
        lineTo(path, orientation, currentX, currentY);
        lineTo(path, orientation, leftX, leftStack);
    }

    path.closePath();
    return path;
}

private GeneralPath createRightPolygon(PlotOrientation orientation,
                                       float currentX,
                                       float rightX,
                                       float currentY,
                                       float currentStack,
                                       float rightStack,
                                       float rightY,
                                       boolean sameSide) {
    GeneralPath path = new GeneralPath();

    moveTo(path, orientation, currentX, currentStack);
    lineTo(path, orientation, currentX, currentY);

    if (sameSide) {
        lineTo(path, orientation, rightX, rightY);
    }

    lineTo(path, orientation, rightX, rightStack);
    path.closePath();
    return path;
}

private void moveTo(GeneralPath path,
                    PlotOrientation orientation,
                    float x,
                    float y) {
    if (orientation == PlotOrientation.VERTICAL) {
        path.moveTo(x, y);
    }
    else {
        path.moveTo(y, x);
    }
}

private void lineTo(GeneralPath path,
                    PlotOrientation orientation,
                    float x,
                    float y) {
    if (orientation == PlotOrientation.VERTICAL) {
        path.lineTo(x, y);
    }
    else {
        path.lineTo(y, x);
    }
}