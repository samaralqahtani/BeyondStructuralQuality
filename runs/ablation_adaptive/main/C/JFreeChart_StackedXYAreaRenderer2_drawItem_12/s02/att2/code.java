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
    double xleft = (dataset.getXValue(series, Math.max(item - 1, 0)) + x1) / 2.0;
    double xright = (x1 + dataset.getXValue(series, Math.min(item + 1, itemCount - 1))) / 2.0;
    double[] stackLeft = averageStackValues(stack0, stack1);
    double[] stackRight = averageStackValues(stack1, stack2);
    double[] adjStackLeft = adjustedStackValues(stack0, stack1);
    double[] adjStackRight = adjustedStackValues(stack1, stack2);

    RectangleEdge edge0 = plot.getDomainAxisEdge();
    RectangleEdge edge1 = plot.getRangeAxisEdge();

    float transX1 = getTransformedValue(domainAxis, x1, dataArea, edge0);
    float transXLeft = getTransformedValue(domainAxis, xleft, dataArea, edge0);
    float transXRight = getTransformedValue(domainAxis, xright, dataArea, edge0);

    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();

    if (y1 >= 0.0) {  // handle positive value
        handlePositiveValue(g2, orientation, rangeAxis, dataArea, edge1, stack1, adjStackLeft, adjStackRight, transX1, transXLeft, transXRight, left, right);
    } else {  // handle negative value
        handleNegativeValue(g2, orientation, rangeAxis, dataArea, edge1, stack1, adjStackLeft, adjStackRight, transX1, transXLeft, transXRight, left, right);
    }

    //  Get series Paint and Stroke
    Paint itemPaint = getItemPaint(series, item);
    if (pass == 0) {
        g2.setPaint(itemPaint);
        g2.fill(left);
        g2.fill(right);
    }

    // add an entity for the item...
    if (entities != null) {
        addEntity(entities, createEntityArea(left, right), dataset, series, item, transX1, getTransformedValue(rangeAxis, y1 + stack1[1], dataArea, edge1));
    }
}

private EntityCollection getEntities(PlotRenderingInfo info) {
    return info != null ? info.getOwner().getEntityCollection() : null;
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

private void handlePositiveValue(Graphics2D g2, PlotOrientation orientation, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge1, double[] stack1, double[] adjStackLeft, double[] adjStackRight, float transX1, float transXLeft, float transXRight, GeneralPath left, GeneralPath right) {
    // implementation of handlePositiveValue
}

private void handleNegativeValue(Graphics2D g2, PlotOrientation orientation, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge1, double[] stack1, double[] adjStackLeft, double[] adjStackRight, float transX1, float transXLeft, float transXRight, GeneralPath left, GeneralPath right) {
    // implementation of handleNegativeValue
}