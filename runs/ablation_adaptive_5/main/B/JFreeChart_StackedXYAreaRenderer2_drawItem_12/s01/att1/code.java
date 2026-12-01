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

    double y0 = normalizedYValue(dataset, series, previousItem);
    double y1 = normalizedYValue(dataset, series, item);
    double y2 = normalizedYValue(dataset, series, nextItem);

    double[] stack0 = getStackValues(tableDataset, series, previousItem);
    double[] stack1 = getStackValues(tableDataset, series, item);
    double[] stack2 = getStackValues(tableDataset, series, nextItem);

    double xLeft = (x0 + x1) / 2.0;
    double xRight = (x1 + x2) / 2.0;

    double[] stackLeft = averageStackValues(stack0, stack1);
    double[] stackRight = averageStackValues(stack1, stack2);
    double[] adjustedStackLeft = adjustedStackValues(stack0, stack1);
    double[] adjustedStackRight = adjustedStackValues(stack1, stack2);

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    float transX1 = translate(domainAxis, x1, dataArea, domainEdge);
    float transXLeft = translate(domainAxis, xLeft, dataArea, domainEdge);
    float transXRight = translate(domainAxis, xRight, dataArea, domainEdge);

    if (this.roundXCoordinates) {
        transX1 = Math.round(transX1);
        transXLeft = Math.round(transXLeft);
        transXRight = Math.round(transXRight);
    }

    int stackIndex = y1 >= 0.0 ? 1 : 0;
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();

    float transY1 = translate(rangeAxis,
            y1 + stack1[stackIndex], dataArea, rangeEdge);
    float transStack1 = translate(rangeAxis,
            stack1[stackIndex], dataArea, rangeEdge);

    GeneralPath left = createLeftPath(
            orientation, rangeAxis, dataArea, rangeEdge,
            y0, y1, stackLeft[stackIndex],
            adjustedStackLeft[stackIndex],
            transX1, transXLeft, transY1, transStack1);

    GeneralPath right = createRightPath(
            orientation, rangeAxis, dataArea, rangeEdge,
            y1, y2, stackRight[stackIndex],
            adjustedStackRight[stackIndex],
            transX1, transXRight, transY1, transStack1);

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

private double normalizedYValue(XYDataset dataset, int series, int item) {
    double value = dataset.getYValue(series, item);
    return Double.isNaN(value) ? 0.0 : value;
}

private float translate(ValueAxis axis,
                        double value,
                        Rectangle2D dataArea,
                        RectangleEdge edge) {
    return (float) axis.valueToJava2D(value, dataArea, edge);
}

private GeneralPath createLeftPath(PlotOrientation orientation,
                                   ValueAxis rangeAxis,
                                   Rectangle2D dataArea,
                                   RectangleEdge rangeEdge,
                                   double previousY,
                                   double currentY,
                                   double averagedStack,
                                   double adjustedStack,
                                   float currentX,
                                   float leftX,
                                   float currentYJava2D,
                                   float currentStackJava2D) {

    GeneralPath path = new GeneralPath();
    float leftStackJava2D = translate(
            rangeAxis, adjustedStack, dataArea, rangeEdge);

    if (isSameSign(previousY, currentY)) {
        double leftY = (previousY + currentY) / 2.0 + averagedStack;
        float leftYJava2D = translate(
                rangeAxis, leftY, dataArea, rangeEdge);

        moveTo(path, orientation, currentX, currentYJava2D);
        lineTo(path, orientation, currentX, currentStackJava2D);
        lineTo(path, orientation, leftX, leftStackJava2D);
        lineTo(path, orientation, leftX, leftYJava2D);
    }
    else {
        moveTo(path, orientation, currentX, currentStackJava2D);
        lineTo(path, orientation, currentX, currentYJava2D);
        lineTo(path, orientation, leftX, leftStackJava2D);
    }

    path.closePath();
    return path;
}

private GeneralPath createRightPath(PlotOrientation orientation,
                                    ValueAxis rangeAxis,
                                    Rectangle2D dataArea,
                                    RectangleEdge rangeEdge,
                                    double currentY,
                                    double nextY,
                                    double averagedStack,
                                    double adjustedStack,
                                    float currentX,
                                    float rightX,
                                    float currentYJava2D,
                                    float currentStackJava2D) {

    GeneralPath path = new GeneralPath();
    float rightStackJava2D = translate(
            rangeAxis, adjustedStack, dataArea, rangeEdge);

    moveTo(path, orientation, currentX, currentStackJava2D);
    lineTo(path, orientation, currentX, currentYJava2D);

    if (isSameSign(currentY, nextY)) {
        double rightY = (currentY + nextY) / 2.0 + averagedStack;
        float rightYJava2D = translate(
                rangeAxis, rightY, dataArea, rangeEdge);
        lineTo(path, orientation, rightX, rightYJava2D);
    }

    lineTo(path, orientation, rightX, rightStackJava2D);
    path.closePath();
    return path;
}

private boolean isSameSign(double first, double second) {
    return (first >= 0.0) == (second >= 0.0);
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