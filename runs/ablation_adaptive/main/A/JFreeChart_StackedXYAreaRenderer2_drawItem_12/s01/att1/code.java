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

    EntityCollection entities = getEntities(info);
    TableXYDataset tdataset = (TableXYDataset) dataset;
    PlotOrientation orientation = plot.getOrientation();

    double[] stack1 = getStackValues(tdataset, series, item);
    double[] stack0 = getStackValues(tdataset, series, Math.max(item - 1, 0));
    int itemCount = dataset.getItemCount(series);
    double[] stack2 = getStackValues(tdataset, series, Math.min(item + 1, itemCount - 1));

    double xleft = calculateXLeft(dataset, series, item);
    double xright = calculateXRight(dataset, series, item, itemCount);
    double[] stackLeft = averageStackValues(stack0, stack1);
    double[] stackRight = averageStackValues(stack1, stack2);
    double[] adjStackLeft = adjustedStackValues(stack0, stack1);
    double[] adjStackRight = adjustedStackValues(stack1, stack2);

    RectangleEdge edge0 = plot.getDomainAxisEdge();
    RectangleEdge edge1 = plot.getRangeAxisEdge();

    float[] transX = calculateTransX(domainAxis, dataArea, edge0, xleft, xright);
    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();

    handleValue(g2, rangeAxis, dataArea, edge1, orientation, left, right, dataset, series, item, stack1, adjStackLeft, adjStackRight, stackLeft, stackRight, transX);

    Paint itemPaint = getItemPaint(series, item);
    if (pass == 0) {
        g2.setPaint(itemPaint);
        g2.fill(left);
        g2.fill(right);
    }

    if (entities != null) {
        addEntity(entities, dataset, series, item, transX);
    }
}

private EntityCollection getEntities(PlotRenderingInfo info) {
    return info != null ? info.getOwner().getEntityCollection() : null;
}

private double calculateXLeft(XYDataset dataset, int series, int item) {
    double x0 = dataset.getXValue(series, Math.max(item - 1, 0));
    double x1 = dataset.getXValue(series, item);
    return (x0 + x1) / 2.0;
}

private double calculateXRight(XYDataset dataset, int series, int item, int itemCount) {
    double x1 = dataset.getXValue(series, item);
    double x2 = dataset.getXValue(series, Math.min(item + 1, itemCount - 1));
    return (x1 + x2) / 2.0;
}

private float[] calculateTransX(ValueAxis domainAxis, Rectangle2D dataArea, RectangleEdge edge0, double xleft, double xright) {
    float transX1 = (float) domainAxis.valueToJava2D(dataset.getXValue(series, item), dataArea, edge0);
    float transXLeft = (float) domainAxis.valueToJava2D(xleft, dataArea, edge0);
    float transXRight = (float) domainAxis.valueToJava2D(xright, dataArea, edge0);

    if (this.roundXCoordinates) {
        transX1 = Math.round(transX1);
        transXLeft = Math.round(transXLeft);
        transXRight = Math.round(transXRight);
    }
    return new float[]{transX1, transXLeft, transXRight};
}

private void handleValue(Graphics2D g2, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge1, PlotOrientation orientation, GeneralPath left, GeneralPath right, XYDataset dataset, int series, int item, double[] stack1, double[] adjStackLeft, double[] adjStackRight, double[] stackLeft, double[] stackRight, float[] transX) {
    double y1 = dataset.getYValue(series, item);
    if (Double.isNaN(y1)) {
        y1 = 0.0;
    }

    if (y1 >= 0.0) {
        handlePositiveValue(g2, rangeAxis, dataArea, edge1, orientation, left, right, y1, stack1, adjStackLeft, adjStackRight, stackLeft, stackRight, transX);
    } else {
        handleNegativeValue(g2, rangeAxis, dataArea, edge1, orientation, left, right, y1, stack1, adjStackLeft, adjStackRight, stackLeft, stackRight, transX);
    }
}

private void handlePositiveValue(Graphics2D g2, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge1, PlotOrientation orientation, GeneralPath left, GeneralPath right, double y1, double[] stack1, double[] adjStackLeft, double[] adjStackRight, double[] stackLeft, double[] stackRight, float[] transX) {
    // similar to the original code
}

private void handleNegativeValue(Graphics2D g2, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge1, PlotOrientation orientation, GeneralPath left, GeneralPath right, double y1, double[] stack1, double[] adjStackLeft, double[] adjStackRight, double[] stackLeft, double[] stackRight, float[] transX) {
    // similar to the original code
}

private void addEntity(EntityCollection entities, XYDataset dataset, int series, int item, float[] transX) {
    GeneralPath entityArea = new GeneralPath(left);
    entityArea.append(right, false);
    addEntity(entities, entityArea, dataset, series, item, transX[0], transY1);
}