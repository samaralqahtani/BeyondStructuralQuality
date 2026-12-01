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

    Shape entityArea = null;
    EntityCollection entities = state.getEntityCollection();

    double y1 = calculateYValue(dataset, row, column, state);
    double[] stack1 = getStackValues(dataset, row, column, state.getVisibleSeriesArray());

    double xx1 = calculateXxValue(domainAxis, column, dataArea, plot);

    double y0 = calculatePreviousYValue(dataset, row, column, state);
    double[] stack0 = getStackValues(dataset, row, Math.max(column - 1, 0), state.getVisibleSeriesArray());

    double xx0 = calculateXx0Value(domainAxis, column, dataArea, plot);

    double y2 = calculateNextYValue(dataset, row, column, state);
    double[] stack2 = getStackValues(dataset, row, Math.min(column + 1, dataset.getColumnCount() - 1), state.getVisibleSeriesArray());

    double xx2 = calculateXx2Value(domainAxis, column, dataArea, plot);

    double xxLeft = xx0;
    double xxRight = xx2;

    double[] stackLeft = averageStackValues(stack0, stack1);
    double[] stackRight = averageStackValues(stack1, stack2);
    double[] adjStackLeft = adjustedStackValues(stack0, stack1);
    double[] adjStackRight = adjustedStackValues(stack1, stack2);

    RectangleEdge edge1 = plot.getRangeAxisEdge();

    GeneralPath left = createLeftPolygon(y1, y0, rangeAxis, dataArea, edge1, xx1, stack1, xxLeft, adjStackLeft, stackLeft);
    GeneralPath right = createRightPolygon(y1, y2, rangeAxis, dataArea, edge1, xx1, stack1, xxRight, adjStackRight, stackRight);

    if (pass == 0) {
        drawPassZero(g2, row, column, entities, dataset, left, right);
    } else if (pass == 1) {
        drawItemLabel(g2, plot.getOrientation(), dataset, row, column, xx1, (float) rangeAxis.valueToJava2D(y1, dataArea, edge1), y1 < 0.0);
    }
}

private double calculateYValue(CategoryDataset dataset, int row, int column, CategoryItemRendererState state) {
    Number n = dataset.getValue(row, column);
    if (n != null) {
        double y1 = n.doubleValue();
        if (this.renderAsPercentages) {
            double total = DataUtilities.calculateColumnTotal(dataset, column, state.getVisibleSeriesArray());
            y1 = y1 / total;
        }
        return y1;
    }
    return 0.0;
}

private double calculateXxValue(CategoryAxis domainAxis, int column, Rectangle2D dataArea, CategoryPlot plot) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
}

private double calculatePreviousYValue(CategoryDataset dataset, int row, int column, CategoryItemRendererState state) {
    return calculateYValue(dataset, row, Math.max(column - 1, 0), state);
}

private double calculateXx0Value(CategoryAxis domainAxis, int column, Rectangle2D dataArea, CategoryPlot plot) {
    return domainAxis.getCategoryStart(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
}

private double calculateNextYValue(CategoryDataset dataset, int row, int column, CategoryItemRendererState state) {
    return calculateYValue(dataset, row, Math.min(column + 1, dataset.getColumnCount() - 1), state);
}

private double calculateXx2Value(CategoryAxis domainAxis, int column, Rectangle2D dataArea, CategoryPlot plot) {
    return domainAxis.getCategoryEnd(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
}

private GeneralPath createLeftPolygon(double y1, double y0, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge1, double xx1, double[] stack1, double xxLeft, double[] adjStackLeft, double[] stackLeft) {
    return createPolygon(y1, y0, rangeAxis, dataArea, edge1, xx1, stack1, xxLeft, adjStackLeft, stackLeft);
}

private GeneralPath createRightPolygon(double y1, double y2, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge1, double xx1, double[] stack1, double xxRight, double[] adjStackRight, double[] stackRight) {
    return createPolygon(y1, y2, rangeAxis, dataArea, edge1, xx1, stack1, xxRight, adjStackRight, stackRight);
}

private GeneralPath createPolygon(double y1, double y2, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge1, double xx1, double[] stack1, double xx2, double[] adjStack2, double[] stack2) {
    GeneralPath polygon = new GeneralPath();
    if (y1 >= 0.0) {
        createPositivePolygon(y1, y2, rangeAxis, dataArea, edge1, xx1, stack1, xx2, adjStack2, stack2, polygon);
    } else {
        createNegativePolygon(y1, y2, rangeAxis, dataArea, edge1, xx1, stack1, xx2, adjStack2, stack2, polygon);
    }
    return polygon;
}

private void createPositivePolygon(double y1, double y2, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge1, double xx1, double[] stack1, double xx2, double[] adjStack2, double[] stack2, GeneralPath polygon) {
    float transY1 = (float) rangeAxis.valueToJava2D(y1 + stack1[1], dataArea, edge1);
    float transStack1 = (float) rangeAxis.valueToJava2D(stack1[1], dataArea, edge1);
    float transStack2 = (float) rangeAxis.valueToJava2D(adjStack2[1], dataArea, edge1);

    if (y2 >= 0.0) {
        double y = (y1 + y2) / 2.0 + stack2[1];
        float transY = (float) rangeAxis.valueToJava2D(y, dataArea, edge1);
        polygon.moveTo((float) xx1, transY1);
        polygon.lineTo((float) xx1, transStack1);
        polygon.lineTo((float) xx2, transStack2);
        polygon.lineTo((float) xx2, transY);
        polygon.closePath();
    } else {
        polygon.moveTo((float) xx1, transStack1);
        polygon.lineTo((float) xx1, transY1);
        polygon.lineTo((float) xx2, transStack2);
        polygon.closePath();
    }
}

private void createNegativePolygon(double y1, double y2, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge1, double xx1, double[] stack1, double xx2, double[] adjStack2, double[] stack2, GeneralPath polygon) {
    float transY1 = (float) rangeAxis.valueToJava2D(y1 + stack1[0], dataArea, edge1);
    float transStack1 = (float) rangeAxis.valueToJava2D(stack1[0], dataArea, edge1);
    float transStack2 = (float) rangeAxis.valueToJava2D(adjStack2[0], dataArea, edge1);

    if (y2 >= 0.0) {
        polygon.moveTo((float) xx1, transStack1);
        polygon.lineTo((float) xx1, transY1);
        polygon.lineTo((float) xx2, transStack2);
        polygon.closePath();
    } else {
        double y = (y1 + y2) / 2.0 + stack2[0];
        float transY = (float) rangeAxis.valueToJava2D(y, dataArea, edge1);
        polygon.moveTo((float) xx1, transY1);
        polygon.lineTo((float) xx1, transStack1);
        polygon.lineTo((float) xx2, transStack2);
        polygon.lineTo((float) xx2, transY);
        polygon.closePath();
    }
}

private void drawPassZero(Graphics2D g2, int row, int column, EntityCollection entities, CategoryDataset dataset, GeneralPath left, GeneralPath right) {
    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    g2.fill(left);
    g2.fill(right);

    if (entities != null) {
        GeneralPath gp = new GeneralPath(left);
        gp.append(right, false);
        addItemEntity(entities, dataset, row, column, gp);
    }
}