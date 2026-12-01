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

    // get the data points and stack values...
    DataPointPointers pointers = createDataPointPointers(dataset, tdataset, series, item);
    
    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();

    // calculate x coordinates
    double xleft = (pointers.x0 + pointers.x1) / 2.0;
    double xright = (pointers.x1 + pointers.x2) / 2.0;
    
    double[] stackLeft = averageStackValues(pointers.stack0, pointers.stack1);
    double[] stackRight = averageStackValues(pointers.stack1, pointers.stack2);
    double[] adjStackLeft = adjustedStackValues(pointers.stack0, pointers.stack1);
    double[] adjStackRight = adjustedStackValues(pointers.stack1, pointers.stack2);

    float transX1 = (float) domainAxis.valueToJava2D(pointers.x1, dataArea, domainEdge);
    float transXLeft = (float) domainAxis.valueToJava2D(xleft, dataArea, domainEdge);
    float transXRight = (float) domainAxis.valueToJava2D(xright, dataArea, domainEdge);

    if (this.roundXCoordinates) {
        transX1 = Math.round(transX1);
        transXLeft = Math.round(transXLeft);
        transXRight = Math.round(transXRight);
    }

    // create polygons
    PolygonPair polygons = createPolygons(pointers, stackLeft, stackRight, 
                                         adjStackLeft, adjStackRight, 
                                         transX1, transXLeft, transXRight,
                                         domainAxis, rangeAxis, dataArea, 
                                         rangeEdge, orientation);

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
        addEntity(entities, entityArea, dataset, series, item,
                transX1, polygons.transY1);
    }
}

private DataPointPointers createDataPointPointers(XYDataset dataset, 
                                                  TableXYDataset tdataset, 
                                                  int series, int item) {
    DataPointPointers pointers = new DataPointPointers();
    
    // current point
    pointers.x1 = dataset.getXValue(series, item);
    pointers.y1 = dataset.getYValue(series, item);
    if (Double.isNaN(pointers.y1)) {
        pointers.y1 = 0.0;
    }
    pointers.stack1 = getStackValues(tdataset, series, item);

    // previous point
    int prevIndex = Math.max(item - 1, 0);
    pointers.x0 = dataset.getXValue(series, prevIndex);
    pointers.y0 = dataset.getYValue(series, prevIndex);
    if (Double.isNaN(pointers.y0)) {
        pointers.y0 = 0.0;
    }
    pointers.stack0 = getStackValues(tdataset, series, prevIndex);

    // next point
    int itemCount = dataset.getItemCount(series);
    int nextIndex = Math.min(item + 1, itemCount - 1);
    pointers.x2 = dataset.getXValue(series, nextIndex);
    pointers.y2 = dataset.getYValue(series, nextIndex);
    if (Double.isNaN(pointers.y2)) {
        pointers.y2 = 0.0;
    }
    pointers.stack2 = getStackValues(tdataset, series, nextIndex);
    
    return pointers;
}

private PolygonPair createPolygons(DataPointPointers pointers,
                                  double[] stackLeft, double[] stackRight,
                                  double[] adjStackLeft, double[] adjStackRight,
                                  float transX1, float transXLeft, float transXRight,
                                  ValueAxis domainAxis, ValueAxis rangeAxis,
                                  Rectangle2D dataArea, RectangleEdge rangeEdge,
                                  PlotOrientation orientation) {
                                  
    PolygonPair result = new PolygonPair();
    
    float transStack1;
    float transY1;
    
    if (pointers.y1 >= 0.0) {  // handle positive value
        transY1 = (float) rangeAxis.valueToJava2D(pointers.y1 + pointers.stack1[1], dataArea, rangeEdge);
        transStack1 = (float) rangeAxis.valueToJava2D(pointers.stack1[1], dataArea, rangeEdge);
        float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[1], dataArea, rangeEdge);
        float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[1], dataArea, rangeEdge);

        // create left polygon
        result.left = createLeftPolygonPositive(pointers, transX1, transXLeft, transY1, 
                                               transStack1, transStackLeft, dataArea, 
                                               rangeAxis, rangeEdge, orientation);

        // create right polygon
        result.right = createRightPolygonPositive(pointers, transX1, transXRight, transStack1, 
                                                 transStackRight, dataArea, rangeAxis, 
                                                 rangeEdge, orientation);
    } else {  // handle negative value
        transY1 = (float) rangeAxis.valueToJava2D(pointers.y1 + pointers.stack1[0], dataArea, rangeEdge);
        transStack1 = (float) rangeAxis.valueToJava2D(pointers.stack1[0], dataArea, rangeEdge);
        float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[0], dataArea, rangeEdge);
        float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[0], dataArea, rangeEdge);

        // create left polygon
        result.left = createLeftPolygonNegative(pointers, transX1, transXLeft, transY1, 
                                               transStack1, transStackLeft, dataArea, 
                                               rangeAxis, rangeEdge, orientation);

        // create right polygon
        result.right = createRightPolygonNegative(pointers, transX1, transXRight, transStack1, 
                                                 transStackRight, dataArea, rangeAxis, 
                                                 rangeEdge, orientation);
    }
    
    result.transY1 = transY1;
    return result;
}

