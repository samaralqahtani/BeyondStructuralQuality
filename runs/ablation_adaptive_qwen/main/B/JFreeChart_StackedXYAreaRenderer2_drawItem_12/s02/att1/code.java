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
    TransformedXCoords transX = transformXCoordinates(domainAxis, dataArea, domainEdge, 
                                                     point1.x, xleft, xright);

    float transY1;
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();

    // create polygons
    PolygonPair polygons = createPolygons(point1.y, point0.y, point2.y, stack1, stack0, 
                                          stack2, adjStackLeft, adjStackRight, stackLeft, 
                                          stackRight, transX, rangeAxis, dataArea, rangeEdge, 
                                          orientation);

    // Get series Paint and Stroke
    Paint itemPaint = getItemPaint(series, item);
    if (pass == 0) {
        g2.setPaint(itemPaint);
        g2.fill(polygons.left);
        g2.fill(polygons.right);
    }

    // add an entity for the item...
    if (entities != null) {
        GeneralPath gp = new GeneralPath(polygons.left);
        gp.append(polygons.right, false);
        entityArea = gp;
        addEntity(entities, entityArea, dataset, series, item, transX.transX1, transY1);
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

// Helper class to hold transformed X coordinates
private static class TransformedXCoords {
    final float transX1;
    final float transXLeft;
    final float transXRight;
    
    TransformedXCoords(float transX1, float transXLeft, float transXRight) {
        this.transX1 = transX1;
        this.transXLeft = transXLeft;
        this.transXRight = transXRight;
    }
}

// Helper class to hold polygon pair
private static class PolygonPair {
    final GeneralPath left;
    final GeneralPath right;
    
    PolygonPair(GeneralPath left, GeneralPath right) {
        this.left = left;
        this.right = right;
    }
}

// Helper method to get and normalize data point
private DataPoint getDataPoint(XYDataset dataset, int series, int item) {
    double x = dataset.getXValue(series, item);
    double y = dataset.getYValue(series, item);
    if (Double.isNaN(y)) {
        y = 0.0;
    }
    return new DataPoint(x, y);
}

// Helper method to transform X coordinates
private TransformedXCoords transformXCoordinates(ValueAxis domainAxis, Rectangle2D dataArea, 
                                                 RectangleEdge edge, double x1, double xleft, 
                                                 double xright) {
    float transX1 = (float) domainAxis.valueToJava2D(x1, dataArea, edge);
    float transXLeft = (float) domainAxis.valueToJava2D(xleft, dataArea, edge);
    float transXRight = (float) domainAxis.valueToJava2D(xright, dataArea, edge);

    if (this.roundXCoordinates) {
        transX1 = Math.round(transX1);
        transXLeft = Math.round(transXLeft);
        transXRight = Math.round(transXRight);
    }
    
    return new TransformedXCoords(transX1, transXLeft, transXRight);
}

// Helper method to create polygons
private PolygonPair createPolygons(double y1, double y0, double y2, 
                                  double[] stack1, double[] stack0, double[] stack2,
                                  double[] adjStackLeft, double[] adjStackRight,
                                  double[] stackLeft, double[] stackRight,
                                  TransformedXCoords transX, ValueAxis rangeAxis,
                                  Rectangle2D dataArea, RectangleEdge edge, 
                                  PlotOrientation orientation) {
    
    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();
    
    if (y1 >= 0.0) {  // handle positive value
        return createPositiveValuePolygons(y1, y0, y2, stack1, stack0, stack2,
                                           adjStackLeft, adjStackRight, stackLeft, stackRight,
                                           transX, rangeAxis, dataArea, edge, orientation, 
                                           left, right);
    } else {  // handle negative value
        return createNegativeValuePolygons(y1, y0, y2, stack1, stack0, stack2,
                                           adjStackLeft, adjStackRight, stackLeft, stackRight,
                                           transX, rangeAxis, dataArea, edge, orientation, 
                                           left, right);
    }
}

private PolygonPair createPositiveValuePolygons(double y1, double y0, double y2, 
                                               double[] stack1, double[] stack0, double[] stack2,
                                               double[] adjStackLeft, double[] adjStackRight,
                                               double[] stackLeft, double[] stackRight,
                                               TransformedXCoords transX, ValueAxis rangeAxis,
                                               Rectangle2D dataArea, RectangleEdge edge, 
                                               PlotOrientation orientation, 
                                               GeneralPath left, GeneralPath right) {
    
    float transY1 = (float) rangeAxis.valueToJava2D(y1 + stack1[1], dataArea, edge);
    float transStack1 = (float) rangeAxis.valueToJava2D(stack1[1], dataArea, edge);
    float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[1], dataArea, edge);

    // LEFT POLYGON
    if (y0 >= 0.0) {
        double yleft = (y0 + y1) / 2.0 + stackLeft[1];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge);
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(transX.transX1, transY1);
            left.lineTo(transX.transX1, transStack1);
            left.lineTo(transX.transXLeft, transStackLeft);
            left.lineTo(transX.transXLeft, transYLeft);
        } else {
            left.moveTo(transY1, transX.transX1);
            left.lineTo(transStack1, transX.transX1);
            left.lineTo(transStackLeft, transX.transXLeft);
            left.lineTo(transYLeft, transX.transXLeft);
        }
        left.closePath();
    } else {
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(transX.transX1, transStack1);
            left.lineTo(transX.transX1, transY1);
            left.lineTo(transX.transXLeft, transStackLeft);
        } else {
            left.moveTo(transStack1, transX.transX1);
            left.lineTo(transY1, transX.transX1);
            left.lineTo(transStackLeft, transX.transXLeft);
        }
        left.closePath();
    }

    float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[1], dataArea, edge);
    // RIGHT POLYGON
    if (y2 >= 0.0) {
        double yright = (y1 + y2) / 2.0 + stackRight[1];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge);
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(transX.transX1, transStack1);
            right.lineTo(transX.transX1, transY1);
            right.lineTo(transX.transXRight, transYRight);
            right.lineTo(transX.transXRight, transStackRight);
        } else {
            right.moveTo(transStack1, transX.transX1);
            right.lineTo(transY1, transX.transX1);
            right.lineTo(transYRight, transX.transXRight);
            right.lineTo(transStackRight, transX.transXRight);
        }
        right.closePath();
    } else {
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(transX.transX1, transStack1);
            right.lineTo(transX.transX1, transY1);
            right.lineTo(transX.transXRight, transStackRight);
        } else {
            right.moveTo(transStack1, transX.transX1);
            right.lineTo(transY1, transX.transX1);
            right.lineTo(transStackRight, transX.transXRight);
        }
        right.closePath();
    }
    
    return new PolygonPair(left, right);
}

