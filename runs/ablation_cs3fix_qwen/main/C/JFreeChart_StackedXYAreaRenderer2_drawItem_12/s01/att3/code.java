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

    // get the data points...
    DataPoint point1 = getDataPoint(dataset, series, item);
    double[] stack1 = getStackValues(tdataset, series, item);

    DataPoint point0 = getDataPoint(dataset, series, Math.max(item - 1, 0));
    double[] stack0 = getStackValues(tdataset, series, Math.max(item - 1, 0));

    int itemCount = dataset.getItemCount(series);
    DataPoint point2 = getDataPoint(dataset, series, Math.min(item + 1, itemCount - 1));
    double[] stack2 = getStackValues(tdataset, series, Math.min(item + 1, itemCount - 1));

    // calculate averages and adjustments
    double xleft = (point0.x + point1.x) / 2.0;
    double xright = (point1.x + point2.x) / 2.0;
    double[] stackLeft = averageStackValues(stack0, stack1);
    double[] stackRight = averageStackValues(stack1, stack2);
    double[] adjStackLeft = adjustedStackValues(stack0, stack1);
    double[] adjStackRight = adjustedStackValues(stack1, stack2);

    // transform coordinates
    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    TransformedCoords coords = transformCoordinates(domainAxis, dataArea, domainEdge, 
                                                     point1.x, xleft, xright);

    float transY1;
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();

    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();

    if (point1.y >= 0.0) {  // handle positive value
        transY1 = (float) rangeAxis.valueToJava2D(point1.y + stack1[1], dataArea, rangeEdge);
        float transStack1 = (float) rangeAxis.valueToJava2D(stack1[1], dataArea, rangeEdge);
        float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[1], dataArea, rangeEdge);

        // LEFT POLYGON
        constructLeftPolygon(left, orientation, point0.y, point1.y, stackLeft[1], 
                           coords.transX1, coords.transXLeft, transY1, transStack1, 
                           transStackLeft, dataArea, rangeAxis, rangeEdge);

        float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[1], dataArea, rangeEdge);
        // RIGHT POLYGON
        constructRightPolygon(right, orientation, point1.y, point2.y, stackRight[1], 
                            coords.transX1, coords.transXRight, transY1, transStack1, 
                            transStackRight, dataArea, rangeAxis, rangeEdge);

    } else {  // handle negative value
        transY1 = (float) rangeAxis.valueToJava2D(point1.y + stack1[0], dataArea, rangeEdge);
        float transStack1 = (float) rangeAxis.valueToJava2D(stack1[0], dataArea, rangeEdge);
        float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[0], dataArea, rangeEdge);

        // LEFT POLYGON
        constructLeftPolygonNegative(left, orientation, point0.y, point1.y, stackLeft[0], 
                                   coords.transX1, coords.transXLeft, transY1, transStack1, 
                                   transStackLeft, dataArea, rangeAxis, rangeEdge);

        float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[0], dataArea, rangeEdge);
        // RIGHT POLYGON
        constructRightPolygonNegative(right, orientation, point1.y, point2.y, stackRight[0], 
                                    coords.transX1, coords.transXRight, transY1, transStack1, 
                                    transStackRight, dataArea, rangeAxis, rangeEdge);
    }

    // Get series Paint and Stroke
    Paint itemPaint = getItemPaint(series, item);
    if (pass == 0) {
        g2.setPaint(itemPaint);
        g2.fill(left);
        g2.fill(right);
    }

    // add an entity for the item...
    if (entities != null) {
        GeneralPath gp = new GeneralPath(left);
        gp.append(right, false);
        entityArea = gp;
        addEntity(entities, entityArea, dataset, series, item, coords.transX1, transY1);
    }
}

// Helper class to hold data point information
private static class DataPoint {
    final double x;
    final double y;
    
    DataPoint(double x, double y) {
        this.x = x;
        this.y = y;
    }
}

// Helper class to hold transformed coordinates
private static class TransformedCoords {
    final float transX1;
    final float transXLeft;
    final float transXRight;
    
    TransformedCoords(float transX1, float transXLeft, float transXRight) {
        this.transX1 = transX1;
        this.transXLeft = transXLeft;
        this.transXRight = transXRight;
    }
}

// Get data point with NaN handling
private DataPoint getDataPoint(XYDataset dataset, int series, int item) {
    double x = dataset.getXValue(series, item);
    double y = dataset.getYValue(series, item);
    if (Double.isNaN(y)) {
        y = 0.0;
    }
    return new DataPoint(x, y);
}

// Transform coordinates
private TransformedCoords transformCoordinates(ValueAxis domainAxis, Rectangle2D dataArea, 
                                              RectangleEdge edge, double x1, double xLeft, double xRight) {
    float transX1 = (float) domainAxis.valueToJava2D(x1, dataArea, edge);
    float transXLeft = (float) domainAxis.valueToJava2D(xLeft, dataArea, edge);
    float transXRight = (float) domainAxis.valueToJava2D(xRight, dataArea, edge);

    if (this.roundXCoordinates) {
        transX1 = Math.round(transX1);
        transXLeft = Math.round(transXLeft);
        transXRight = Math.round(transXRight);
    }
    
    return new TransformedCoords(transX1, transXLeft, transXRight);
}

