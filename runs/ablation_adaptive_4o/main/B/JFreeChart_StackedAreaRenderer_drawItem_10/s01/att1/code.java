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

    double y1 = getValue(dataset, row, column, state);
    double[] stack1 = getStackValues(dataset, row, column, state.getVisibleSeriesArray());
    double xx1 = getCategoryMiddle(domainAxis, column, dataArea, plot);

    double y0 = getValue(dataset, row, Math.max(column - 1, 0), state);
    double[] stack0 = getStackValues(dataset, row, Math.max(column - 1, 0), state.getVisibleSeriesArray());
    double xx0 = getCategoryStart(domainAxis, column, dataArea, plot);

    int itemCount = dataset.getColumnCount();
    double y2 = getValue(dataset, row, Math.min(column + 1, itemCount - 1), state);
    double[] stack2 = getStackValues(dataset, row, Math.min(column + 1, itemCount - 1), state.getVisibleSeriesArray());
    double xx2 = getCategoryEnd(domainAxis, column, dataArea, plot);

    double xxLeft = xx0;
    double xxRight = xx2;

    double[] stackLeft = averageStackValues(stack0, stack1);
    double[] stackRight = averageStackValues(stack1, stack2);
    double[] adjStackLeft = adjustedStackValues(stack0, stack1);
    double[] adjStackRight = adjustedStackValues(stack1, stack2);

    GeneralPath left = createPolygon(y1, y0, stack1, stackLeft, adjStackLeft, xx1, xxLeft, rangeAxis, dataArea, plot, true);
    GeneralPath right = createPolygon(y1, y2, stack1, stackRight, adjStackRight, xx1, xxRight, rangeAxis, dataArea, plot, false);

    if (pass == 0) {
        fillPolygons(g2, left, right, row, column, entities, dataset);
    } else if (pass == 1) {
        drawItemLabel(g2, plot.getOrientation(), dataset, row, column, xx1, getTranslatedY(y1, stack1, rangeAxis, dataArea, plot), y1 < 0.0);
    }
}

private double getValue(CategoryDataset dataset, int row, int column, CategoryItemRendererState state) {
    Number n = dataset.getValue(row, column);
    if (n == null) {
        return 0.0;
    }
    double value = n.doubleValue();
    if (this.renderAsPercentages) {
        double total = DataUtilities.calculateColumnTotal(dataset, column, state.getVisibleSeriesArray());
        value /= total;
    }
    return value;
}

private double getCategoryMiddle(CategoryAxis domainAxis, int column, Rectangle2D dataArea, CategoryPlot plot) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
}

private double getCategoryStart(CategoryAxis domainAxis, int column, Rectangle2D dataArea, CategoryPlot plot) {
    return domainAxis.getCategoryStart(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
}

private double getCategoryEnd(CategoryAxis domainAxis, int column, Rectangle2D dataArea, CategoryPlot plot) {
    return domainAxis.getCategoryEnd(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
}

private GeneralPath createPolygon(double y1, double yOther, double[] stack1, double[] stackOther, double[] adjStackOther,
                                  double xx1, double xxOther, ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot, boolean isLeft) {
    GeneralPath polygon = new GeneralPath();
    RectangleEdge edge = plot.getRangeAxisEdge();

    if (y1 >= 0.0) {
        createPositivePolygon(polygon, y1, yOther, stack1, stackOther, adjStackOther, xx1, xxOther, rangeAxis, dataArea, edge, isLeft);
    } else {
        createNegativePolygon(polygon, y1, yOther, stack1, stackOther, adjStackOther, xx1, xxOther, rangeAxis, dataArea, edge, isLeft);
    }

    return polygon;
}

private void createPositivePolygon(GeneralPath polygon, double y1, double yOther, double[] stack1, double[] stackOther, double[] adjStackOther,
                                   double xx1, double xxOther, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge, boolean isLeft) {
    float transY1 = (float) rangeAxis.valueToJava2D(y1 + stack1[1], dataArea, edge);
    float transStack1 = (float) rangeAxis.valueToJava2D(stack1[1], dataArea, edge);
    float transStackOther = (float) rangeAxis.valueToJava2D(adjStackOther[1], dataArea, edge);

    if (yOther >= 0.0) {
        double yMid = (yOther + y1) / 2.0 + stackOther[1];
        float transYMid = (float) rangeAxis.valueToJava2D(yMid, dataArea, edge);
        polygon.moveTo((float) xx1, transY1);
        polygon.lineTo((float) xx1, transStack1);
        polygon.lineTo((float) xxOther, transStackOther);
        polygon.lineTo((float) xxOther, transYMid);
    } else {
        polygon.moveTo((float) xx1, transStack1);
        polygon.lineTo((float) xx1, transY1);
        polygon.lineTo((float) xxOther, transStackOther);
    }
    polygon.closePath();
}

private void createNegativePolygon(GeneralPath polygon, double y1, double yOther, double[] stack1, double[] stackOther, double[] adjStackOther,
                                   double xx1, double xxOther, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge, boolean isLeft) {
    float transY1 = (float) rangeAxis.valueToJava2D(y1 + stack1[0], dataArea, edge);
    float transStack1 = (float) rangeAxis.valueToJava2D(stack1[0], dataArea, edge);
    float transStackOther = (float) rangeAxis.valueToJava2D(adjStackOther[0], dataArea, edge);

    if (yOther >= 0.0) {
        polygon.moveTo((float) xx1, transStack1);
        polygon.lineTo((float) xx1, transY1);
        polygon.lineTo((float) xxOther, transStackOther);
    } else {
        double yMid = (yOther + y1) / 2.0 + stackOther[0];
        float transYMid = (float) rangeAxis.valueToJava2D(yMid, dataArea, edge);
        polygon.moveTo((float) xx1, transY1);
        polygon.lineTo((float) xx1, transStack1);
        polygon.lineTo((float) xxOther, transStackOther);
        polygon.lineTo((float) xxOther, transYMid);
    }
    polygon.closePath();
}

private void fillPolygons(Graphics2D g2, GeneralPath left, GeneralPath right, int row, int column, EntityCollection entities, CategoryDataset dataset) {
    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    g2.fill(left);
    g2.fill(right);

    if (entities != null) {
        GeneralPath combined = new GeneralPath(left);
        combined.append(right, false);
        addItemEntity(entities, dataset, row, column, combined);
    }
}

private float getTranslatedY(double y, double[] stack, ValueAxis rangeAxis, Rectangle2D dataArea, CategoryPlot plot) {
    return (float) rangeAxis.valueToJava2D(y + stack[1], dataArea, plot.getRangeAxisEdge());
}