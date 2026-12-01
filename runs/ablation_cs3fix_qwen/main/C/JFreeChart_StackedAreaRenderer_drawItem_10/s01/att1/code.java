public void drawItem(Graphics2D g2,
                     CategoryItemRendererState state,
                     Rectangle2D dataArea,
                     CategoryPlot plot,
                     CategoryAxis domainAxis,
                     ValueAxis rangeAxis,
                     CategoryDataset dataset,
                     int row,
                     int column,
                     int pass) {

    if (!isSeriesVisible(row)) {
        return;
    }
    
    // setup for collecting optional entity info...
    Shape entityArea = null;
    EntityCollection entities = state.getEntityCollection();

    // Get current, previous and next y-values with percentage adjustment
    YValueData yData = getYValueData(dataset, row, column, state);
    
    // Get x-coordinates
    XCoordData xData = getXCoordData(domainAxis, dataArea, plot, column, dataset.getColumnCount());

    // Get stack values for current, previous and next points
    StackValueData stackData = getStackValueData(dataset, row, column, state);

    // Calculate averaged and adjusted stack values
    double[] stackLeft = averageStackValues(stackData.stack0, stackData.stack1);
    double[] stackRight = averageStackValues(stackData.stack1, stackData.stack2);
    double[] adjStackLeft = adjustedStackValues(stackData.stack0, stackData.stack1);
    double[] adjStackRight = adjustedStackValues(stackData.stack1, stackData.stack2);

    // Create polygons and draw
    PolygonData polygonData = createPolygons(rangeAxis, dataArea, plot, 
                                            yData, stackData, xData, 
                                            stackLeft, stackRight, 
                                            adjStackLeft, adjStackRight);

    if (pass == 0) {
        Paint itemPaint = getItemPaint(row, column);
        g2.setPaint(itemPaint);
        g2.fill(polygonData.leftPolygon);
        g2.fill(polygonData.rightPolygon);

        // add an entity for the item...
        if (entities != null) {
            GeneralPath gp = new GeneralPath(polygonData.leftPolygon);
            gp.append(polygonData.rightPolygon, false);
            entityArea = gp;
            addItemEntity(entities, dataset, row, column, entityArea);
        }
    }
    else if (pass == 1) {
        drawItemLabel(g2, plot.getOrientation(), dataset, row, column,
                xData.xx1, polygonData.transY1, yData.y1 < 0.0);
    }
}

// Helper class to hold y-value data
private static class YValueData {
    double y0, y1, y2;
}

// Helper class to hold x-coordinate data
private static class XCoordData {
    double xx0, xx1, xx2, xxLeft, xxRight;
}

// Helper class to hold stack value data
private static class StackValueData {
    double[] stack0, stack1, stack2;
}

// Helper class to hold polygon data
private static class PolygonData {
    GeneralPath leftPolygon, rightPolygon;
    float transY1;
}

private YValueData getYValueData(CategoryDataset dataset, int row, int column, 
                                CategoryItemRendererState state) {
    YValueData result = new YValueData();
    
    // Current y-value
    result.y1 = 0.0;
    Number n = dataset.getValue(row, column);
    if (n != null) {
        result.y1 = n.doubleValue();
        if (this.renderAsPercentages) {
            double total = DataUtilities.calculateColumnTotal(dataset,
                    column, state.getVisibleSeriesArray());
            result.y1 = result.y1 / total;
        }
    }
    
    // Previous y-value
    result.y0 = 0.0;
    n = dataset.getValue(row, Math.max(column - 1, 0));
    if (n != null) {
        result.y0 = n.doubleValue();
        if (this.renderAsPercentages) {
            double total = DataUtilities.calculateColumnTotal(dataset,
                    Math.max(column - 1, 0), state.getVisibleSeriesArray());
            result.y0 = result.y0 / total;
        }
    }
    
    // Next y-value
    int itemCount = dataset.getColumnCount();
    result.y2 = 0.0;
    n = dataset.getValue(row, Math.min(column + 1, itemCount - 1));
    if (n != null) {
        result.y2 = n.doubleValue();
        if (this.renderAsPercentages) {
            double total = DataUtilities.calculateColumnTotal(dataset,
                    Math.min(column + 1, itemCount - 1),
                    state.getVisibleSeriesArray());
            result.y2 = result.y2 / total;
        }
    }
    
    return result;
}

private XCoordData getXCoordData(CategoryAxis domainAxis, Rectangle2D dataArea,
                                CategoryPlot plot, int column, int columnCount) {
    XCoordData result = new XCoordData();
    
    result.xx1 = domainAxis.getCategoryMiddle(column, columnCount, dataArea, 
                                             plot.getDomainAxisEdge());
    result.xx0 = domainAxis.getCategoryStart(column, columnCount, dataArea, 
                                            plot.getDomainAxisEdge());
    result.xx2 = domainAxis.getCategoryEnd(column, columnCount, dataArea, 
                                           plot.getDomainAxisEdge());
    result.xxLeft = result.xx0;
    result.xxRight = result.xx2;
    
    return result;
}

