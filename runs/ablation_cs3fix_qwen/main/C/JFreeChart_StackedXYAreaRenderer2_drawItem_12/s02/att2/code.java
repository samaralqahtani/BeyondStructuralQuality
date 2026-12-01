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

    // setup for collecting optional entity info...
    Shape entityArea = null;
    EntityCollection entities = null;
    if (info != null) {
        entities = info.getOwner().getEntityCollection();
    }

    TableXYDataset tdataset = (TableXYDataset) dataset;
    PlotOrientation orientation = plot.getOrientation();

    // get the data points and stack values
    DataPointPoints dataPoints = createDataPoints(dataset, tdataset, series, item);
    
    double xleft = (dataPoints.x0 + dataPoints.x1) / 2.0;
    double xright = (dataPoints.x1 + dataPoints.x2) / 2.0;
    double[] stackLeft = averageStackValues(dataPoints.stack0, dataPoints.stack1);
    double[] stackRight = averageStackValues(dataPoints.stack1, dataPoints.stack2);
    double[] adjStackLeft = adjustedStackValues(dataPoints.stack0, dataPoints.stack1);
    double[] adjStackRight = adjustedStackValues(dataPoints.stack1, dataPoints.stack2);

    RectangleEdge edge0 = plot.getDomainAxisEdge();
    float transX1 = (float) domainAxis.valueToJava2D(dataPoints.x1, dataArea, edge0);
    float transXLeft = (float) domainAxis.valueToJava2D(xleft, dataArea, edge0);
    float transXRight = (float) domainAxis.valueToJava2D(xright, dataArea, edge0);

    if (this.roundXCoordinates) {
        transX1 = Math.round(transX1);
        transXLeft = Math.round(transXLeft);
        transXRight = Math.round(transXRight);
    }

    RectangleEdge edge1 = plot.getRangeAxisEdge();
    float transStack1 = calculateTransStack(rangeAxis, dataArea, edge1, dataPoints.stack1, dataPoints.y1 >= 0.0);
    
    PolygonPoints polygonPoints = calculatePolygonPoints(
        dataPoints, stackLeft, stackRight, adjStackLeft, adjStackRight,
        transX1, transXLeft, transXRight, transStack1, 
        domainAxis, rangeAxis, dataArea, edge1, orientation);

    // Get series Paint and Stroke
    Paint itemPaint = getItemPaint(series, item);
    if (pass == 0) {
        g2.setPaint(itemPaint);
        g2.fill(polygonPoints.left);
        g2.fill(polygonPoints.right);
    }

    // add an entity for the item...
    if (entities != null) {
        GeneralPath gp = new GeneralPath(polygonPoints.left);
        gp.append(polygonPoints.right, false);
        entityArea = gp;
        float transY1 = (float) rangeAxis.valueToJava2D(
            dataPoints.y1 + (dataPoints.y1 >= 0.0 ? dataPoints.stack1[1] : dataPoints.stack1[0]), 
            dataArea, edge1);
        addEntity(entities, entityArea, dataset, series, item, transX1, transY1);
    }
}

private DataPointPoints createDataPoints(XYDataset dataset, TableXYDataset tdataset, int series, int item) {
    // get the data point...
    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    if (Double.isNaN(y1)) {
        y1 = 0.0;
    }
    double[] stack1 = getStackValues(tdataset, series, item);

    // get the previous point and the next point so we can calculate a
    // "hot spot" for the area (used by the chart entity)...
    double x0 = dataset.getXValue(series, Math.max(item - 1, 0));
    double y0 = dataset.getYValue(series, Math.max(item - 1, 0));
    if (Double.isNaN(y0)) {
        y0 = 0.0;
    }
    double[] stack0 = getStackValues(tdataset, series, Math.max(item - 1, 0));

    int itemCount = dataset.getItemCount(series);
    double x2 = dataset.getXValue(series, Math.min(item + 1, itemCount - 1));
    double y2 = dataset.getYValue(series, Math.min(item + 1, itemCount - 1));
    if (Double.isNaN(y2)) {
        y2 = 0.0;
    }
    double[] stack2 = getStackValues(tdataset, series, Math.min(item + 1, itemCount - 1));
    
    return new DataPointPoints(x0, x1, x2, y0, y1, y2, stack0, stack1, stack2);
}

