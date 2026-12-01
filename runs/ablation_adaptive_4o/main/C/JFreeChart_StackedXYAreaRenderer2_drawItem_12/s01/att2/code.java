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

    // Setup for collecting optional entity info
    EntityCollection entities = (info != null) ? info.getOwner().getEntityCollection() : null;

    TableXYDataset tdataset = (TableXYDataset) dataset;
    PlotOrientation orientation = plot.getOrientation();

    // Get the data point and stack values
    double x1 = dataset.getXValue(series, item);
    double y1 = sanitizeValue(dataset.getYValue(series, item));
    double[] stack1 = getStackValues(tdataset, series, item);

    // Get previous and next points
    double x0 = dataset.getXValue(series, Math.max(item - 1, 0));
    double y0 = sanitizeValue(dataset.getYValue(series, Math.max(item - 1, 0)));
    double[] stack0 = getStackValues(tdataset, series, Math.max(item - 1, 0));

    int itemCount = dataset.getItemCount(series);
    double x2 = dataset.getXValue(series, Math.min(item + 1, itemCount - 1));
    double y2 = sanitizeValue(dataset.getYValue(series, Math.min(item + 1, itemCount - 1)));
    double[] stack2 = getStackValues(tdataset, series, Math.min(item + 1, itemCount - 1));

    // Calculate intermediate values
    double xleft = (x0 + x1) / 2.0;
    double xright = (x1 + x2) / 2.0;
    double[] stackLeft = averageStackValues(stack0, stack1);
    double[] stackRight = averageStackValues(stack1, stack2);
    double[] adjStackLeft = adjustedStackValues(stack0, stack1);
    double[] adjStackRight = adjustedStackValues(stack1, stack2);

    // Transform coordinates
    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    float transX1 = transformCoordinate(domainAxis, x1, dataArea, domainEdge);
    float transXLeft = transformCoordinate(domainAxis, xleft, dataArea, domainEdge);
    float transXRight = transformCoordinate(domainAxis, xright, dataArea, domainEdge);

    if (this.roundXCoordinates) {
        transX1 = Math.round(transX1);
        transXLeft = Math.round(transXLeft);
        transXRight = Math.round(transXRight);
    }

    // Draw polygons for positive and negative values
    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();
    if (y1 >= 0.0) {
        drawPositivePolygons(g2, rangeAxis, dataArea, orientation, x1, y1, stack1, stackLeft, stackRight, adjStackLeft, adjStackRight, xleft, xright, y0, y2, stack0, stack2, left, right, transX1, transXLeft, transXRight, pass, series, item, entities, dataset, plot);
    } else {
        drawNegativePolygons(g2, rangeAxis, dataArea, orientation, x1, y1, stack1, stackLeft, stackRight, adjStackLeft, adjStackRight, xleft, xright, y0, y2, stack0, stack2, left, right, transX1, transXLeft, transXRight, pass, series, item, entities, dataset, plot);
    }
}

private double sanitizeValue(double value) {
    return Double.isNaN(value) ? 0.0 : value;
}

private float transformCoordinate(ValueAxis axis, double value, Rectangle2D dataArea, RectangleEdge edge) {
    return (float) axis.valueToJava2D(value, dataArea, edge);
}

private void drawPositivePolygons(Graphics2D g2, ValueAxis rangeAxis, Rectangle2D dataArea, PlotOrientation orientation,
                                  double x1, double y1, double[] stack1, double[] stackLeft, double[] stackRight,
                                  double[] adjStackLeft, double[] adjStackRight, double xleft, double xright,
                                  double y0, double y2, double[] stack0, double[] stack2, GeneralPath left,
                                  GeneralPath right, float transX1, float transXLeft, float transXRight, int pass,
                                  int series, int item, EntityCollection entities, XYDataset dataset, XYPlot plot) {

    RectangleEdge rangeEdge = plot.getRangeAxisEdge();
    float transY1 = transformCoordinate(rangeAxis, y1 + stack1[1], dataArea, rangeEdge);
    float transStack1 = transformCoordinate(rangeAxis, stack1[1], dataArea, rangeEdge);
    float transStackLeft = transformCoordinate(rangeAxis, adjStackLeft[1], dataArea, rangeEdge);
    float transStackRight = transformCoordinate(rangeAxis, adjStackRight[1], dataArea, rangeEdge);

    drawPolygon(orientation, left, transX1, transY1, transStack1, transXLeft, transStackLeft, y0 >= 0.0, stackLeft[1], rangeAxis, dataArea, rangeEdge, xleft, y0);
    drawPolygon(orientation, right, transX1, transY1, transStack1, transXRight, transStackRight, y2 >= 0.0, stackRight[1], rangeAxis, dataArea, rangeEdge, xright, y2);

    fillAndAddEntity(g2, pass, left, right, series, item, entities, dataset, transX1, transY1);
}

