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

    TableXYDataset tdataset = (TableXYDataset) dataset;
    PlotOrientation orientation = plot.getOrientation();

    double x1 = dataset.getXValue(series, item);
    double y1 = getValidValue(dataset.getYValue(series, item));
    double[] stack1 = getStackValues(tdataset, series, item);

    double x0 = dataset.getXValue(series, Math.max(item - 1, 0));
    double y0 = getValidValue(dataset.getYValue(series, Math.max(item - 1, 0)));
    double[] stack0 = getStackValues(tdataset, series, Math.max(item - 1, 0));

    int itemCount = dataset.getItemCount(series);
    double x2 = dataset.getXValue(series, Math.min(item + 1, itemCount - 1));
    double y2 = getValidValue(dataset.getYValue(series, Math.min(item + 1, itemCount - 1)));
    double[] stack2 = getStackValues(tdataset, series, Math.min(item + 1, itemCount - 1));

    double xleft = (x0 + x1) / 2.0;
    double xright = (x1 + x2) / 2.0;
    double[] stackLeft = averageStackValues(stack0, stack1);
    double[] stackRight = averageStackValues(stack1, stack2);
    double[] adjStackLeft = adjustedStackValues(stack0, stack1);
    double[] adjStackRight = adjustedStackValues(stack1, stack2);

    RectangleEdge edge0 = plot.getDomainAxisEdge();

    float transX1 = getTransformedValue(domainAxis, x1, dataArea, edge0);
    float transXLeft = getTransformedValue(domainAxis, xleft, dataArea, edge0);
    float transXRight = getTransformedValue(domainAxis, xright, dataArea, edge0);

    RectangleEdge edge1 = plot.getRangeAxisEdge();

    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();

    if (y1 >= 0.0) {  // handle positive value
        handlePositiveValue(g2, orientation, rangeAxis, dataArea, edge1, stack1, adjStackLeft, adjStackRight, transX1, transXLeft, transXRight, left, right, y0, y2);
    } else {  // handle negative value
        handleNegativeValue(g2, orientation, rangeAxis, dataArea, edge1, stack1, adjStackLeft, adjStackRight, transX1, transXLeft, transXRight, left, right, y0, y2);
    }

    Paint itemPaint = getItemPaint(series, item);
    if (pass == 0) {
        g2.setPaint(itemPaint);
        g2.fill(left);
        g2.fill(right);
    }

    if (entities != null) {
        addEntity(entities, createEntityArea(left, right), dataset, series, item, transX1, getTransformedValue(rangeAxis, y1 + stack1[1], dataArea, edge1));
    }
}

private double getValidValue(double value) {
    return Double.isNaN(value) ? 0.0 : value;
}

private float getTransformedValue(ValueAxis axis, double value, Rectangle2D dataArea, RectangleEdge edge) {
    float transformedValue = (float) axis.valueToJava2D(value, dataArea, edge);
    return this.roundXCoordinates ? Math.round(transformedValue) : transformedValue;
}

private GeneralPath createEntityArea(GeneralPath left, GeneralPath right) {
    GeneralPath entityArea = new GeneralPath(left);
    entityArea.append(right, false);
    return entityArea;
}

private void handlePositiveValue(Graphics2D g2, PlotOrientation orientation, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge1, double[] stack1, double[] adjStackLeft, double[] adjStackRight, float transX1, float transXLeft, float transXRight, GeneralPath left, GeneralPath right, double y0, double y2) {
    float transY1 = (float) rangeAxis.valueToJava2D(y1 + stack1[1], dataArea, edge1);
    float transStack1 = (float) rangeAxis.valueToJava2D(stack1[1], dataArea, edge1);
    float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[1], dataArea, edge1);
    float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[1], dataArea, edge1);

    createPolygon(orientation, left, y0, transX1, transY1, transStack1, transXLeft, transStackLeft, true);
    createPolygon(orientation, right, y2, transX1, transY1, transStack1, transXRight, transStackRight, true);
}

private void handleNegativeValue(Graphics2D g2, PlotOrientation orientation, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge1, double[] stack1, double[] adjStackLeft, double[] adjStackRight, float transX1, float transXLeft, float transXRight, GeneralPath left, GeneralPath right, double y0, double y2) {
    float transY1 = (float) rangeAxis.valueToJava2D(y1 + stack1[0], dataArea, edge1);
    float transStack1 = (float) rangeAxis.valueToJava2D(stack1[0], dataArea, edge1);
    float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[0], dataArea, edge1);
    float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[0], dataArea, edge1);

    createPolygon(orientation, left, y0, transX1, transY1, transStack1, transXLeft, transStackLeft, false);
    createPolygon(orientation, right, y2, transX1, transY1, transStack1, transXRight, transStackRight, false);
}

private void createPolygon(PlotOrientation orientation, GeneralPath path, double y, float transX1, float transY1, float transStack1, float transX, float transStack, boolean isPositive) {
    if (y >= 0.0) {
        double yValue = (y + y1) / 2.0 + (isPositive ? stack1[1] : stack1[0]);
        float transY = (float) rangeAxis.valueToJava2D(yValue, dataArea, edge1);
        if (orientation == PlotOrientation.VERTICAL) {
            path.moveTo(transX1, transY1);
            path.lineTo(transX1, transStack1);
            path.lineTo(transX, transStack);
            path.lineTo(transX, transY);
        } else {
            path.moveTo(transY1, transX1);
            path.lineTo(transStack1, transX1);
            path.lineTo(transStack, transX);
            path.lineTo(transY, transX);
        }
        path.closePath();
    } else {
        if (orientation == PlotOrientation.VERTICAL) {
            path.moveTo(transX1, transStack1);
            path.lineTo(transX1, transY1);
            path.lineTo(transX, transStack);
        } else {
            path.moveTo(transStack1, transX1);
            path.lineTo(transY1, transX1);
            path.lineTo(transStack, transX);
        }
        path.closePath();
    }
}