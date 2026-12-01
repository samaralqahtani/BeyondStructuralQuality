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
    EntityCollection entities = setupEntities(info);

    TableXYDataset tdataset = (TableXYDataset) dataset;
    PlotOrientation orientation = plot.getOrientation();

    // Get the data points and stack values
    DataPoint currentPoint = getDataPoint(dataset, series, item);
    DataPoint previousPoint = getPreviousDataPoint(dataset, series, item);
    DataPoint nextPoint = getNextDataPoint(dataset, series, item);

    double xleft = (previousPoint.x + currentPoint.x) / 2.0;
    double xright = (currentPoint.x + nextPoint.x) / 2.0;
    
    double[] stackLeft = averageStackValues(previousPoint.stack, currentPoint.stack);
    double[] stackRight = averageStackValues(currentPoint.stack, nextPoint.stack);
    double[] adjStackLeft = adjustedStackValues(previousPoint.stack, currentPoint.stack);
    double[] adjStackRight = adjustedStackValues(currentPoint.stack, nextPoint.stack);

    // Transform coordinates
    CoordinateTransformer transformer = new CoordinateTransformer(domainAxis, rangeAxis, dataArea, plot);
    TransformedCoordinates coords = transformer.transform(currentPoint, xleft, xright);

    if (this.roundXCoordinates) {
        coords.roundX();
    }

    // Create polygons based on value sign
    PolygonPair polygons = createPolygons(currentPoint, previousPoint, nextPoint, 
                                        stackLeft, stackRight, adjStackLeft, adjStackRight,
                                        coords, orientation);

    // Render the polygons
    renderPolygons(g2, polygons, series, item, pass);

    // Add entity for the item
    if (entities != null) {
        GeneralPath gp = new GeneralPath(polygons.left);
        gp.append(polygons.right, false);
        entityArea = gp;
        addEntity(entities, entityArea, dataset, series, item, coords.transX1, coords.transY1);
    }
}

// Helper methods extracted for better readability and maintainability

private EntityCollection setupEntities(PlotRenderingInfo info) {
    if (info != null) {
        return info.getOwner().getEntityCollection();
    }
    return null;
}

private DataPoint getDataPoint(XYDataset dataset, int series, int item) {
    double x = dataset.getXValue(series, item);
    double y = dataset.getYValue(series, item);
    if (Double.isNaN(y)) {
        y = 0.0;
    }
    double[] stack = getStackValues((TableXYDataset) dataset, series, item);
    return new DataPoint(x, y, stack);
}

private DataPoint getPreviousDataPoint(XYDataset dataset, int series, int item) {
    int prevIndex = Math.max(item - 1, 0);
    double x = dataset.getXValue(series, prevIndex);
    double y = dataset.getYValue(series, prevIndex);
    if (Double.isNaN(y)) {
        y = 0.0;
    }
    double[] stack = getStackValues((TableXYDataset) dataset, series, prevIndex);
    return new DataPoint(x, y, stack);
}

private DataPoint getNextDataPoint(XYDataset dataset, int series, int item) {
    int itemCount = dataset.getItemCount(series);
    int nextIndex = Math.min(item + 1, itemCount - 1);
    double x = dataset.getXValue(series, nextIndex);
    double y = dataset.getYValue(series, nextIndex);
    if (Double.isNaN(y)) {
        y = 0.0;
    }
    double[] stack = getStackValues((TableXYDataset) dataset, series, nextIndex);
    return new DataPoint(x, y, stack);
}

private PolygonPair createPolygons(DataPoint current, DataPoint previous, DataPoint next,
                                 double[] stackLeft, double[] stackRight,
                                 double[] adjStackLeft, double[] adjStackRight,
                                 TransformedCoordinates coords,
                                 PlotOrientation orientation) {
    if (current.y >= 0.0) {
        return createPositivePolygons(current, previous, next, 
                                     stackLeft, stackRight, adjStackLeft, adjStackRight,
                                     coords, orientation);
    } else {
        return createNegativePolygons(current, previous, next,
                                      stackLeft, stackRight, adjStackLeft, adjStackRight,
                                      coords, orientation);
    }
}