private void drawNegativePolygons(Graphics2D g2, ValueAxis rangeAxis, Rectangle2D dataArea, PlotOrientation orientation,
                                  double x1, double y1, double[] stack1, double[] stackLeft, double[] stackRight,
                                  double[] adjStackLeft, double[] adjStackRight, double xleft, double xright,
                                  double y0, double y2, double[] stack0, double[] stack2, GeneralPath left,
                                  GeneralPath right, float transX1, float transXLeft, float transXRight, int pass,
                                  int series, int item, EntityCollection entities, XYDataset dataset, XYPlot plot) {

    RectangleEdge rangeEdge = plot.getRangeAxisEdge();
    float transY1 = transformCoordinate(rangeAxis, y1 + stack1[0], dataArea, rangeEdge);
    float transStack1 = transformCoordinate(rangeAxis, stack1[0], dataArea, rangeEdge);
    float transStackLeft = transformCoordinate(rangeAxis, adjStackLeft[0], dataArea, rangeEdge);
    float transStackRight = transformCoordinate(rangeAxis, adjStackRight[0], dataArea, rangeEdge);

    drawPolygon(orientation, left, transX1, transY1, transStack1, transXLeft, transStackLeft, y0 < 0.0, stackLeft[0], rangeAxis, dataArea, rangeEdge, xleft, y0);
    drawPolygon(orientation, right, transX1, transY1, transStack1, transXRight, transStackRight, y2 < 0.0, stackRight[0], rangeAxis, dataArea, rangeEdge, xright, y2);

    fillAndAddEntity(g2, pass, left, right, series, item, entities, dataset, transX1, transY1);
}

private void drawPolygon(PlotOrientation orientation, GeneralPath path, float transX1, float transY1, float transStack1,
                         float transXOther, float transStackOther, boolean condition, double stackValue,
                         ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge rangeEdge, double xOther, double yOther) {

    if (condition) {
        double yMid = (yOther + stackValue) / 2.0;
        float transYMid = transformCoordinate(rangeAxis, yMid, dataArea, rangeEdge);
        if (orientation == PlotOrientation.VERTICAL) {
            path.moveTo(transX1, transY1);
            path.lineTo(transX1, transStack1);
            path.lineTo(transXOther, transStackOther);
            path.lineTo(transXOther, transYMid);
        } else {
            path.moveTo(transY1, transX1);
            path.lineTo(transStack1, transX1);
            path.lineTo(transStackOther, transXOther);
            path.lineTo(transYMid, transXOther);
        }
    } else {
        if (orientation == PlotOrientation.VERTICAL) {
            path.moveTo(transX1, transStack1);
            path.lineTo(transX1, transY1);
            path.lineTo(transXOther, transStackOther);
        } else {
            path.moveTo(transStack1, transX1);
            path.lineTo(transY1, transX1);
            path.lineTo(transStackOther, transXOther);
        }
    }
    path.closePath();
}

private void fillAndAddEntity(Graphics2D g2, int pass, GeneralPath left, GeneralPath right, int series, int item,
                              EntityCollection entities, XYDataset dataset, float transX1, float transY1) {
    if (pass == 0) {
        g2.setPaint(getItemPaint(series, item));
        g2.fill(left);
        g2.fill(right);
    }

    if (entities != null) {
        GeneralPath combinedPath = new GeneralPath(left);
        combinedPath.append(right, false);
        addEntity(entities, combinedPath, dataset, series, item, transX1, transY1);
    }
}