private PolygonPair createNegativeValuePolygons(double y1, double y0, double y2, 
                                               double[] stack1, double[] stack0, double[] stack2,
                                               double[] adjStackLeft, double[] adjStackRight,
                                               double[] stackLeft, double[] stackRight,
                                               TransformedXCoords transX, ValueAxis rangeAxis,
                                               Rectangle2D dataArea, RectangleEdge edge, 
                                               PlotOrientation orientation, 
                                               GeneralPath left, GeneralPath right) {
    
    float transY1 = (float) rangeAxis.valueToJava2D(y1 + stack1[0], dataArea, edge);
    float transStack1 = (float) rangeAxis.valueToJava2D(stack1[0], dataArea, edge);
    float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[0], dataArea, edge);

    // LEFT POLYGON
    if (y0 >= 0.0) {
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(transX.transX1, transStack1);
            left.lineTo(transX.transX1, transY1);
            left.lineTo(transX.transXLeft, transStackLeft);
        } else {
            left.moveTo(transStack1, transX.transX1);
            left.lineTo(transY1, transX.transX1);
            left.lineTo(transStackLeft, transX.transXLeft);
        }
        left.closePath();
    } else {
        double yleft = (y0 + y1) / 2.0 + stackLeft[0];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge);
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(transX.transX1, transY1);
            left.lineTo(transX.transX1, transStack1);
            left.lineTo(transX.transXLeft, transStackLeft);
            left.lineTo(transX.transXLeft, transYLeft);
        } else {
            left.moveTo(transY1, transX.transX1);
            left.lineTo(transStack1, transX.transX1);
            left.lineTo(transStackLeft, transX.transXLeft);
            left.lineTo(transYLeft, transX.transXLeft);
        }
        left.closePath();
    }
    
    float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[0], dataArea, edge);

    // RIGHT POLYGON
    if (y2 >= 0.0) {
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(transX.transX1, transStack1);
            right.lineTo(transX.transX1, transY1);
            right.lineTo(transX.transXRight, transStackRight);
        } else {
            right.moveTo(transStack1, transX.transX1);
            right.lineTo(transY1, transX.transX1);
            right.lineTo(transStackRight, transX.transXRight);
        }
        right.closePath();
    } else {
        double yright = (y1 + y2) / 2.0 + stackRight[0];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge);
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(transX.transX1, transStack1);
            right.lineTo(transX.transX1, transY1);
            right.lineTo(transX.transXRight, transYRight);
            right.lineTo(transX.transXRight, transStackRight);
        } else {
            right.moveTo(transStack1, transX.transX1);
            right.lineTo(transY1, transX.transX1);
            right.lineTo(transYRight, transX.transXRight);
            right.lineTo(transStackRight, transX.transXRight);
        }
        right.closePath();
    }
    
    return new PolygonPair(left, right);
}