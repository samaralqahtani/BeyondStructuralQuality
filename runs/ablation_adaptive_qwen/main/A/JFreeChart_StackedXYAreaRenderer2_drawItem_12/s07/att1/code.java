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

    // Setup for collecting optional entity info...
    Shape entityArea = null;
    EntityCollection entities = null;
    if (info != null) {
        entities = info.getOwner().getEntityCollection();
    }

    TableXYDataset tdataset = (TableXYDataset) dataset;
    PlotOrientation orientation = plot.getOrientation();

    // Get the data point...
    DataPoint point = getDataPoint(dataset, series, item, tdataset);
    DataPoint prevPoint = getPreviousDataPoint(dataset, series, item, tdataset);
    DataPoint nextPoint = getNextDataPoint(dataset, series, item, tdataset);

    // Calculate hot spots for area
    HotSpotPoints hotSpots = calculateHotSpots(point, prevPoint, nextPoint);

    // Transform coordinates
    TransformedCoordinates coords = transformCoordinates(domainAxis, rangeAxis, dataArea, plot, 
                                                         point, hotSpots, orientation);

    // Create polygons based on value sign
    PolygonPair polygons = createPolygons(coords, point, prevPoint, nextPoint, 
                                         hotSpots, orientation);

    // Render the polygons
    renderPolygons(g2, polygons, series, item, pass);

    // Add entity for the item
    if (entities != null) {
        GeneralPath gp = new GeneralPath(polygons.left);
        gp.append(polygons.right, false);
        entityArea = gp;
        addEntity(entities, entityArea, dataset, series, item,
                  coords.transX1, coords.transY1);
    }
}

// Helper classes to encapsulate related data
private static class DataPoint {
    final double x, y;
    final double[] stackValues;
    
    DataPoint(double x, double y, double[] stackValues) {
        this.x = x;
        this.y = Double.isNaN(y) ? 0.0 : y;
        this.stackValues = stackValues;
    }
}

private static class HotSpotPoints {
    final double xLeft, xRight;
    final double[] stackLeft, stackRight;
    final double[] adjStackLeft, adjStackRight;
    
    HotSpotPoints(double xLeft, double xRight, double[] stackLeft, 
                  double[] stackRight, double[] adjStackLeft, double[] adjStackRight) {
        this.xLeft = xLeft;
        this.xRight = xRight;
        this.stackLeft = stackLeft;
        this.stackRight = stackRight;
        this.adjStackLeft = adjStackLeft;
        this.adjStackRight = adjStackRight;
    }
}

private static class TransformedCoordinates {
    final float transX1, transXLeft, transXRight, transY1;
    final float transStack1, transStackLeft, transStackRight;
    
    TransformedCoordinates(float transX1, float transXLeft, float transXRight, 
                          float transY1, float transStack1, float transStackLeft, 
                          float transStackRight) {
        this.transX1 = transX1;
        this.transXLeft = transXLeft;
        this.transXRight = transXRight;
        this.transY1 = transY1;
        this.transStack1 = transStack1;
        this.transStackLeft = transStackLeft;
        this.transStackRight = transStackRight;
    }
}

private static class PolygonPair {
    final GeneralPath left, right;
    
    PolygonPair(GeneralPath left, GeneralPath right) {
        this.left = left;
        this.right = right;
    }
}

// Helper methods
private DataPoint getDataPoint(XYDataset dataset, int series, int item, TableXYDataset tdataset) {
    double x1 = dataset.getXValue(series, item);
    double y1 = dataset.getYValue(series, item);
    double[] stack1 = getStackValues(tdataset, series, item);
    return new DataPoint(x1, y1, stack1);
}

private DataPoint getPreviousDataPoint(XYDataset dataset, int series, int item, TableXYDataset tdataset) {
    int prevIndex = Math.max(item - 1, 0);
    double x0 = dataset.getXValue(series, prevIndex);
    double y0 = dataset.getYValue(series, prevIndex);
    double[] stack0 = getStackValues(tdataset, series, prevIndex);
    return new DataPoint(x0, y0, stack0);
}

private DataPoint getNextDataPoint(XYDataset dataset, int series, int item, TableXYDataset tdataset) {
    int itemCount = dataset.getItemCount(series);
    int nextIndex = Math.min(item + 1, itemCount - 1);
    double x2 = dataset.getXValue(series, nextIndex);
    double y2 = dataset.getYValue(series, nextIndex);
    double[] stack2 = getStackValues(tdataset, series, nextIndex);
    return new DataPoint(x2, y2, stack2);
}

