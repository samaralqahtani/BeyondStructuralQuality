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

    double[] stack1 = getStackValues(tdataset, series, item);
    double[] stack0 = getStackValues(tdataset, series, Math.max(item - 1, 0));
    double[] stack2 = getStackValues(tdataset, series, Math.min(item + 1, 
                                   dataset.getItemCount(series) - 1));

    // calculate averages and adjustments
    double xleft = (previous.x + current.x) / 2.0;
    double xright = (current.x + next.x) / 2.0;
    double[] stackLeft = averageStackValues(stack0, stack1);
    double[] stackRight = averageStackValues(stack1, stack2);
    double[] adjStackLeft = adjustedStackValues(stack0, stack1);
    double[] adjStackRight = adjustedStackValues(stack1, stack2);

    // transform coordinates
    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    float transX1 = (float) domainAxis.valueToJava2D(current.x, dataArea, domainEdge);
    float transXLeft = (float) domainAxis.valueToJava2D(xleft, dataArea, domainEdge);
    float transXRight = (float) domainAxis.valueToJava2D(xright, dataArea, domainEdge);

    if (this.roundXCoordinates) {
        transX1 = Math.round(transX1);
        transXLeft = Math.round(transXLeft);
        transXRight = Math.round(transXRight);
    }

    RectangleEdge rangeEdge = plot.getRangeAxisEdge();
    float transY1;
    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();

    if (current.y >= 0.0) {
        drawPositiveValue(g2, dataArea, plot, domainAxis, rangeAxis, 
                          current, previous, next, 
                          transX1, transXLeft, transXRight,
                          stack1, stack0, stack2, stackLeft, stackRight, 
                          adjStackLeft, adjStackRight,
                          left, right, orientation, rangeEdge);
    } else {
        drawNegativeValue(g2, dataArea, plot, domainAxis, rangeAxis,
                          current, previous, next,
                          transX1, transXLeft, transXRight,
                          stack1, stack0, stack2, stackLeft, stackRight,
                          adjStackLeft, adjStackRight,
                          left, right, orientation, rangeEdge);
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
        addEntity(entities, entityArea, dataset, series, item, transX1, transY1);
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

private void drawPositiveValue(Graphics2D g2, Rectangle2D dataArea, XYPlot plot,
                                ValueAxis domainAxis, ValueAxis rangeAxis,
                                DataPoint current, DataPoint previous, DataPoint next,
                                float transX1, float transXLeft, float transXRight,
                                double[] stack1, double[] stack0, double[] stack2,
                                double[] stackLeft, double[] stackRight,
                                double[] adjStackLeft, double[] adjStackRight,
                                GeneralPath left, GeneralPath right,
                                PlotOrientation orientation, RectangleEdge rangeEdge) {
    
    float transY1 = (float) rangeAxis.valueToJava2D(current.y + stack1[1], dataArea, rangeEdge);
    float transStack1 = (float) rangeAxis.valueToJava2D(stack1[1], dataArea, rangeEdge);
    float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[1], dataArea, rangeEdge);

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
}

private void drawNegativeValue(Graphics2D g2, Rectangle2D dataArea, XYPlot plot,
                               ValueAxis domainAxis, ValueAxis rangeAxis,
                               DataPoint current, DataPoint previous, DataPoint next,
                               float transX1, float transXLeft, float transXRight,
                               double[] stack1, double[] stack0, double[] stack2,
                               double[] stackLeft, double[] stackRight,
                               double[] adjStackLeft, double[] adjStackRight,
                               GeneralPath left, GeneralPath right,
                               PlotOrientation orientation, RectangleEdge rangeEdge) {
    
    float transY1 = (float) rangeAxis.valueToJava2D(current.y + stack1[0], dataArea, rangeEdge);
    float transStack1 = (float) rangeAxis.valueToJava2D(stack1[0], dataArea, rangeEdge);
    float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[0], dataArea, rangeEdge);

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
}

private static class DataPoint {
    final double x;
    final double y;
    
    DataPoint(double x, double y) {
        this.x = x;
        this.y = y;
    }
}