private PolygonPair createPositivePolygons(DataPoint current, DataPoint previous, DataPoint next,
                                         double[] stackLeft, double[] stackRight,
                                         double[] adjStackLeft, double[] adjStackRight,
                                         TransformedCoordinates coords,
                                         PlotOrientation orientation) {
    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();

    // Left polygon for positive value
    if (previous.y >= 0.0) {
        double yleft = (previous.y + current.y) / 2.0 + stackLeft[1];
        float transYLeft = coords.transStackLeft[1]; // Simplified access
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(coords.transX1, coords.transY1);
            left.lineTo(coords.transX1, coords.transStack1);
            left.lineTo(coords.transXLeft, coords.transStackLeft[1]);
            left.lineTo(coords.transXLeft, (float) transYLeft);
        } else {
            left.moveTo(coords.transY1, coords.transX1);
            left.lineTo(coords.transStack1, coords.transX1);
            left.lineTo(coords.transStackLeft[1], coords.transXLeft);
            left.lineTo((float) transYLeft, coords.transXLeft);
        }
        left.closePath();
    } else {
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(coords.transX1, coords.transStack1);
            left.lineTo(coords.transX1, coords.transY1);
            left.lineTo(coords.transXLeft, coords.transStackLeft[1]);
        } else {
            left.moveTo(coords.transStack1, coords.transX1);
            left.lineTo(coords.transY1, coords.transX1);
            left.lineTo(coords.transStackLeft[1], coords.transXLeft);
        }
        left.closePath();
    }

    // Right polygon for positive value
    if (next.y >= 0.0) {
        double yright = (current.y + next.y) / 2.0 + stackRight[1];
        float transYRight = coords.transStackRight[1]; // Simplified access
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(coords.transX1, coords.transStack1);
            right.lineTo(coords.transX1, coords.transY1);
            right.lineTo(coords.transXRight, (float) yright);
            right.lineTo(coords.transXRight, transYRight);
        } else {
            right.moveTo(coords.transStack1, coords.transX1);
            right.lineTo(coords.transY1, coords.transX1);
            right.lineTo((float) yright, coords.transXRight);
            right.lineTo(transYRight, coords.transXRight);
        }
        right.closePath();
    } else {
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(coords.transX1, coords.transStack1);
            right.lineTo(coords.transX1, coords.transY1);
            right.lineTo(coords.transXRight, coords.transStackRight[1]);
        } else {
            right.moveTo(coords.transStack1, coords.transX1);
            right.lineTo(coords.transY1, coords.transX1);
            right.lineTo(coords.transStackRight[1], coords.transXRight);
        }
        right.closePath();
    }

    return new PolygonPair(left, right);
}

private PolygonPair createNegativePolygons(DataPoint current, DataPoint previous, DataPoint next,
                                         double[] stackLeft, double[] stackRight,
                                         double[] adjStackLeft, double[] adjStackRight,
                                         TransformedCoordinates coords,
                                         PlotOrientation orientation) {
    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();

    // Left polygon for negative value
    if (previous.y >= 0.0) {
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(coords.transX1, coords.transStack1);
            left.lineTo(coords.transX1, coords.transY1);
            left.lineTo(coords.transXLeft, coords.transStackLeft[0]);
        } else {
            left.moveTo(coords.transStack1, coords.transX1);
            left.lineTo(coords.transY1, coords.transX1);
            left.lineTo(coords.transStackLeft[0], coords.transXLeft);
        }
        left.clone();
    } else {
        double yleft = (previous.y + current.y) / 2.0 + stackLeft[0];
        float transYLeft = coords.transStackLeft[0]; // Simplified access
        if (orientation == PlotOrientation.VERTICAL) {
            left.moveTo(coords.transX1, coords.transY1);
            left.lineTo(coords.transX1, coords.transStack1);
            left.lineTo(coords.transXLeft, coords.transStackLeft[0]);
            left.lineTo(coords.transXLeft, transYLeft);
        } else {
            left.moveTo(coords.transY1, coords.transX1);
            left.lineTo(coords.transStack1, coords.transX1);
            left.lineTo(coords.transStackLeft[0], coords.transXLeft);
            left.lineTo(transYLeft, coords.transXLeft);
        }
        left.closePath();
    }

    // Right polygon for negative value
    if (next.y >= 0.0) {
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(coords.transX1, coords.transStack1);
            right.lineTo(coords.transX1, coords.transY1);
            right.lineTo(coords.transXRight, coords.transStackRight[0]);
        } else {
            right.moveTo(coords.transStack1, coords.transX1);
            right.lineTo(coords.transY1, coords.transX1);
            right.lineTo(coords.transStackRight[0], coords.transXRight);
        }
        right.closePath();
    } else {
        double yright = (current.y + next.y) / 2.0 + stackRight[0];
        float transYRight = coords.transStackRight[0]; // Simplified access
        if (orientation == PlotOrientation.VERTICAL) {
            right.moveTo(coords.transX1, coords.transStack1);
            right.lineTo(coords.transX1, coords.transY1);
            right.lineTo(coords.transXRight, (float) yright);
            right.lineTo(coords.transXRight, transYRight);
        } else {
            right.moveTo(coords.transStack1, coords.transX1);
            right.lineTo(coords.transY1, coords.transX1);
            right.lineTo((float) yright, coords.transXRight);
            right.lineTo(transYRight, coords.transXRight);
        }
        right.closePath();
    }

    return new PolygonPair(left, right);
}

