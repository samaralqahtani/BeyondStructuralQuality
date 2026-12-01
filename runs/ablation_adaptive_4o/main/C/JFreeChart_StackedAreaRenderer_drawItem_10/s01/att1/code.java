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
    double xx1 = calculateCategoryMiddle(domainAxis, column, dataArea, plot);

    double y0 = getValue(dataset, row, Math.max(column - 1, 0), state);
    double[] stack0 = getStackValues(dataset, row, Math.max(column - 1, 0), state.getVisibleSeriesArray());
    double xx0 = calculateCategoryStart(domainAxis, column, dataArea, plot);

    int itemCount = dataset.getColumnCount();
    double y2 = getValue(dataset, row, Math.min(column + 1, itemCount - 1), state);
    double[] stack2 = getStackValues(dataset, row, Math.min(column + 1, itemCount - 1), state.getVisibleSeriesArray());
    double xx2 = calculateCategoryEnd(domainAxis, column, dataArea, plot);

    double xxLeft = xx0;
    double xxRight = xx2;

    double[] stackLeft = averageStackValues(stack0, stack1);
    double[] stackRight = averageStackValues(stack1, stack2);
    double[] adjStackLeft = adjustedStackValues(stack0, stack1);
    double[] adjStackRight = adjustedStackValues(stack1, stack2);

    RectangleEdge edge1 = plot.getRangeAxisEdge();

    GeneralPath left = createPolygon(y1, y0, stack1, stackLeft, adjStackLeft, xx1, xxLeft, rangeAxis, dataArea, edge1, true);
    GeneralPath right = createPolygon(y1, y2, stack1, stackRight, adjStackRight, xx1, xxRight, rangeAxis, dataArea, edge1, false);

    if (pass == 0) {
        Paint itemPaint = getItemPaint(row, column);
        g2.setPaint(itemPaint);
        g2.fill(left);
        g2.fill(right);

        if (entities != null) {
            GeneralPath gp = new GeneralPath(left);
            gp.append(right, false);
            entityArea = gp;
            addItemEntity(entities, dataset, row, column, entityArea);
        }
    } else if (pass == 1) {
        float transY1 = (float) rangeAxis.valueToJava2D(y1 + stack1[y1 >= 0.0 ? 1 : 0], dataArea, edge1);
        drawItemLabel(g2, plot.getOrientation(), dataset, row, column, xx1, transY1, y1 < 0.0);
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

private double calculateCategoryMiddle(CategoryAxis domainAxis, int column, Rectangle2D dataArea, CategoryPlot plot) {
    return domainAxis.getCategoryMiddle(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
}

private double calculateCategoryStart(CategoryAxis domainAxis, int column, Rectangle2D dataArea, CategoryPlot plot) {
    return domainAxis.getCategoryStart(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
}

private double calculateCategoryEnd(CategoryAxis domainAxis, int column, Rectangle2D dataArea, CategoryPlot plot) {
    return domainAxis.getCategoryEnd(column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
}

private GeneralPath createPolygon(double y1, double yNeighbor, double[] stack1, double[] stackNeighbor, double[] adjStackNeighbor,
                                  double xx1, double xxNeighbor, ValueAxis rangeAxis, Rectangle2D dataArea, RectangleEdge edge, boolean isLeft) {
    GeneralPath polygon = new GeneralPath();
    float transY1 = (float) rangeAxis.valueToJava2D(y1 + stack1[y1 >= 0.0 ? 1 : 0], dataArea, edge);
    float transStack1 = (float) rangeAxis.valueToJava2D(stack1[y1 >= 0.0 ? 1 : 0], dataArea, edge);
    float transStackNeighbor = (float) rangeAxis.valueToJava2D(adjStackNeighbor[y1 >= 0.0 ? 1 : 0], dataArea, edge);

    if (yNeighbor >= 0.0) {
        double yMid = (yNeighbor + y1) / 2.0 + stackNeighbor[y1 >= 0.0 ? 1 : 0];
        float transYMid = (float) rangeAxis.valueToJava2D(yMid, dataArea, edge);
        polygon.moveTo((float) xx1, transY1);
        polygon.lineTo((float) xx1, transStack1);
        polygon.lineTo((float) xxNeighbor, transStackNeighbor);
        polygon.lineTo((float) xxNeighbor, transYMid);
    } else {
        polygon.moveTo((float) xx1, transStack1);
        polygon.lineTo((float) xx1, transY1);
        polygon.lineTo((float) xxNeighbor, transStackNeighbor);
    }
    polygon.closePath();
    return polygon;
}