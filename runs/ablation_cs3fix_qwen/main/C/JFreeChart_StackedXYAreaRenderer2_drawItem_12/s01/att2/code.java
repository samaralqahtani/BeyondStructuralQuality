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
    DataPointPointers pointers = createDataPointPointers(dataset, tdataset, series, item);
    
    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();

    // calculate the averages and adjustments
    double xleft = (pointers.x0 + pointers.x1) / 2.0;
    double xright = (pointers.x1 + pointers.x2) / 2.0;
    double[] stackLeft = averageStackValues(pointers.stack0, pointers.stack1);
    double[] stackRight = averageStackValues(pointers.stack1, pointers.stack2);
    double[] adjStackLeft = adjustedStackValues(pointers.stack0, pointers.stack1);
    double[] adjStackRight = adjustedStackValues(pointers.stack1, pointers.stack2);

    // transform coordinates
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
                                         adjStackLeft, adjStackRight, transX1, 
                                         transXLeft, transXRight, rangeAxis, 
                                         dataArea, rangeEdge, orientation);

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
        addEntity(entities, entityArea, dataset, series, item, transX1, polygons.transY1);
    }
}

private DataPointPointers createDataPointPointers(XYDataset dataset, TableXYDataset tdataset, int series, int item) {
    DataPointPointers pointers = new DataPointPointers();
    
    // get the data point...
    pointers.x1 = dataset.getXValue(series, item);
    pointers.y1 = dataset.getYValue(series, item);
    if (Double.isNaN(pointers.y1)) {
        pointers.y1 = 0.0;
    }
    pointers.stack1 = getStackValues(tdataset, series, item);

    // get the previous point
    int prevIndex = Math.max(item - 1, 0);
    pointers.x0 = dataset.getXValue(series, prevIndex);
    pointers.y0 = dataset.getYValue(series, prevIndex);
    if (Double.isNaN(pointers.y0)) {
        pointers.y0 = 0.0;
    }
    pointers.stack0 = getStackValues(tdataset, series, prevIndex);

    // get the next point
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
                                 ValueAxis rangeAxis, Rectangle2D dataArea,
                                 RectangleEdge rangeEdge, PlotOrientation orientation) {
    
    PolygonPair polygons = new PolygonPair();
    
    if (pointers.y1 >= 0.0) {  // handle positive value
        polygons.transY1 = (float) rangeAxis.valueToJava2D(pointers.y1 + pointers.stack1[1], dataArea, rangeEdge);
        float transStack1 = (float) rangeAxis.valueToJava2D(pointers.stack1[1], dataArea, rangeEdge);
        float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[1], dataArea, rangeEdge);
        float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[1], dataArea, rangeEdge);

        // Create left polygon for positive value
        polygons.left = createPositiveLeftPolygon(pointers, stackLeft, transX1, transXLeft, 
                                                transStack1, transStackLeft, rangeAxis, 
                                                dataArea, rangeEdge, orientation);

        // Create right polygon for positive value
        polygons.right = createPositiveRightPolygon(pointers, stackRight, transX1, transXRight, 
                                                  transStack1, transStackRight, rangeAxis, 
                                                  dataArea, rangeEdge, orientation);
    } else {  // handle negative value
        polygons.transY1 = (float) rangeAxis.valueToJava2D(pointers.y1 + pointers.stack1[0], dataArea, rangeEdge);
        float transStack1 = (float) rangeAxis.valueToJava2D(pointers.stack1[0], dataArea, rangeEdge);
        float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[0], dataArea, rangeEdge);
        float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[0], dataArea, rangeEdge);

        // Create left polygon for negative value
        polygons.left = createNegativeLeftPolygon(pointers, stackLeft, transX1, transXLeft, 
                                                transStack1, transStackLeft, rangeAxis, 
                                                dataArea, rangeEdge, orientation);

        // Create right polygon for negative value
        polygons.right = createNegativeRightPolygon(pointers, stackRight, transX1, transXRight, 
                                                   transStack1, transStackRight, rangeAxis, 
                                                   dataArea, rangeEdge, orientation);
    }
    
    return polygons;
}