private HotSpotPoints calculateHotSpots(DataPoint point, DataPoint prevPoint, DataPoint nextPoint) {
    double xleft = (prevPoint.x + point.x) / 2.0;
    double xright = (point.x + nextPoint.x) / 2.0;
    double[] stackLeft = averageStackValues(prevPoint.stackValues, point.stackValues);
    double[] stackRight = averageStackValues(point.stackValues, nextPoint.stackValues);
    double[] adjStackLeft = adjustedStackValues(prevPoint.stackValues, point.stackValues);
    double[] adjStackRight = adjustedStackValues(point.stackValues, nextPoint.stackValues);
    
    return new HotSpotPoints(xleft, xright, stackLeft, stackRight, adjStackLeft, adjStackRight);
}

private TransformedCoordinates transformCoordinates(ValueAxis domainAxis, ValueAxis rangeAxis,
                                                   Rectangle2D dataArea, XYPlot plot,
                                                   DataPoint point, HotSpotPoints hotSpots,
                                                   PlotOrientation orientation) {
    RectangleEdge edge0 = plot.getDomainAxisEdge();
    float transX1 = (float) domainAxis.valueToJava2D(point.x, dataArea, edge0);
    float transXLeft = (float) domainAxis.valueToJava2D(hotSpots.xLeft, dataArea, edge0);
    float transXRight = (float) domainAxis.valueToJava2D(hotSpots.xRight, dataArea, edge0);

    if (this.roundXCoordinates) {
        transX1 = Math.round(transX1);
        transXLeft = Math.round(transXLeft);
        transXRight = Math.round(transXRight);
    }

    RectangleEdge edge1 = plot.getRangeAxisEdge();
    float transY1;
    float transStack1;
    float transStackLeft;
    float transStackRight;

    if (point.y >= 0.0) {
        transY1 = (float) rangeAxis.valueToJava2D(point.y + point.stackValues[1], dataArea, edge1);
        transStack1 = (float) rangeAxis.valueToJava2D(point.stackValues[1], dataArea, edge1);
        transStackLeft = (float) rangeAxis.valueToJava2D(hotSpots.adjStackLeft[1], dataArea, edge1);
        transStackRight = (float) rangeAxis.valueToJava2D(hotSpots.adjStackRight[1], dataArea, edge1);
    } else {
        transY1 = (float) rangeAxis.valueToJava2D(point.y + point.stackValues[0], dataArea, edge1);
        transStack1 = (float) rangeAxis.valueToJava2D(point.stackValues[0], dataArea, edge1);
        transStackLeft = (float) rangeAxis.valueToJava2D(hotSpots.adjStackLeft[0], dataArea, edge1);
        transStackRight = (float) rangeAxis.valueToJava2D(hotSpots.adjStackRight[0], dataArea, edge1);
    }

    return new TransformedCoordinates(transX1, transXLeft, transXRight, 
                                    transY1, transStack1, transStackLeft, transStackRight);
}

private PolygonPair createPolygons(TransformedCoordinates coords, DataPoint point,
                                  DataPoint prevPoint, DataPoint nextPoint,
                                  HotSpotPoints hotSpots, PlotOrientation orientation) {
    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();

    if (point.y >= 0.0) {
        createPositiveValuePolygons(left, right, coords, point, prevPoint, nextPoint, 
                                   hotSpots, orientation);
    } else {
        createNegativeValuePolygons(left, right, coords, point, prevPoint, nextPoint, 
                                   hotSpots, orientation);
    }

    return new PolygonPair(left, right);
}

