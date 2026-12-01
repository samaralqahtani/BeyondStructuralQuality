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
    DataPoint current = getDataPoint(dataset, series, item);
    DataPoint previous = getDataPoint(dataset, series, Math.max(item - 1, 0));
    DataPoint next = getDataPoint(dataset, series, 
                                  Math.min(item + 1, dataset.getItemCount(series) - 1));

    double[] stackCurrent = getStackValues(tdataset, series, item);
    double[] stackPrevious = getStackValues(tdataset, series, Math.max(item - 1, 0));
    double[] stackNext = getStackValues(tdataset, series, 
                                       Math.min(item + 1, dataset.getItemCount(series) - 1));

    // calculate intermediate values
    double xLeft = (previous.x + current.x) / 2.0;
    double xRight = (current.x + next.x) / 2.0;
    double[] stackLeft = averageStackValues(stackPrevious, stackCurrent);
    double[] stackRight = averageStackValues(stackCurrent, stackNext);
    double[] adjStackLeft = adjustedStackValues(stackPrevious, stackCurrent);
    double[] adjStackRight = adjustedStackValues(stackCurrent, stackNext);

    // transform coordinates
    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    float transX1 = (float) domainAxis.valueToJava2D(current.x, dataArea, domainEdge);
    float transXLeft = (float) domainAxis.valueToJava2D(xLeft, dataArea, domainEdge);
    float transXRight = (float) domainAxis.valueToJava2D(xRight, dataArea, domainEdge);

    if (this.roundXCoordinates) {
        transX1 = Math.round(transX1);
        transXLeft = Math.round(transXLeft);
        transXRight = Math.round(transXRight);
    }

    RectangleEdge rangeEdge = plot.getRangeAxisEdge();
    
    // create polygons
    PolygonPair polygons = createPolygons(current, previous, next,
                                         stackCurrent, stackPrevious, stackNext,
                                         stackLeft, stackRight,
                                         adjStackLeft, adjStackRight,
                                         transX1, transXLeft, transXRight,
                                         rangeAxis, dataArea, rangeEdge, orientation);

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

private DataPoint getDataPoint(XYDataset dataset, int series, int item) {
    double x = dataset.getXValue(series, item);
    double y = dataset.getYValue(series, item);
    if (Double.isNaN(y)) {
        y = 0.0;
    }
    return new DataPoint(x, y);
}

private static class DataPoint {
    final double x;
    final double y;
    
    DataPoint(double x, double y) {
        this.x = x;
        this.y = y;
    }
}

private static class PolygonPair {
    final GeneralPath left;
    final GeneralPath right;
    final float transY1;
    
    PolygonPair(GeneralPath left, GeneralPath right, float transY1) {
        this.left = left;
        this.right = right;
        this.transY1 = transY1;
    }
}

private PolygonPair createPolygons(DataPoint current, DataPoint previous, DataPoint next,
                                  double[] stackCurrent, double[] stackPrevious, double[] stackNext,
                                  double[] stackLeft, double[] stackRight,
                                  double[] adjStackLeft, double[] adjStackRight,
                                  float transX1, float transXLeft, float transXRight,
                                  ValueAxis rangeAxis, Rectangle2D dataArea, 
                                  RectangleEdge rangeEdge, PlotOrientation orientation) {
    
    float transY1;
    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();
    
    if (current.y >= 0.0) {  // handle positive value
        return createPositiveValuePolygons(current, previous, next,
                                          stackCurrent, stackPrevious, stackNext,
                                          stackLeft, stackRight,
                                          adjStackLeft, adjStackRight,
                                          transX1, transXLeft, transXRight,
                                          rangeAxis, dataArea, rangeEdge, orientation);
    } else {  // handle negative value
        return createNegativeValuePolygons(current, previous, next,
                                          stackCurrent, stackPrevious, stackNext,
                                          stackLeft, stackRight,
                                          adjStackLeft, adjStackRight,
                                          transX1, transXLeft, transXRight,
                                          rangeAxis, dataArea, rangeEdge, orientation);
    }
}

private PolygonPair createPositiveValuePolygons(DataPoint current, DataPoint previous, DataPoint next,
                                                double[] stackCurrent, double[] stackPrevious, double[] stackNext,
                                                double[] stackLeft, double[] stackRight,
                                                double[] adjStackLeft, double[] adjStackRight,
                                                float transX1, float transXLeft, float transXRight,
                                                ValueAxis rangeAxis, Rectangle2D dataArea, 
                                                RectangleEdge rangeEdge, PlotOrientation orientation) {
    
    float transY1 = (float) rangeAxis.valueToJava2D(current.y + stackCurrent[1], dataArea, rangeEdge);
    float transStack1 = (float) rangeAxis.valueToJava2D(stackCurrent[1], dataArea, rangeEdge);
    float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[1], dataArea, rangeEdge);
    
    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();
    
    // LEFT POLYGON
    if (previous.y >= 0.0) {
        double yleft = (previous.y + current.y) / 2.0 + stackLeft[1];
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

    float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[1], dataArea, rangeEdge);
    // RIGHT POLYGON
    if (next.y >= 0.0) {
        double yright = (current.y + next.y) / 2.0 + stackRight[1];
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
    
    return new PolygonPair(left, right, transY1);
}

private PolygonPair createNegativeValuePolygons(DataPoint current, DataPoint previous, DataPoint next,
                                                double[] stackCurrent, double[] stackPrevious, double[] stackNext,
                                                double[] stackLeft, double[] stackRight,
                                                double[] adjStackLeft, double[] adjStackRight,
                                                float transX1, float transXLeft, float transXRight,
                                                ValueAxis rangeAxis, Rectangle2D dataArea, 
                                                RectangleEdge rangeEdge, PlotOrientation orientation) {
    
    float transY1 = (float) rangeAxis.valueToJava2D(current.y + stackCurrent[0], dataArea, rangeEdge);
    float transStack1 = (float) rangeAxis.valueToJava2D(stackCurrent[0], dataArea, rangeEdge);
    float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[0], dataArea, rangeEdge);
    
    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();
    
    // LEFT POLYGON
    if (previous.y >= 0.0) {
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
        double yleft = (previous.y + current.y) / 2.0 + stackLeft[0];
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
    
    float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[0], dataArea, rangeEdge);

    // RIGHT POLYGON
    if (next.y >= 0.0) {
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
        double yright = (current.y + next.y) / 2.0 + stackRight[0];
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
    
    return new PolygonPair(left, right, transY1);
}