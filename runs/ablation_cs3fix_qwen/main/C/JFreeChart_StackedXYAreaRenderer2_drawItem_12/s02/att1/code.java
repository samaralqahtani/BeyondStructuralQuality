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
    
    float transX1 = (float) domainAxis.valueToJava2D(pointers.x1, dataArea, domainEdge);
    float transXLeft = (float) domainAxis.valueToJava2D(xleft, dataArea, domainEdge);
    float transXRight = (float) domainAxis.valueToJava2D(xright, dataArea, domainEdge);

    if (this.roundXCoordinates) {
        transX1 = Math.round(transX1);
        transXLeft = Math.round(transXLeft);
        transXRight = Math.round(transXRight);
    }

    // calculate stack values
    double[] stackLeft = averageStackValues(pointers.stack0, pointers.stack1);
    double[] stackRight = averageStackValues(pointers.stack1, pointers.stack2);
    double[] adjStackLeft = adjustedStackValues(pointers.stack0, pointers.stack1);
    double[] adjStackRight = adjustedStackValues(pointers.stack1, pointers.stack2);

    // create polygons
    PolygonPair polygons = createPolygons(pointers, stackLeft, stackRight, 
                                         adjStackLeft, adjStackRight, rangeAxis, 
                                         dataArea, rangeEdge, transX1, transXLeft, 
                                         transXRight, orientation);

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
        float transY1 = calculateTransY1(pointers.y1, pointers.stack1, rangeAxis, dataArea, rangeEdge);
        addEntity(entities, entityArea, dataset, series, item, transX1, transY1);
    }
}

private DataPointPointers createDataPointPointers(XYDataset dataset, TableXYDataset tdataset, 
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
                                 ValueAxis rangeAxis, Rectangle2D dataArea, 
                                 RectangleEdge rangeEdge, float transX1, 
                                 float transXLeft, float transXRight, 
                                 PlotOrientation orientation) {
    PolygonPair polygons = new PolygonPair();
    
    if (pointers.y1 >= 0.0) {
        createPositivePolygons(polygons, pointers, stackLeft, stackRight, 
                              adjStackLeft, adjStackRight, rangeAxis, dataArea, 
                              rangeEdge, transX1, transXLeft, transXRight, orientation);
    } else {
        createNegativePolygons(polygons, pointers, stackLeft, stackRight, 
                              adjStackLeft, adjStackRight, rangeAxis, dataArea, 
                              rangeEdge, transX1, transXLeft, transXRight, orientation);
    }
    
    return polygons;
}

private void createPositivePolygons(PolygonPair polygons, DataPointPointers pointers,
                                  double[] stackLeft, double[] stackRight,
                                  double[] adjStackLeft, double[] adjStackRight,
                                  ValueAxis rangeAxis, Rectangle2D dataArea, 
                                  RectangleEdge rangeEdge, float transX1, 
                                  float transXLeft, float transXRight, 
                                  PlotOrientation orientation) {
    float transY1 = (float) rangeAxis.valueToJava2D(pointers.y1 + pointers.stack1[1], dataArea, rangeEdge);
    float transStack1 = (float) rangeAxis.valueToJava2D(pointers.stack1[1], dataArea, rangeEdge);
    float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[1], dataArea, rangeEdge);
    float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[1], dataArea, rangeEdge);

    // LEFT POLYGON
    polygons.left = new GeneralPath();
    if (pointers.y0 >= 0.0) {
        double yleft = (pointers.y0 + pointers.y1) / 2.0 + stackLeft[1];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, rangeEdge);
        if (orientation == PlotOrientation.VERTICAL) {
            polygons.left.moveTo(transX1, transY1);
            polygons.left.lineTo(transX1, transStack1);
            polygons.left.lineTo(transXLeft, transStackLeft);
            polygons.left.lineTo(transXLeft, transYLeft);
        } else {
            polygons.left.moveTo(transY1, transX1);
            polygons.left.lineTo(transStack1, transX1);
            polygons.left.lineTo(transStackLeft, transXLeft);
            polygons.left.lineTo(transYLeft, transXLeft);
        }
        polygons.left.closePath();
    } else {
        if (orientation == PlotOrientation.VERTICAL) {
            polygons.left.moveTo(transX1, transStack1);
            polygons.left.lineTo(transX1, transY1);
            polygons.left.lineTo(transXLeft, transStackLeft);
        } else {
            polygons.left.moveTo(transStack1, transX1);
            polygons.left.lineTo(transY1, transX1);
            polygons.left.lineTo(transStackLeft, transXLeft);
        }
        polygons.left.closePath();
    }

    // RIGHT POLYGON
    polygons.right = new GeneralPath();
    if (pointers.y2 >= 0.0) {
        double yright = (pointers.y1 + pointers.y2) / 2.0 + stackRight[1];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, rangeEdge);
        if (orientation == PlotOrientation.VERTICAL) {
            polygons.right.moveTo(transX1, transStack1);
            polygons.right.lineTo(transX1, transY1);
            polygons.right.lineTo(transXRight, transYRight);
            polygons.right.lineTo(transXRight, transStackRight);
        } else {
            polygons.right.moveTo(transStack1, transX1);
            polygons.right.lineTo(transY1, transX1);
            polygons.right.lineTo(transYRight, transXRight);
            polygons.right.lineTo(transStackRight, transXRight);
        }
        polygons.right.closePath();
    } else {
        if (orientation == PlotOrientation.VERTICAL) {
            polygons.right.moveTo(transX1, transStack1);
            polygons.right.lineTo(transX1, transY1);
            polygons.right.lineTo(transXRight, transStackRight);
        } else {
            polygons.right.moveTo(transStack1, transX1);
            polygons.right.lineTo(transY1, transX1);
            polygons.right.lineTo(transStackRight, transXRight);
        }
        polygons.right.closePath();
    }
}

