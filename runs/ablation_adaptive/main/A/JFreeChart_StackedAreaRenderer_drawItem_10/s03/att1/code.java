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

    double y1 = calculateY1(dataset, row, column, state);
    double[] stack1 = getStackValues(dataset, row, column, state.getVisibleSeriesArray());
    double xx1 = calculateXx1(domainAxis, column, dataArea, plot);

    double y0 = calculateY0(dataset, row, column, state);
    double[] stack0 = getStackValues(dataset, row, Math.max(column - 1, 0), state.getVisibleSeriesArray());
    double xx0 = calculateXx0(domainAxis, column, dataArea, plot);

    int itemCount = dataset.getColumnCount();
    double y2 = calculateY2(dataset, row, column, itemCount, state);
    double[] stack2 = getStackValues(dataset, row, Math.min(column + 1, itemCount - 1), state.getVisibleSeriesArray());
    double xx2 = calculateXx2(domainAxis, column, dataArea, plot);

    double xxLeft = xx0;
    double xxRight = xx2;

    double[] stackLeft = averageStackValues(stack0, stack1);
    double[] stackRight = averageStackValues(stack1, stack2);
    double[] adjStackLeft = adjustedStackValues(stack0, stack1);
    double[] adjStackRight = adjustedStackValues(stack1, stack2);

    RectangleEdge edge1 = plot.getRangeAxisEdge();

    GeneralPath left = createLeftPolygon(y1, y0, rangeAxis, dataArea, edge1, xx1, stack1, adjStackLeft, xxLeft, stackLeft);
    GeneralPath right = createRightPolygon(y1, y2, rangeAxis, dataArea, edge1, xx1, stack1, adjStackRight, xxRight, stackRight);

    if (pass == 0) {
        drawPassZero(g2, row, column, entities, dataset, left, right);
    } else if (pass == 1) {
        drawItemLabel(g2, plot.getOrientation(), dataset, row, column, xx1, (float) rangeAxis.valueToJava2D(y1, dataArea, edge1), y1 < 0.0);
    }
}

private double calculateY1(CategoryDataset dataset, int row, int column, CategoryItemRendererState state) {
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

private double calculateY0(CategoryDataset dataset, int row, int column, CategoryItemRendererState state) {
    Number n = dataset.getValue(row, Math.max(column - 1, 0));
    if (n != null) {
        double y0 = n.doubleValue();
        if (this.renderAsPercentages) {
            double total = DataUtilities.calculateColumnTotal(dataset, Math.max(column - 1, 0), state.getVisibleSeriesArray());
            y0 = y0 / total;
        }
        return y0;
    }
    return 0.0;
}

private double calculateY2(CategoryDataset dataset, int row, int column, int itemCount, CategoryItemRendererState state) {
    Number n = dataset.getValue(row, Math.min(column + 1, itemCount - 1));
    if (n != null) {
        double y2 = n.doubleValue();
        if (this.renderAsPercentages) {
            double total = DataUtilities.calculateColumnTotal(dataset, Math.min(column + 1, itemCount - 1), state.getVisibleSeriesArray());
            y2 = y2 / total;
        }
        return y2;
    }
    return 0.0;
}

private double calculateXx1(CategoryAxis domainAxis, int column, Rectangle2D dataArea, CategoryPlot plot) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
}