private float calculateTransStack(ValueAxis rangeAxis, Rectangle2D dataArea, 
                                 RectangleEdge edge1, double[] stack, boolean isPositive) {
    return (float) rangeAxis.valueToJava2D(isPositive ? stack[1] : stack[0], dataArea, edge1);
}

private PolygonPoints calculatePolygonPoints(DataPointPoints dataPoints,
                                           double[] stackLeft, double[] stackRight,
                                           double[] adjStackLeft, double[] adjStackRight,
                                           float transX1, float transXLeft, float transXRight,
                                           float transStack1,
                                           ValueAxis domainAxis, ValueAxis rangeAxis,
                                           Rectangle2D dataArea, RectangleEdge edge1,
                                           PlotOrientation orientation) {
    
    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();
    
    if (dataPoints.y1 >= 0.0) {  // handle positive value
        return calculatePositivePolygons(dataPoints, stackLeft, stackRight, adjStackLeft, adjStackRight,
                                       transX1, transXLeft, transXRight, transStack1,
                                       rangeAxis, dataArea, edge1, orientation);
    } else {  // handle negative value
        return calculateNegativePolygons(dataPoints, stackLeft, stackRight, adjStackLeft, adjStackRight,
                                       transX1, transXLeft, transXRight, transStack1,
                                       rangeAxis, dataArea, edge1, orientation);
    }
}

private PolygonPoints calculatePositivePolygons(DataPointPoints dataPoints,
                                              double[] stackLeft, double[] stackRight,
                                              double[] adjStackLeft, double[] adjStackRight,
                                              float transX1, float transXLeft, float transXRight,
                                              float transStack1,
                                              ValueAxis rangeAxis, Rectangle2D dataArea,
                                              RectangleEdge edge1, PlotOrientation orientation) {
    
    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();
    
    float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[1], dataArea, edge1);
    
    // LEFT POLYGON
    if (dataPoints.y0 >= 0.0) {
        double yleft = (dataPoints.y0 + dataPoints.y1) / 2.0 + stackLeft[1];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge1);
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(transX1, calculatePosY(dataPoints.y1, dataPoints.stack1[1], rangeAxis, dataArea, edge1));
            left.lineTo(transX1, transStack1);
            left.lineTo(transXLeft, transStackLeft);
            left.lineTo(transXLeft, transYLeft);
        } else {
            left.moveTo(calculatePosY(dataPoints.y1, dataPoints.stack1[1], rangeAxis, dataArea, edge1), transX1);
            left.lineTo(transStack1, transX1);
            left.lineTo(transStackLeft, transXLeft);
            left.lineTo(transYLeft, transXLeft);
        }
        left.closePath();
    } else {
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(transX1, transStack1);
            left.lineTo(transX1, calculatePosY(dataPoints.y1, dataPoints.stack1[1], rangeAxis, dataArea, edge1));
            left.lineTo(transXLeft, transStackLeft);
        } else {
            left.moveTo(transStack1, transX1);
            left.lineTo(calculatePosY(dataPoints.y1, dataPoints.stack1[1], rangeAxis, dataArea, edge1), transX1);
            left.lineTo(transStackLeft, transXLeft);
        }
        left.closePath();
    }

    float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[1], dataArea, edge1);
    // RIGHT POLYGON
    if (dataPoints.y2 >= 0.0) {
        double yright = (dataPoints.y1 + dataPoints.y2) / 2.0 + stackRight[1];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge1);
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(transX1, transStack1);
            right.lineTo(transX1, calculatePosY(dataPoints.y1, dataPoints.stack1[1], rangeAxis, dataArea, edge1));
            right.lineTo(transXRight, transYRight);
            right.lineTo(transXRight, transStackRight);
        } else {
            right.moveTo(transStack1, transX1);
            right.lineTo(calculatePosY(dataPoints.y1, dataPoints.stack1[1], rangeAxis, dataArea, edge1), transX1);
            right.lineTo(transYRight, transXRight);
            right.lineTo(transStackRight, transXRight);
        }
        right.closePath();
    } else {
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(transX1, transStack1);
            right.lineTo(transX1, calculatePosY(dataPoints.y1, dataPoints.stack1[1], rangeAxis, dataArea, edge1));
            right.lineTo(transXRight, transStackRight);
        } else {
            right.moveTo(transStack1, transX1);
            right.lineTo(calculatePosY(dataPoints.y1, dataPoints.stack1[1], rangeAxis, dataArea, edge1), transX1);
            right.lineTo(transStackRight, transXRight);
        }
        right.closePath();
    }
    
    return new PolygonPoints(left, right);
}

