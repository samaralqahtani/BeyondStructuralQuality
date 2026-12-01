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
    int nextItem = Math.min(item + 1, dataset.getItemCount(series) - 1);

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

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    float transX1 = translateDomainValue(
            domainAxis, x1, dataArea, domainEdge);
    float transXLeft = translateDomainValue(
            domainAxis, (x0 + x1) / 2.0, dataArea, domainEdge);
    float transXRight = translateDomainValue(
            domainAxis, (x1 + x2) / 2.0, dataArea, domainEdge);

    RectangleEdge rangeEdge = plot.getRangeAxisEdge();
    int stackIndex = y1 >= 0.0 ? 1 : 0;

    float transStack1 = translateRangeValue(
            rangeAxis, stack1[stackIndex], dataArea, rangeEdge);
    float transY1 = translateRangeValue(
            rangeAxis, y1 + stack1[stackIndex], dataArea, rangeEdge);

    GeneralPath left = createHalfArea(
            orientation, rangeAxis, dataArea, rangeEdge,
            true, transX1, transXLeft, transStack1, transY1,
            y1, y0, stackLeft[stackIndex],
            adjustedStackLeft[stackIndex]);

    GeneralPath right = createHalfArea(
            orientation, rangeAxis, dataArea, rangeEdge,
            false, transX1, transXRight, transStack1, transY1,
            y1, y2, stackRight[stackIndex],
            adjustedStackRight[stackIndex]);

    if (pass == 0) {
        Paint itemPaint = getItemPaint(series, item);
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

private float translateDomainValue(ValueAxis axis,
                                   double value,
                                   Rectangle2D dataArea,
                                   RectangleEdge edge) {
    float translated = (float) axis.valueToJava2D(value, dataArea, edge);
    if (this.roundXCoordinates) {
        translated = Math.round(translated);
    }
    return translated;
}

private float translateRangeValue(ValueAxis axis,
                                  double value,
                                  Rectangle2D dataArea,
                                  RectangleEdge edge) {
    return (float) axis.valueToJava2D(value, dataArea, edge);
}

private GeneralPath createHalfArea(PlotOrientation orientation,
                                   ValueAxis rangeAxis,
                                   Rectangle2D dataArea,
                                   RectangleEdge rangeEdge,
                                   boolean leftSide,
                                   float currentX,
                                   float adjacentX,
                                   float currentStack,
                                   float currentY,
                                   double y,
                                   double adjacentY,
                                   double averageStack,
                                   double adjustedStack) {

    GeneralPath area = new GeneralPath();
    float adjacentStack = translateRangeValue(
            rangeAxis, adjustedStack, dataArea, rangeEdge);

    if (haveSameSign(y, adjacentY)) {
        double midpointY = (y + adjacentY) / 2.0 + averageStack;
        float translatedMidpointY = translateRangeValue(
                rangeAxis, midpointY, dataArea, rangeEdge);

        if (leftSide) {
            addPoint(area, orientation, currentX, currentY, true);
            addPoint(area, orientation, currentX, currentStack, false);
            addPoint(area, orientation, adjacentX, adjacentStack, false);
            addPoint(area, orientation, adjacentX,
                    translatedMidpointY, false);
        }
        else {
            addPoint(area, orientation, currentX, currentStack, true);
            addPoint(area, orientation, currentX, currentY, false);
            addPoint(area, orientation, adjacentX,
                    translatedMidpointY, false);
            addPoint(area, orientation, adjacentX, adjacentStack, false);
        }
    }
    else {
        addPoint(area, orientation, currentX, currentStack, true);
        addPoint(area, orientation, currentX, currentY, false);
        addPoint(area, orientation, adjacentX, adjacentStack, false);
    }

    area.closePath();
    return area;
}

private boolean haveSameSign(double value1, double value2) {
    return (value1 >= 0.0 && value2 >= 0.0)
            || (value1 < 0.0 && value2 < 0.0);
}

private void addPoint(GeneralPath path,
                      PlotOrientation orientation,
                      float domainValue,
                      float rangeValue,
                      boolean firstPoint) {

    float x = domainValue;
    float y = rangeValue;
    if (orientation != PlotOrientation.VERTICAL) {
        x = rangeValue;
        y = domainValue;
    }

    if (firstPoint) {
        path.moveTo(x, y);
    }
    else {
        path.lineTo(x, y);
    }
}