private GeneralPath createPositiveLeftPolygon(DataPointPointers pointers, double[] stackLeft,
                                            float transX1, float transXLeft,
                                            float transStack1, float transStackLeft,
                                            ValueAxis rangeAxis, Rectangle2D dataArea,
                                            RectangleEdge rangeEdge, PlotOrientation orientation) {
    GeneralPath left = new GeneralPath();
    
    if (pointers.y0 >= 0.0) {
        double yleft = (pointers.y0 + pointers.y1) / 2.0 + stackLeft[1];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, rangeEdge);
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(transX1, transStack1);
            left.lineTo(transX1, transStack1);
            left.lineTo(transXLeft, transStackLeft);
            left.lineTo(transXLeft, transYLeft);
        } else {
            left.moveTo(transStack1, transX1);
            left.lineTo(transStack1, transX1);
            left.lineTo(transStackLeft, transXLeft);
            left.lineTo(transYLeft, transXLeft);
        }
        left.closePath();
    } else {
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(transX1, transStack1);
            left.lineTo(transX1, transStack1);
            left.lineTo(transXLeft, transStackLeft);
        } else {
            left.moveTo(transStack1, transX1);
            left.lineTo(transStack1, transX1);
            left.lineTo(transStackLeft, transXLeft);
        }
        left.closePath();
    }
    
    return left;
}

private GeneralPath createPositiveRightPolygon(DataPointPointers pointers, double[] stackRight,
                                              float transX1, float transXRight,
                                              float transStack1, float transStackRight,
                                              ValueAxis rangeAxis, Rectangle2D dataArea,
                                              RectangleEdge rangeEdge, PlotOrientation orientation) {
    GeneralPath right = new GeneralPath();
    
    if (pointers.y2 >= 0.0) {
        double yright = (pointers.y1 + pointers.y2) / 2.0 + stackRight[1];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, rangeEdge);
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(transX1, transStack1);
            right.lineTo(transX1, transStack1);
            right.lineTo(transXRight, transYRight);
            right.lineTo(transXRight, transStackRight);
        } else {
            right.moveTo(transStack1, transX1);
            right.lineTo(transStack1, transX1);
            right.lineTo(transYRight, transXRight);
            right.lineTo(transStackRight, transXRight);
        }
        right.closePath();
    } else {
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(transX1, transStack1);
            right.lineTo(transX1, transStack1);
            right.lineTo(transXRight, transStackRight);
        } else {
            right.moveTo(transStack1, transX1);
            right.lineTo(transStack1, transX1);
            right.lineTo(transStackRight, transXRight);
        }
        right.closePath();
    }
    
    return right;
}

private GeneralPath createNegativeLeftPolygon(DataPointPointers pointers, double[] stackLeft,
                                            float transX1, float transXLeft,
                                            float transStack1, float transStackLeft,
                                            ValueAxis rangeAxis, Rectangle2D dataArea,
                                            RectangleEdge rangeEdge, PlotOrientation orientation) {
    GeneralPath left = new GeneralPath();
    
    if (pointers.y0 >= 0.0) {
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(transX1, transStack1);
            left.lineTo(transX1, transStack1);
            left.lineTo(transXLeft, transStackLeft);
        } else {
            left.moveTo(transStack1, transX1);
            left.lineTo(transStack1, transX1);
            left.lineTo(transStackLeft, transXLeft);
        }
        left.closePath();
    } else {
        double yleft = (pointers.y0 + pointers.y1) / 2.0 + stackLeft[0];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, rangeEdge);
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(transX1, transStack1);
            left.lineTo(transX1, transStack1);
            left.lineTo(transXLeft, transStackLeft);
            left.lineTo(transXLeft, transYLeft);
        } else {
            left.moveTo(transStack1, transX1);
            left.lineTo(transStack1, transX1);
            left.lineTo(transStackLeft, transXLeft);
            left.lineTo(transYLeft, transXLeft);
        }
        left.closePath();
    }
    
    return left;
}

private GeneralPath createNegativeRightPolygon(DataPointPointers pointers, double[] stackRight,
                                             float transX1, float transXRight,
                                             float transStack1, float transStackRight,
                                             ValueAxis rangeAxis, Rectangle2D dataArea,
                                             RectangleEdge rangeEdge, PlotOrientation orientation) {
    GeneralPath right = new GeneralPath();
    
    if (pointers.y2 >= 0.0) {
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(transX1, transStack1);
            right.lineTo(transX1, transStack1);
            right.lineTo(transXRight, transStackRight);
        } else {
            right.moveTo(transStack1, transX1);
            right.lineTo(transStack1, transX1);
            right.lineTo(transStackRight, transXRight);
        }
        right.closePath();
    } else {
        double yright = (pointers.y1 + pointers.y2) / 2.0 + stackRight[0];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, rangeEdge);
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(transX1, transStack1);
            right.lineTo(transX1, transStack1);
            right.lineTo(transXRight, transYRight);
            right.lineTo(transXRight, transStackRight);
        } else {
            right.moveTo(transStack1, transX1);
            right.lineTo(transStack1, transX1);
            right.lineTo(transYRight, transXRight);
            right.lineTo(transStackRight, transXRight);
        }
        right.closePath();
    }
    
    return right;
}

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