private PolygonPoints calculateNegativePolygons(DataPointPoints dataPoints,
                                              double[] stackLeft, double[] stackRight,
                                              double[] adjStackLeft, double[] adjStackRight,
                                              float transX1, float transXLeft, float transXRight,
                                              float transStack1,
                                              ValueAxis rangeAxis, Rectangle2D dataArea,
                                              RectangleEdge edge1, PlotOrientation orientation) {
    
    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();
    
    float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[0], dataArea, edge1);

    // LEFT POLYGON
    if (dataPoints.y0 >= 0.0) {
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(transX1, transStack1);
            left.lineTo(transX1, calculatePosY(dataPoints.y1, dataPoints.stack1[0], rangeAxis, dataArea, edge1));
            left.lineTo(transXLeft, transStackLeft);
        } else {
            left.moveTo(transStack1, transX1);
            left.lineTo(calculatePosY(dataPoints.y1, dataPoints.stack1[0], rangeAxis, dataArea, edge1), transX1);
            left.lineTo(transStackLeft, transXLeft);
        }
        left.closePath();
    } else {
        double yleft = (dataPoints.y0 + dataPoints.y1) / 2.0 + stackLeft[0];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge1);
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(transX1, calculatePosY(dataPoints.y1, dataPoints.stack1[0], rangeAxis, dataArea, edge1));
            left.lineTo(transX1, transStack1);
            left.lineTo(transXLeft, transStackLeft);
            left.lineTo(transXLeft, transYLeft);
        } else {
            left.moveTo(calculatePosY(dataPoints.y1, dataPoints.stack1[0], rangeAxis, dataArea, edge1), transX1);
            left.lineTo(transStack1, transX1);
            left.lineTo(transStackLeft, transXLeft);
            left.lineTo(transYLeft, transXLeft);
        }
        left.closePath();
    }
    
    float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[0], dataArea, edge1);

    // RIGHT POLYGON
    if (dataPoints.y2 >= 0.0) {
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(transX1, transStack1);
            right.lineTo(transX1, calculatePosY(dataPoints.y1, dataPoints.stack1[0], rangeAxis, dataArea, edge1));
            right.lineTo(transXRight, transStackRight);
        } else {
            right.moveTo(transStack1, transX1);
            right.lineTo(calculatePosY(dataPoints.y1, dataPoints.stack1[0], rangeAxis, dataArea, edge1), transX1);
            right.lineTo(transStackRight, transXRight);
        }
        right.closePath();
    } else {
        double yright = (dataPoints.y1 + dataPoints.y2) / 2.0 + stackRight[0];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge1);
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(transX1, transStack1);
            right.lineTo(transX1, calculatePosY(dataPoints.y1, dataPoints.stack1[0], rangeAxis, dataArea, edge1));
            right.lineTo(transXRight, transYRight);
            right.lineTo(transXRight, transStackRight);
        } else {
            right.moveTo(transStack1, transX1);
            right.lineTo(calculatePosY(dataPoints.y1, dataPoints.stack1[0], rangeAxis, dataArea, edge1), transX1);
            right.lineTo(transYRight, transXRight);
            right.lineTo(transStackRight, transXRight);
        }
        right.closePath();
    }
    
    return new PolygonPoints(left, right);
}

private float calculatePosY(double y, double stack, ValueAxis rangeAxis, 
                           Rectangle2D dataArea, RectangleEdge edge) {
    return (float) rangeAxis.valueToJava2D(y + stack, dataArea, edge);
}

private static class DataPointPoints {
    final double x0, x1, x2, y0, y1, y2;
    final double[] stack0, stack1, stack2;
    
    DataPointPoints(double x0, double x1, double x2, double y0, double y1, double y2,
                    double[] stack0, double[] stack1, double[] stack2) {
        this.x0 = x0;
        this.x1 = x1;
        this.x2 = x2;
        this.y0 = y0;
        this.y1 = y1;
        this.y2 = y2;
        this.stack0 = stack0;
        this.stack1 = stack1;
        this.stack2 = stack2;
    }
}

private static class PolygonPoints {
    final GeneralPath left;
    final GeneralPath right;
    
    PolygonPoints(GeneralPath left, GeneralPath right) {
        this.left = left;
        this.right = right;
    }
}