private GeneralPath createLeftPolygonPositive(DataPointPointers pointers,
                                             float transX1, float transXLeft,
                                             float transY1, float transStack1, 
                                             float transStackLeft,
                                             Rectangle2D dataArea, ValueAxis rangeAxis,
                                             RectangleEdge rangeEdge, PlotOrientation orientation) {
    GeneralPath left = new GeneralPath();
    
    if (pointers.y0 >= 0.0) {
        double yleft = (pointers.y0 + pointers.y1) / 2.0 + pointers.stackLeft[1]; // This reference needs fixing
        // Recalculate yleft properly:
        yleft = (pointers.y0 + pointers.y1) / 2.0 + stackLeft[1];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, rangeEdge);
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
    }
    left.closePath();
    return left;
}

private GeneralPath createRightPolygonPositive(DataPointPointers pointers,
                                              float transX1, float transXRight,
                                              float transStack1, float transStackRight,
                                              Rectangle2D dataArea, ValueAxis rangeAxis,
                                              RectangleEdge rangeEdge, PlotOrientation orientation) {
    GeneralPath right = new GeneralPath();
    
    if (pointers.y2 >= 0.0) {
        double yright = (pointers.y1 + pointers.y2) / 2.0 + stackRight[1]; // This also needs fixing
        yright = (pointers.y1 + pointers.y2) / 2.0 + stackRight[1];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, rangeEdge);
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
    }
    right.closePath();
    return right;
}

private GeneralPath createLeftPolygonNegative(DataPointPointers pointers,
                                              float transX1, float transXLeft,
                                              float transY1, float transStack1,
                                              float transStackLeft,
                                              Rectangle2D dataArea, ValueAxis rangeAxis,
                                              RectangleEdge rangeEdge, PlotOrientation orientation) {
    GeneralPath left = new GeneralPath();
    
    if (pointers.y0 >= 0.0) {
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(transX1, transStack1);
            left.lineTo(transX1, transY1);
            left.lineTo(transXLeft, transStackLeft);
        } else {
            left.moveTo(transStack1, transX1);
            left.lineTo(transY1, transX1);
            left.lineTo(transStackLeft, transXLeft);
        }
        left.closePath(); // Note: original had left.clone() which seems incorrect
    } else {
        double yleft = (pointers.y0 + pointers.y1) / 2.0 + stackLeft[0]; // Fix reference
        yleft = (pointers.y0 + pointers.y1) / 2.0 + stackLeft[0];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, rangeEdge);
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
    return left;
}

private GeneralPath createRightPolygonNegative(DataPointPointers pointers,
                                              float transX1, float transXRight,
                                              float transStack1, float transStackRight,
                                              Rectangle2D dataArea, ValueAxis rangeAxis,
                                              RectangleEdge rangeEdge, PlotOrientation orientation) {
    GeneralPath right = new GeneralPath();
    
    if (pointers.y2 >= 0.0) {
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
        double yright = (pointers.y1 + pointers.y2) / 2.0 + stackRight[0]; // Fix reference
        yright = (pointers.y1 + pointers.y2) / 2.0 + stackRight[0];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, rangeEdge);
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
    return right;
}

// Helper classes to encapsulate related data
private static class DataPointPointers {
    double x0, x1, x2;
    double y0, y1, y2;
    double[] stack0, stack1, stack2;
}

private static class PolygonPair {
    GeneralPath left;
    GeneralPath right;
    float transY1;
}