// Construct left polygon for positive values
private void constructLeftPolygon(GeneralPath left, PlotOrientation orientation, 
                                 double y0, double y1, double stackLeftVal,
                                 float transX1, float transXLeft, 
                                 float transY1, float transStack1, float transStackLeft,
                                 Rectangle2D dataArea, ValueAxis rangeAxis, RectangleEdge edge) {
    if (y0 >= 0.0) {
        double yleft = (y0 + y1) / 2.0 + stackLeftVal;
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge);
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(transX1, transY1);
            left.lineTo(transX1, transStack1);
            left.lineTo(transXLeft, transStackLeft);
            left.lineTo(transXLeft, transYLeft);
        } else {
            left.moveTo(transY1, transX1);
            left.lineTo(transStack1, transX1);
            left.lineTo(transStackLeft, transXLeft);
            left.lineTo(transYLeft, transXLeft);
        }
        left.closePath();
    } else {
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(transX1, transStack1);
            left.lineTo(transX1, transY1);
            left.lineTo(transXLeft, transStackLeft);
        } else {
            left.moveTo(transStack1, transX1);
            left.lineTo(transY1, transX1);
            left.lineTo(transStackLeft, transXLeft);
        }
        left.closePath();
    }
}

// Construct right polygon for positive values
private void constructRightPolygon(GeneralPath right, PlotOrientation orientation,
                                  double y1, double y2, double stackRightVal,
                                  float transX1, float transXRight,
                                  float transY1, float transStack1, float transStackRight,
                                  Rectangle2D dataArea, ValueAxis rangeAxis, RectangleEdge edge) {
    if (y2 >= 0.0) {
        double yright = (y1 + y2) / 2.0 + stackRightVal;
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge);
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(transX1, transStack1);
            right.lineTo(transX1, transY1);
            right.lineTo(transXRight, transYRight);
            right.lineTo(transXRight, transStackRight);
        } else {
            right.moveTo(transStack1, transX1);
            right.lineTo(transY1, transX1);
            right.lineTo(transYRight, transXRight);
            right.lineTo(transStackRight, transXRight);
        }
        right.closePath();
    } else {
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(transX1, transStack1);
            right.lineTo(transX1, transY1);
            right.lineTo(transXRight, transStackRight);
        } else {
            right.moveTo(transStack1, transX1);
            right.lineTo(transY1, transX1);
            right.lineTo(transStackRight, transXRight);
        }
        right.closePath();
    }
}

// Construct left polygon for negative values
private void constructLeftPolygonNegative(GeneralPath left, PlotOrientation orientation,
                                         double y0, double y1, double stackLeftVal,
                                         float transX1, float transXLeft,
                                         float transY1, float transStack1, float transStackLeft,
                                         Rectangle2D dataArea, ValueAxis rangeAxis, RectangleEdge edge) {
    if (y0 >= 0.0) {
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(transX1, transStack1);
            left.lineTo(transX1, transY1);
            left.lineTo(transXLeft, transStackLeft);
        } else {
            left.moveTo(transStack1, transX1);
            left.lineTo(transY1, transX1);
            left.lineTo(transStackLeft, transXLeft);
        }
        left.closePath();
    } else {
        double yleft = (y0 + y1) / 2.0 + stackLeftVal;
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge);
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(transX1, transY1);
            left.lineTo(transX1, transStack1);
            left.lineTo(transXLeft, transStackLeft);
            left.lineTo(transXLeft, transYLeft);
        } else {
            left.moveTo(transY1, transX1);
            left.lineTo(transStack1, transX1);
            left.lineTo(transStackLeft, transXLeft);
            left.lineTo(transYLeft, transXLeft);
        }
        left.closePath();
    }
}

// Construct right polygon for negative values
private void constructRightPolygonNegative(GeneralPath right, PlotOrientation orientation,
                                          double y1, double y2, double stackRightVal,
                                          float transX1, float transXRight,
                                          float transY1, float transStack1, float transStackRight,
                                          Rectangle2D dataArea, ValueAxis rangeAxis, RectangleEdge edge) {
    if (y2 >= 0.0) {
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(transX1, transStack1);
            right.lineTo(transX1, transY1);
            right.lineTo(transXRight, transStackRight);
        } else {
            right.moveTo(transStack1, transX1);
            right.lineTo(transY1, transX1);
            right.lineTo(transStackRight, transXRight);
        }
        right.closePath();
    } else {
        double yright = (y1 + y2) / 2.0 + stackRightVal;
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge);
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(transX1, transStack1);
            right.lineTo(transX1, transY1);
            right.lineTo(transXRight, transYRight);
            right.lineTo(transXRight, transStackRight);
        } else {
            right.moveTo(transStack1, transX1);
            right.lineTo(transY1, transX1);
            right.lineTo(transYRight, transXRight);
            right.lineTo(transStackRight, transXRight);
        }
        right.closePath();
    }
}