private void createNegativePolygons(PolygonPair polygons, DataPointPointers pointers,
                                  double[] stackLeft, double[] stackRight,
                                  double[] adjStackLeft, double[] adjStackRight,
                                  ValueAxis rangeAxis, Rectangle2D dataArea, 
                                  RectangleEdge rangeEdge, float transX1, 
                                  float transXLeft, float transXRight, 
                                  PlotOrientation orientation) {
    float transY1 = (float) rangeAxis.valueToJava2D(pointers.y1 + pointers.stack1[0], dataArea, rangeEdge);
    float transStack1 = (float) rangeAxis.valueToJava2D(pointers.stack1[0], dataArea, rangeEdge);
    float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[0], dataArea, rangeEdge);
    float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[0], dataArea, rangeEdge);

    // LEFT POLYGON
    polygons.left = new GeneralPath();
    if (pointers.y0 >= 0.0) {
        if (orientation == PlotOrientation.VERTICAL) {
            polygons.left.moveTo(transX1, transStack1);
            polygons.left.lineTo(transX1, transY1);
            polygons.left.lineTo(transXLeft, transStackLeft);
        } else {
            polygons.left.moveTo(transStack1, transX1);
            polygons.left.lineTo(transY1, transX1);
            polygons.left.lineTo(transStackLeft, transXLeft);
        }
        polygons.left.closePath();
    } else {
        double yleft = (pointers.y0 + pointers.y1) / 2.0 + stackLeft[0];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, rangeEdge);
        if (orientation == PlotOrientation.VERTICAL) {
            polygons.left.moveTo(transX1, transY1);
            polygons.left.lineTo(transX1, transStack1);
            polygons.left.lineTo(transXLeft, transStackLeft);
            polygons.left.lineTo(transXLeft, transYLeft);
        } else {
            polygons.left.moveTo(transY1, transX1);
            polygons.left.lineTo(transStack1, transX1);
            polygons.left.lineTo(transStackLeft, transXLeft);
            polygons.left.lineTo(transYLeft, transXLeft);
        }
        polygons.left.closePath();
    }

    // RIGHT POLYGON
    polygons.right = new GeneralPath();
    if (pointers.y2 >= 0.0) {
        if (orientation == PlotOrientation.VERTICAL) {
            polygons.right.moveTo(transX1, transStack1);
            polygons.right.lineTo(transX1, transY1);
            polygons.right.lineTo(transXRight, transStackRight);
        } else {
            polygons.right.moveTo(transStack1, transX1);
            polygons.right.lineTo(transY1, transX1);
            polygons.right.lineTo(transStackRight, transXRight);
        }
        polygons.right.closePath();
    } else {
        double yright = (pointers.y1 + pointers.y2) / 2.0 + stackRight[0];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, rangeEdge);
        if (orientation == PlotOrientation.VERTICAL) {
            polygons.right.moveTo(transX1, transStack1);
            polygons.right.lineTo(transX1, transY1);
            polygons.right.lineTo(transXRight, transYRight);
            polygons.right.lineTo(transXRight, transStackRight);
        } else {
            polygons.right.moveTo(transStack1, transX1);
            polygons.right.lineTo(transY1, transX1);
            polygons.right.lineTo(transYRight, transXRight);
            polygons.right.lineTo(transStackRight, transXRight);
        }
        polygons.right.closePath();
    }
}

private float calculateTransY1(double y1, double[] stack1, ValueAxis rangeAxis, 
                              Rectangle2D dataArea, RectangleEdge rangeEdge) {
    if (y1 >= 0.0) {
        return (float) rangeAxis.valueToJava2D(y1 + stack1[1], dataArea, rangeEdge);
    } else {
        return (float) rangeAxis.valueToJava2D(y1 + stack1[0], dataArea, rangeEdge);
    }
}

private static class DataPointPointers {
    double x0, y0, x1, y1, x2, y2;
    double[] stack0, stack1, stack2;
}

private static class PolygonPair {
    GeneralPath left;
    GeneralPath right;
}