private double calculateXx0(CategoryAxis domainAxis, int column, Rectangle2D dataArea, CategoryPlot plot) {
    return domainAxis.getCategoryStart(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
}

private double calculateXx2(CategoryAxis domainAxis, int column, Rectangle2D dataArea, CategoryPlot plot) {
    return domainAxis.getCategoryEnd(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
}

private GeneralPath createLeftPolygon(double y1, double y0, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge1, double xx1, double[] stack1, double[] adjStackLeft, double xxLeft, double[] stackLeft) {
    GeneralPath left = new GeneralPath();
    if (y1 >= 0.0) {
        handlePositiveValueForLeftPolygon(y1, y0, rangeAxis, dataArea, edge1, xx1, stack1, adjStackLeft, xxLeft, stackLeft, left);
    } else {
        handleNegativeValueForLeftPolygon(y1, y0, rangeAxis, dataArea, edge1, xx1, stack1, adjStackLeft, xxLeft, stackLeft, left);
    }
    return left;
}

private GeneralPath createRightPolygon(double y1, double y2, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge1, double xx1, double[] stack1, double[] adjStackRight, double xxRight, double[] stackRight) {
    GeneralPath right = new GeneralPath();
    if (y1 >= 0.0) {
        handlePositiveValueForRightPolygon(y1, y2, rangeAxis, dataArea, edge1, xx1, stack1, adjStackRight, xxRight, stackRight, right);
    } else {
        handleNegativeValueForRightPolygon(y1, y2, rangeAxis, dataArea, edge1, xx1, stack1, adjStackRight, xxRight, stackRight, right);
    }
    return right;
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

private void handlePositiveValueForLeftPolygon(double y1, double y0, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge1, double xx1, double[] stack1, double[] adjStackLeft, double xxLeft, double[] stackLeft, GeneralPath left) {
    float transY1 = (float) rangeAxis.valueToJava2D(y1 + stack1[1], dataArea, edge1);
    float transStack1 = (float) rangeAxis.valueToJava2D(stack1[1], dataArea, edge1);
    float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[1], dataArea, edge1);

    if (y0 >= 0.0) {
        double yleft = (y0 + y1) / 2.0 + stackLeft[1];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge1);
        left.moveTo((float) xx1, transY1);
        left.lineTo((float) xx1, transStack1);
        left.lineTo((float) xxLeft, transStackLeft);
        left.lineTo((float) xxLeft, transYLeft);
        left.closePath();
    } else {
        left.moveTo((float) xx1, transStack1);
        left.lineTo((float) xx1, transY1);
        left.lineTo((float) xxLeft, transStackLeft);
        left.closePath();
    }
}

private void handlePositiveValueForRightPolygon(double y1, double y2, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge1, double xx1, double[] stack1, double[] adjStackRight, double xxRight, double[] stackRight, GeneralPath right) {
    float transY1 = (float) rangeAxis.valueToJava2D(y1 + stack1[1], dataArea, edge1);
    float transStack1 = (float) rangeAxis.valueToJava2D(stack1[1], dataArea, edge1);
    float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[1], dataArea, edge1);

    if (y2 >= 0.0) {
        double yright = (y1 + y2) / 2.0 + stackRight[1];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge1);
        right.moveTo((float) xx1, transStack1);
        right.lineTo((float) xx1, transY1);
        right.lineTo((float) xxRight, transYRight);
        right.lineTo((float) xxRight, transStackRight);
        right.closePath();
    } else {
        right.moveTo((float) xx1, transStack1);
        right.lineTo((float) xx1, transY1);
        right.lineTo((float) xxRight, transStackRight);
        right.closePath();
    }
}

private void handleNegativeValueForLeftPolygon(double y1, double y0, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge1, double xx1, double[] stack1, double[] adjStackLeft, double xxLeft, double[] stackLeft, GeneralPath left) {
    float transY1 = (float) rangeAxis.valueToJava2D(y1 + stack1[0], dataArea, edge1);
    float transStack1 = (float) rangeAxis.valueToJava2D(stack1[0], dataArea, edge1);
    float transStackLeft = (float) rangeAxis.valueToJava2D(adjStackLeft[0], dataArea, edge1);

    if (y0 >= 0.0) {
        left.moveTo((float) xx1, transStack1);
        left.lineTo((float) xx1, transY1);
        left.lineTo((float) xxLeft, transStackLeft);
        left.clone();
    } else {
        double yleft = (y0 + y1) / 2.0 + stackLeft[0];
        float transYLeft = (float) rangeAxis.valueToJava2D(yleft, dataArea, edge1);
        left.moveTo((float) xx1, transY1);
        left.lineTo((float) xx1, transStack1);
        left.lineTo((float) xxLeft, transStackLeft);
        left.lineTo((float) xxLeft, transYLeft);
        left.closePath();
    }
}

private void handleNegativeValueForRightPolygon(double y1, double y2, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge1, double xx1, double[] stack1, double[] adjStackRight, double xxRight, double[] stackRight, GeneralPath right) {
    float transY1 = (float) rangeAxis.valueToJava2D(y1 + stack1[0], dataArea, edge1);
    float transStack1 = (float) rangeAxis.valueToJava2D(stack1[0], dataArea, edge1);
    float transStackRight = (float) rangeAxis.valueToJava2D(adjStackRight[0], dataArea, edge1);

    if (y2 >= 0.0) {
        right.moveTo((float) xx1, transStack1);
        right.lineTo((float) xx1, transY1);
        right.lineTo((float) xxRight, transStackRight);
        right.closePath();
    } else {
        double yright = (y1 + y2) / 2.0 + stackRight[0];
        float transYRight = (float) rangeAxis.valueToJava2D(yright, dataArea, edge1);
        right.moveTo((float) xx1, transStack1);
        right.lineTo((float) xx1, transY1);
        right.lineTo((float) xxRight, transYRight);
        right.lineTo((float) xxRight, transStackRight);
        right.closePath();
    }
}