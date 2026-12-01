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

    float transX1 = (float) domainAxis.valueToJava2D(x1, dataArea, edge0);
    float transXLeft = (float) domainAxis.valueToJava2D(xleft, dataArea, edge0);
    float transXRight = (float) domainAxis.valueToJava2D(xright, dataArea, edge0);

    if (this.roundXCoordinates) {
        transX1 = Math.round(transX1);
        transXLeft = Math.round(transXLeft);
        transXRight = Math.round(transXRight);
    }

    RectangleEdge edge1 = plot.getRangeAxisEdge();

    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();

    if (y1 >= 0.0) {  // handle positive value
        handlePositiveValue(g2, y1, rangeAxis, dataArea, edge1, stack1, stack0, stack2, transX1, transXLeft, transXRight, orientation, left, right);
    } else {  // handle negative value
        handleNegativeValue(g2, y1, rangeAxis, dataArea, edge1, stack1, stack0, stack2, transX1, transXLeft, transXRight, orientation, left, right);
    }

    Paint itemPaint = getItemPaint(series, item);
    if (pass == 0) {
        g2.setPaint(itemPaint);
        g2.fill(left);
        g2.fill(right);
    }

    if (entities != null) {
        addEntityToCollection(entities, dataset, series, item, transX1, transY1, left, right);
    }
}

private double getValidValue(double value) {
    return Double.isNaN(value) ? 0.0 : value;
}

private void handlePositiveValue(Graphics2D g2, double y1, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge1, double[] stack1, double[] stack0, double[] stack2, float transX1, float transXLeft, float transXRight, PlotOrientation orientation, GeneralPath left, GeneralPath right) {
    // similar to the original code
}

private void handleNegativeValue(Graphics2D g2, double y1, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge1, double[] stack1, double[] stack0, double[] stack2, float transX1, float transXLeft, float transXRight, PlotOrientation orientation, GeneralPath left, GeneralPath right) {
    // similar to the original code
}

private void addEntityToCollection(EntityCollection entities, XYDataset dataset, int series, int item, float transX1, float transY1, GeneralPath left, GeneralPath right) {
    GeneralPath entityArea = new GeneralPath(left);
    entityArea.append(right, false);
    addEntity(entities, entityArea, dataset, series, item, transX1, transY1);
}