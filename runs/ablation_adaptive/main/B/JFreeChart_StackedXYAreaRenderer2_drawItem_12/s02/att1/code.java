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

    EntityCollection entities = getEntities(info);
    TableXYDataset tdataset = (TableXYDataset) dataset;
    PlotOrientation orientation = plot.getOrientation();

    double[] stack1 = getStackValues(tdataset, series, item);
    double[] stack0 = getStackValues(tdataset, series, Math.max(item - 1, 0));
    int itemCount = dataset.getItemCount(series);
    double[] stack2 = getStackValues(tdataset, series, Math.min(item + 1, itemCount - 1));

    double[] stackLeft = averageStackValues(stack0, stack1);
    double[] stackRight = averageStackValues(stack1, stack2);
    double[] adjStackLeft = adjustedStackValues(stack0, stack1);
    double[] adjStackRight = adjustedStackValues(stack1, stack2);

    RectangleEdge edge0 = plot.getDomainAxisEdge();

    float transX1 = getTransX1(domainAxis, dataArea, edge0, dataset, series, item);
    float transXLeft = getTransXLeft(domainAxis, dataArea, edge0, dataset, series, item);
    float transXRight = getTransXRight(domainAxis, dataArea, edge0, dataset, series, item, itemCount);

    RectangleEdge edge1 = plot.getRangeAxisEdge();

    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();

    float transY1 = getTransY1(rangeAxis, dataArea, edge1, dataset, series, item, stack1);
    float transStack1 = getTransStack1(rangeAxis, dataArea, edge1, stack1);
    float transStackLeft = getTransStackLeft(rangeAxis, dataArea, edge1, adjStackLeft);
    float transStackRight = getTransStackRight(rangeAxis, dataArea, edge1, adjStackRight);

    drawLeftPolygon(orientation, left, dataset, series, item, rangeAxis, dataArea, edge1, transX1, transY1, transStack1, transXLeft, transStackLeft);
    drawRightPolygon(orientation, right, dataset, series, item, rangeAxis, dataArea, edge1, itemCount, transX1, transY1, transXRight, transStackRight, transStack1);

    Paint itemPaint = getItemPaint(series, item);
    if (pass == 0) {
        g2.setPaint(itemPaint);
        g2.fill(left);
        g2.fill(right);
    }

    if (entities != null) {
        addEntity(entities, dataset, series, item, transX1, transY1, left, right);
    }
}