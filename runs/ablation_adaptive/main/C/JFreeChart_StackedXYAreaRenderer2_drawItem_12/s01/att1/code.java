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

    Shape entityArea = null;
    EntityCollection entities = getEntities(info);

    TableXYDataset tdataset = (TableXYDataset) dataset;
    PlotOrientation orientation = plot.getOrientation();

    double[] stack1 = getStackValues(tdataset, series, item);
    double[] stack0 = getStackValues(tdataset, series, Math.max(item - 1, 0));
    int itemCount = dataset.getItemCount(series);
    double[] stack2 = getStackValues(tdataset, series, Math.min(item + 1, itemCount - 1));

    double[] stackValues = getStackValues(tdataset, series, item);
    double[] averageStackValues = averageStackValues(stack0, stack1);
    double[] adjustedStackValues = adjustedStackValues(stack1, stack2);

    RectangleEdge edge0 = plot.getDomainAxisEdge();

    float[] transXValues = getTransXValues(domainAxis, dataArea, edge0, stackValues[0], stackValues[1], stackValues[2]);

    RectangleEdge edge1 = plot.getRangeAxisEdge();

    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();

    handlePositiveAndNegativeValues(y1, rangeAxis, dataArea, edge1, stack1, stack0, stack2, transXValues, orientation, left, right);

    Paint itemPaint = getItemPaint(series, item);
    if (pass == 0) {
        g2.setPaint(itemPaint);
        g2.fill(left);
        g2.fill(right);
    }

    if (entities != null) {
        addEntityToCollection(entities, dataset, series, item, transXValues[1], transY1);
    }
}

private EntityCollection getEntities(PlotRenderingInfo info) {
    if (info != null) {
        return info.getOwner().getEntityCollection();
    }
    return null;
}

private float[] getTransXValues(ValueAxis domainAxis, Rectangle2D dataArea, RectangleEdge edge0, double x0, double x1, double x2) {
    float transX1 = (float) domainAxis.valueToJava2D(x1, dataArea, edge0);
    float transXLeft = (float) domainAxis.valueToJava2D((x0 + x1) / 2.0, dataArea, edge0);
    float transXRight = (float) domainAxis.valueToJava2D((x1 + x2) / 2.0, dataArea, edge0);

    if (this.roundXCoordinates) {
        transX1 = Math.round(transX1);
        transXLeft = Math.round(transXLeft);
        transXRight = Math.round(transXRight);
    }

    return new float[]{transX1, transXLeft, transXRight};
}

private void handlePositiveAndNegativeValues(double y1, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge1, double[] stack1, double[] stack0, double[] stack2, float[] transXValues, PlotOrientation orientation, GeneralPath left, GeneralPath right) {
    if (y1 >= 0.0) {
        handlePositiveValue(y1, rangeAxis, dataArea, edge1, stack1, stack0, stack2, transXValues, orientation, left, right);
    } else {
        handleNegativeValue(y1, rangeAxis, dataArea, edge1, stack1, stack0, stack2, transXValues, orientation, left, right);
    }
}

private void handlePositiveValue(double y1, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge1, double[] stack1, double[] stack0, double[] stack2, float[] transXValues, PlotOrientation orientation, GeneralPath left, GeneralPath right) {
    // similar to the original code
}

private void handleNegativeValue(double y1, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge1, double[] stack1, double[] stack0, double[] stack2, float[] transXValues, PlotOrientation orientation, GeneralPath left, GeneralPath right) {
    // similar to the original code
}

private void addEntityToCollection(EntityCollection entities, XYDataset dataset, int series, int item, float transX1, float transY1) {
    GeneralPath entityArea = new GeneralPath(left);
    entityArea.append(right, false);
    addEntity(entities, entityArea, dataset, series, item, transX1, transY1);
}