private StackValueData getStackValueData(CategoryDataset dataset, int row, int column,
                                        CategoryItemRendererState state) {
    StackValueData result = new StackValueData();
    
    int[] visibleSeriesArray = state.getVisibleSeriesArray();
    result.stack1 = getStackValues(dataset, row, column, visibleSeriesArray);
    result.stack0 = getStackValues(dataset, row, Math.max(column - 1, 0), visibleSeriesArray);
    result.stack2 = getStackValues(dataset, row, Math.min(column + 1, dataset.getColumnCount() - 1), 
                                   visibleSeriesArray);
    
    return result;
}

private PolygonData createPolygons(ValueAxis rangeAxis, Rectangle2D dataArea, 
                                  CategoryPlot plot, YValueData yData,
                                  StackValueData stackData, XCoordData xData,
                                  double[] stackLeft, double[] stackRight,
                                  double[] adjStackLeft, double[] adjStackRight) {
    PolygonData result = new PolygonData();
    result.leftPolygon = new GeneralPath();
    result.rightPolygon = new GeneralPath();
    
    RectangleEdge edge1 = plot.getRangeAxisEdge();
    
    if (yData.y1 >= 0.0) {  // handle positive value
        result.transY1 = (float) rangeAxis.valueToJava2D(yData.y1 + stackData.stack1[1], 
                                                        dataArea, edge1);
        float transStack1 = (float) rangeAxis.valueToJava2D(stackData.stack1[1], 
                                                           dataArea, edge1);
        float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[1], 
                                                              dataArea, edge1);

        // LEFT POLYGON
        if (yData.y0 >= 0.0) {
            double yleft = (yData.y0 + yData.y1) / 2.0 + stackLeft[1];
            float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge1);
            result.leftPolygon.moveTo((float) xData.xx1, result.transY1);
            result.leftPolygon.lineTo((float) xData.xx1, transStack1);
            result.leftPolygon.lineTo((float) xData.xxLeft, transStackLeft);
            result.leftPolygon.lineTo((float) xData.xxLeft, transYLeft);
            result.leftPolygon.closePath();
        }
        else {
            result.leftPolygon.moveTo((float) xData.xx1, transStack1);
            result.leftPolygon.lineTo((float) xData.xx1, result.transY1);
            result.leftPolygon.lineTo((float) xData.xxLeft, transStackLeft);
            result.leftPolygon.closePath();
        }

        float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[1], 
                                                               dataArea, edge1);
        // RIGHT POLYGON
        if (yData.y2 >= 0.0) {
            double yright = (yData.y1 + yData.y2) / 2.0 + stackRight[1];
            float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge1);
            result.rightPolygon.moveTo((float) xData.xx1, transStack1);
            result.rightPolygon.lineTo((float) xData.xx1, result.transY1);
            result.rightPolygon.lineTo((float) xData.xxRight, transYRight);
            result.rightPolygon.lineTo((float) xData.xxRight, transStackRight);
            result.rightPolygon.closePath();
        }
        else {
            result.rightPolygon.moveTo((float) xData.xx1, transStack1);
            result.rightPolygon.lineTo((float) xData.xx1, result.transY1);
            result.rightPolygon.lineTo((float) xData.xxRight, transStackRight);
            result.rightPolygon.closePath();
        }
    }
    else {  // handle negative value
        result.transY1 = (float) rangeAxis.valueToJava2D(yData.y1 + stackData.stack1[0], 
                                                        dataArea, edge1);
        float transStack1 = (float) rangeAxis.valueToJava2D(stackData.stack1[0], 
                                                           dataArea, edge1);
        float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[0], 
                                                              dataArea, edge1);

        // LEFT POLYGON
        if (yData.y0 >= 0.0) {
            result.leftPolygon.moveTo((float) xData.xx1, transStack1);
            result.leftPolygon.lineTo((float) xData.xx1, result.transY1);
            result.leftPolygon.lineTo((float) xData.xxLeft, transStackLeft);
            result.leftPolygon.closePath();
        }
        else {
            double yleft = (yData.y0 + yData.y1) / 2.0 + stackLeft[0];
            float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge1);
            result.leftPolygon.moveTo((float) xData.xx1, result.transY1);
            result.leftPolygon.lineTo((float) xData.xx1, transStack1);
            result.leftPolygon.lineTo((float) xData.xxLeft, transStackLeft);
            result.leftPolygon.lineTo((float) xData.xxLeft, transYLeft);
            result.leftPolygon.closePath();
        }
        
        float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[0], 
                                                               dataArea, edge1);

        // RIGHT POLYGON
        if (yData.y2 >= 0.0) {
            result.rightPolygon.moveTo((float) xData.xx1, transStack1);
            result.rightPolygon.lineTo((float) xData.xx1, result.transY1);
            result.rightPolygon.lineTo((float) xData.xxRight, transStackRight);
            result.rightPolygon.closePath();
        }
        else {
            double yright = (yData.y1 + yData.y2) / 2.0 + stackRight[0];
            float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge1);
            result.rightPolygon.moveTo((float) xData.xx1, transStack1);
            result.rightPolygon.lineTo((float) xData.xx1, result.transY1);
            result.rightPolygon.lineTo((float) xData.xxRight, transYRight);
            result.rightPolygon.lineTo((float) xData.xxRight, transStackRight);
            result.rightPolygon.closePath();
        }
    }
    
    return result;
}