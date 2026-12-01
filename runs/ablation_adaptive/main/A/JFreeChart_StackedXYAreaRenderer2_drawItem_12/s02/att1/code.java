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

    double[] stackLeft = averageStackValues(stack0, stack1);
    double[] stackRight = averageStackValues(stack1, stack2);
    double[] adjStackLeft = adjustedStackValues(stack0, stack1);
    double[] adjStackRight = adjustedStackValues(stack1, stack2);

    RectangleEdge edge0 = plot.getDomainAxisEdge();
    RectangleEdge edge1 = plot.getRangeAxisEdge();

    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();

    drawLeftPolygon(left, orientation, rangeAxis, dataArea, edge1, stack1, adjStackLeft, stack0, stackLeft, series, item, dataset);
    drawRightPolygon(right, orientation, rangeAxis, dataArea, edge1, stack1, adjStackRight, stack2, stackRight, series, item, dataset);

    Paint itemPaint = getItemPaint(series, item);
    if (pass == 0) {
        g2.setPaint(itemPaint);
        g2.fill(left);
        g2.fill(right);
    }

    if (entities != null) {
        addEntity(entities, left, right, dataset, series, item, domainAxis, dataArea, edge0);
    }
}

private EntityCollection getEntities(PlotRenderingInfo info) {
    return info != null ? info.getOwner().getEntityCollection() : null;
}

private void drawLeftPolygon(GeneralPath left, PlotOrientation orientation, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge1, double[] stack1, double[] adjStackLeft, double[] stack0, double[] stackLeft, int series, int item, XYDataset dataset) {
    double y0 = getValidValue(dataset.getYValue(series, Math.max(item - 1, 0)));
    double y1 = getValidValue(dataset.getYValue(series, item));
    float transY1 = getTransformedValue(y1, stack1[1], rangeAxis, dataArea, edge1);
    float transStack1 = getTransformedValue(stack1[1], rangeAxis, dataArea, edge1);
    float transStackLeft = getTransformedValue(adjStackLeft[1], rangeAxis, dataArea, edge1);

    if (y1 >= 0.0) {
        if (y0 >= 0.0) {
            double yleft = (y0 + y1) / 2.0 + stackLeft[1];
            float transYLeft = getTransformedValue(yleft, rangeAxis, dataArea, edge1);
            addCoordinatesToPath(left, orientation, transX1, transY1, transStack1, transXLeft, transStackLeft, transYLeft);
        } else {
            addCoordinatesToPath(left, orientation, transX1, transY1, transStack1, transXLeft, transStackLeft);
        }
    } else {
        // handle negative value
        // similar to the above if block
    }
}

private void drawRightPolygon(GeneralPath right, PlotOrientation orientation, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge1, double[] stack1, double[] adjStackRight, double[] stack2, double[] stackRight, int series, int item, XYDataset dataset) {
    // similar to drawLeftPolygon
}

private double getValidValue(double value) {
    return Double.isNaN(value) ? 0.0 : value;
}

private float getTransformedValue(double value, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge1) {
    return (float) rangeAxis.valueToJava2D(value, dataArea, edge1);
}

private void addCoordinatesToPath(GeneralPath path, PlotOrientation orientation, float... coordinates) {
    if (orientation == PlotOrientation.VERTICAL) {
        path.moveTo(coordinates[0], coordinates[1]);
        path.lineTo(coordinates[2], coordinates[3]);
        path.lineTo(coordinates[4], coordinates[5]);
        if (coordinates.length > 6) {
            path.lineTo(coordinates[6], coordinates[7]);
        }
    } else {
        path.moveTo(coordinates[1], coordinates[0]);
        path.lineTo(coordinates[3], coordinates[2]);
        path.lineTo(coordinates[5], coordinates[4]);
        if (coordinates.length > 6) {
            path.lineTo(coordinates[7], coordinates[6]);
        }
    }
    path.closePath();
}

private void addEntity(EntityCollection entities, GeneralPath left, GeneralPath right, XYDataset dataset, int series, int item, ValueAxis domainAxis, Rectangle2D dataArea, RectangleEdge edge0) {
    GeneralPath entityArea = new GeneralPath(left);
    entityArea.append(right, false);
    double x1 = dataset.getXValue(series, item);
    double y1 = getValidValue(dataset.getYValue(series, item));
    float transX1 = getTransformedValue(x1, domainAxis, dataArea, edge0);
    float transY1 = getTransformedValue(y1, domainAxis, dataArea, edge0);
    addEntity(entities, entityArea, dataset, series, item, transX1, transY1);
}