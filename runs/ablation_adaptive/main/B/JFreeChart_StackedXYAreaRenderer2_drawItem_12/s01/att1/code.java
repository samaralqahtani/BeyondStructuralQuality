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

    double x1 = dataset.getXValue(series, item);
    double y1 = getValidValue(dataset.getYValue(series, item));
    double xleft = getAverageValue(dataset.getXValue(series, Math.max(item - 1, 0)), x1);
    double xright = getAverageValue(x1, dataset.getXValue(series, Math.min(item + 1, itemCount - 1)));

    double[] stackLeft = averageStackValues(stack0, stack1);
    double[] stackRight = averageStackValues(stack1, stack2);
    double[] adjStackLeft = adjustedStackValues(stack0, stack1);
    double[] adjStackRight = adjustedStackValues(stack1, stack2);

    RectangleEdge edge0 = plot.getDomainAxisEdge();
    RectangleEdge edge1 = plot.getRangeAxisEdge();

    float transX1 = getTransX(domainAxis, dataArea, edge0, x1);
    float transXLeft = getTransX(domainAxis, dataArea, edge0, xleft);
    float transXRight = getTransX(domainAxis, dataArea, edge0, xright);

    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();

    if (y1 >= 0.0) {  // handle positive value
        handlePositiveValue(g2, orientation, rangeAxis, dataArea, edge1, y1, stack1, transX1, transXLeft, adjStackLeft, left, series, item);
        handlePositiveValue(g2, orientation, rangeAxis, dataArea, edge1, y1, stack1, transX1, transXRight, adjStackRight, right, series, item);
    } else {  // handle negative value
        handleNegativeValue(g2, orientation, rangeAxis, dataArea, edge1, y1, stack1, transX1, transXLeft, adjStackLeft, left, series, item);
        handleNegativeValue(g2, orientation, rangeAxis, dataArea, edge1, y1, stack1, transX1, transXRight, adjStackRight, right, series, item);
    }

    Paint itemPaint = getItemPaint(series, item);
    if (pass == 0) {
        g2.setPaint(itemPaint);
        g2.fill(left);
        g2.fill(right);
    }

    if (entities != null) {
        addEntity(entities, getEntityArea(left, right), dataset, series, item, transX1, getTransY1(rangeAxis, dataArea, edge1, y1, stack1));
    }
}

private EntityCollection getEntities(PlotRenderingInfo info) {
    return info != null ? info.getOwner().getEntityCollection() : null;
}

private double getValidValue(double value) {
    return Double.isNaN(value) ? 0.0 : value;
}

private double getAverageValue(double value1, double value2) {
    return (value1 + value2) / 2.0;
}

private float getTransX(ValueAxis domainAxis, Rectangle2D dataArea, RectangleEdge edge0, double x) {
    float transX = (float) domainAxis.valueToJava2D(x, dataArea, edge0);
    return this.roundXCoordinates ? Math.round(transX) : transX;
}

private float getTransY1(ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge1, double y1, double[] stack1) {
    return (float) rangeAxis.valueToJava2D(y1 + stack1[1], dataArea, edge1);
}

private GeneralPath getEntityArea(GeneralPath left, GeneralPath right) {
    GeneralPath gp = new GeneralPath(left);
    gp.append(right, false);
    return gp;
}