private void createPositiveValuePolygons(GeneralPath left, GeneralPath right,
                                        TransformedCoordinates coords, DataPoint point,
                                        DataPoint prevPoint, DataPoint nextPoint,
                                        HotSpotPoints hotSpots, PlotOrientation orientation) {
    // LEFT POLYGON
    if (prevPoint.y >= 0.0) {
        double yleft = (prevPoint.y + point.y) / 2.0 + hotSpots.stackLeft[1];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge1);
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(coords.transX1, coords.transY1);
            left.lineTo(coords.transX1, coords.transStack1);
            left.lineTo(coords.transXLeft, coords.transStackLeft);
            left.lineTo(coords.transXLeft, transYLeft);
        } else {
            left.moveTo(coords.transY1, coords.transX1);
            left.lineTo(coords.transStack1, coords.transX1);
            left.lineTo(coords.transStackLeft, coords.transXLeft);
            left.lineTo(transYLeft, coords.transXLeft);
        }
        left.closePath();
    } else {
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(coords.transX1, coords.transStack1);
            left.lineTo(coords.transX1, coords.transY1);
            left.lineTo(coords.transXLeft, coords.transStackLeft);
        } else {
            left.moveTo(coords.transStack1, coords.transX1);
            left.lineTo(coords.transY1, coords.transX1);
            left.lineTo(coords.transStackLeft, coords.transXLeft);
        }
        left.closePath();
    }

    // RIGHT POLYGON
    if (nextPoint.y >= 0.0) {
        double yright = (point.y + nextPoint.y) / 2.0 + hotSpots.stackRight[1];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge1);
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(coords.transX1, coords.transStack1);
            right.lineTo(coords.transX1, coords.transY1);
            right.lineTo(coords.transXRight, transYRight);
            right.lineTo(coords.transXRight, coords.transStackRight);
        } else {
            right.moveTo(coords.transStack1, coords.transX1);
            right.lineTo(coords.transY1, coords.transX1);
            right.lineTo(transYRight, coords.transXRight);
            right.lineTo(coords.transStackRight, coords.transXRight);
        }
        right.closePath();
    } else {
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(coords.transX1, coords.transStack1);
            right.lineTo(coords.transX1, coords.transY1);
            right.lineTo(coords.transXRight, coords.transStackRight);
        } else {
            right.moveTo(coords.transStack1, coords.transX1);
            right.lineTo(coords.transY1, coords.transX1);
            right.lineTo(coords.transStackRight, coords.transXRight);
        }
        right.closePath();
    }
}

private void createNegativeValuePolygons(GeneralPath left, GeneralPath right,
                                       TransformedCoordinates coords, DataPoint point,
                                       DataPoint prevPoint, DataPoint nextPoint,
                                       HotSpotPoints hotSpots, PlotOrientation orientation) {
    // LEFT POLYGON
    if (prevPoint.y >= 0.0) {
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(coords.transX1, coords.transStack1);
            left.lineTo(coords.transX1, coords.transY1);
            left.lineTo(coords.transXLeft, coords.transStackLeft);
        } else {
            left.moveTo(coords.transStack1, coords.transX1);
            left.lineTo(coords.transY1, coords.transX1);
            left.lineTo(coords.transStackLeft, coords.transXLeft);
        }
        left.clone();
    } else {
        double yleft = (prevPoint.y + point.y) / 2.0 + hotSpots.stackLeft[0];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge1);
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(coords.transX1, coords.transY1);
            left.lineTo(coords.transX1, coords.transStack1);
            left.lineTo(coords.transXLeft, coords.transStackLeft);
            left.lineTo(coords.transXLeft, transYLeft);
        } else {
            left.moveTo(coords.transY1, coords.transX1);
            left.lineTo(coords.transStack1, coords.transX1);
            left.lineTo(coords.transStackLeft, coords.transXLeft);
            left.lineTo(transYLeft, coords.transXLeft);
        }
        left.closePath();
    }

    // RIGHT POLYGON
    if (nextPoint.y >= 0.0) {
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(coords.transX1, coords.transStack1);
            right.lineTo(coords.transX1, coords.transY1);
            right.lineTo(coords.transXRight, coords.transStackRight);
        } else {
            right.moveTo(coords.transStack1, coords.transX1);
            right.lineTo(coords.transY1, coords.transX1);
            right.lineTo(coords.transStackRight, coords.transXRight);
        }
        right.closePath();
    } else {
        double yright = (point.y + nextPoint.y) / 2.0 + hotSpots.stackRight[0];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge1);
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(coords.transX1, coords.transStack1);
            right.lineTo(coords.transX1, coords.transY1);
            right.lineTo(coords.transXRight, transYRight);
            right.lineTo(coords.transXRight, coords.transStackRight);
        } else {
            right.moveTo(coords.transStack1, coords.transX1);
            right.lineTo(coords.transY1, coords.transX1);
            right.lineTo(transYRight, coords.transXRight);
            right.lineTo(coords.transStackRight, coords.transXRight);
        }
        right.closePath();
    }
}

private void renderPolygons(Graphics2D g2, PolygonPair polygons, int series, int item, int pass) {
    Paint itemPaint = getItemPaint(series, item);
    if (pass == 0) {
        g2.setPaint(itemPaint);
        g2.fill(polygons.left);
        g2.fill(polygons.right);
    }
}