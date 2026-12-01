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

    double y0 = normalizedValue(dataset.getYValue(series, previousItem));
    double y1 = normalizedValue(dataset.getYValue(series, item));
    double y2 = normalizedValue(dataset.getYValue(series, nextItem));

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
    float transX1 = transformX(domainAxis, x1, dataArea, domainEdge);
    float transXLeft = transformX(domainAxis, xLeft, dataArea, domainEdge);
    float transXRight = transformX(domainAxis, xRight, dataArea, domainEdge);

    RectangleEdge rangeEdge = plot.getRangeAxisEdge();
    int stackIndex = y1 >= 0.0 ? 1 : 0;

    float transY1 = transformY(rangeAxis,
            y1 + stack1[stackIndex], dataArea, rangeEdge);
    float transStack1 = transformY(rangeAxis,
            stack1[stackIndex], dataArea, rangeEdge);
    float transStackLeft = transformY(rangeAxis,
            adjustedStackLeft[stackIndex], dataArea, rangeEdge);
    float transStackRight = transformY(rangeAxis,
            adjustedStackRight[stackIndex], dataArea, rangeEdge);

    boolean leftHasSameSign = hasSameSign(y1, y0);
    boolean rightHasSameSign = hasSameSign(y1, y2);

    float transYLeft = transStackLeft;
    if (leftHasSameSign) {
        double yLeft = (y0 + y1) / 2.0 + stackLeft[stackIndex];
        transYLeft = transformY(rangeAxis, yLeft, dataArea, rangeEdge);
    }

    float transYRight = transStackRight;
    if (rightHasSameSign) {
        double yRight = (y1 + y2) / 2.0 + stackRight[stackIndex];
        transYRight = transformY(rangeAxis, yRight, dataArea, rangeEdge);
    }

    GeneralPath left = createAreaPart(
            transX1, transXLeft,
            transY1, transStack1,
            transYLeft, transStackLeft,
            leftHasSameSign, true, orientation);

    GeneralPath right = createAreaPart(
            transX1, transXRight,
            transY1, transStack1,
            transYRight, transStackRight,
            rightHasSameSign, false, orientation);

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

private double normalizedValue(double value) {
    return Double.isNaN(value) ? 0.0 : value;
}

private boolean hasSameSign(double value1, double value2) {
    return (value1 >= 0.0) == (value2 >= 0.0);
}

private float transformX(ValueAxis axis,
                         double value,
                         Rectangle2D dataArea,
                         RectangleEdge edge) {
    float result = (float) axis.valueToJava2D(value, dataArea, edge);
    if (this.roundXCoordinates) {
        result = Math.round(result);
    }
    return result;
}

private float transformY(ValueAxis axis,
                         double value,
                         Rectangle2D dataArea,
                         RectangleEdge edge) {
    return (float) axis.valueToJava2D(value, dataArea, edge);
}

private GeneralPath createAreaPart(float centerX,
                                   float sideX,
                                   float centerY,
                                   float centerStackY,
                                   float sideY,
                                   float sideStackY,
                                   boolean sameSign,
                                   boolean leftSide,
                                   PlotOrientation orientation) {

    GeneralPath path = new GeneralPath();

    if (sameSign && leftSide) {
        moveTo(path, centerX, centerY, orientation);
        lineTo(path, centerX, centerStackY, orientation);
    }
    else {
        moveTo(path, centerX, centerStackY, orientation);
        lineTo(path, centerX, centerY, orientation);
    }

    if (sameSign) {
        if (leftSide) {
            lineTo(path, sideX, sideStackY, orientation);
            lineTo(path, sideX, sideY, orientation);
        }
        else {
            lineTo(path, sideX, sideY, orientation);
            lineTo(path, sideX, sideStackY, orientation);
        }
    }
    else {
        lineTo(path, sideX, sideStackY, orientation);
    }

    path.closePath();
    return path;
}

private void moveTo(GeneralPath path,
                    float x,
                    float y,
                    PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        path.moveTo(x, y);
    }
    else {
        path.moveTo(y, x);
    }
}

private void lineTo(GeneralPath path,
                    float x,
                    float y,
                    PlotOrientation orientation) {
    if (orientation == PlotOrientation.VERTICAL) {
        path.lineTo(x, y);
    }
    else {
        path.lineTo(y, x);
    }
}