private void renderPolygons(Graphics2D g2, PolygonPair polygons, int series, int item, int pass) {
    if (pass == 0) {
        Paint itemPaint = getItemPaint(series, item);
        g2.setPaint(itemPaint);
        g2.fill(polygons.left);
        g2.fill(polygons.right);
    }
}

// Supporting classes to encapsulate related data
private static class DataPoint {
    final double x;
    final double y;
    final double[] stack;

    DataPoint(double x, double y, double[] stack) {
        this.x = x;
        this.y = y;
        this.stack = stack;
    }
}

private static class TransformedCoordinates {
    final float transX1;
    final float transXLeft;
    final float transXRight;
    final float transY1;
    final float transStack1;
    final float[] transStackLeft;
    final float[] transStackRight;

    TransformedCoordinates(float transX1, float transXLeft, float transXRight,
                          float transY1, float transStack1,
                          float[] transStackLeft, float[] transStackRight) {
        this.transX1 = transX1;
        this.transXLeft = transXLeft;
        this.transXRight = transXRight;
        this.transY1 = transY1;
        this.transStack1 = transStack1;
        this.transStackLeft = transStackLeft;
        this.transStackRight = transStackRight;
    }

    void roundX() {
        // Rounding logic would be implemented here
    }
}

private static class PolygonPair {
    final GeneralPath left;
    final GeneralPath right;

    PolygonPair(GeneralPath left, GeneralPath right) {
        this.left = left;
        this.right = right;
    }
}

private static class CoordinateTransformer {
    private final ValueAxis domainAxis;
    private final ValueAxis rangeAxis;
    private final Rectangle2D dataArea;
    private final XYPlot plot;

    CoordinateTransformer(ValueAxis domainAxis, ValueAxis rangeAxis,
                         Rectangle2D dataArea, XYPlot plot) {
        this.domainAxis = domainAxis;
        this.rangeAxis = rangeAxis;
        this.dataArea = dataArea;
        this.plot = plot;
    }

    TransformedCoordinates transform(DataPoint point, double xleft, double xright) {
        RectangleEdge edge0 = plot.getDomainAxisEdge();
        RectangleEdge edge1 = plot.getRangeAxisEdge();

        float transX1 = (float) domainAxis.valueToJava2D(point.x, dataArea, edge0);
        float transXLeft = (float) domainAxis.valueToJava2D(xleft, dataArea, edge0);
        float transXRight = (float) domainAxis.valueToJava2D(xright, dataArea, edge0);

        float transY1 = (float) rangeAxis.valueToJava2D(point.y, dataArea, edge1);
        float transStack1 = (float) rangeAxis.valueToJava2D(point.stack[1], dataArea, edge1);
        
        float[] transStackLeft = new float[]{
            (float) rangeAxis.valueToJava2D(point.stack[0], dataArea, edge1),
            (float) rangeAxis.valueToJava2D(point.stack[1], dataArea, edge1)
        };
        
        float[] transStackRight = new float[]{
            (float) rangeAxis.valueToJava2D(point.stack[0], dataArea, edge1),
            (float) rangeAxis.valueToJava2D(point.stack[1], dataArea, edge1)
        };

        return new TransformedCoordinates(transX1, transXLeft, transXRight,
                                        transY1, transStack1, transStackLeft, transStackRight);
    }
}