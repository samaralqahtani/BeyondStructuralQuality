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

    int[] visibleSeries = state.getVisibleSeriesArray();
    int previousColumn = Math.max(column - 1, 0);
    int nextColumn = Math.min(column + 1, dataset.getColumnCount() - 1);

    double y0 = getRenderedValue(dataset, row, previousColumn, visibleSeries);
    double y1 = getRenderedValue(dataset, row, column, visibleSeries);
    double y2 = getRenderedValue(dataset, row, nextColumn, visibleSeries);

    double[] stack0 = getStackValues(dataset, row, previousColumn,
            visibleSeries);
    double[] stack1 = getStackValues(dataset, row, column, visibleSeries);
    double[] stack2 = getStackValues(dataset, row, nextColumn, visibleSeries);

    double[] stackLeft = averageStackValues(stack0, stack1);
    double[] stackRight = averageStackValues(stack1, stack2);
    double[] adjustedStackLeft = adjustedStackValues(stack0, stack1);
    double[] adjustedStackRight = adjustedStackValues(stack1, stack2);

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    double centerX = domainAxis.getCategoryMiddle(column, getColumnCount(),
            dataArea, domainEdge);
    double leftX = domainAxis.getCategoryStart(column, getColumnCount(),
            dataArea, domainEdge);
    double rightX = domainAxis.getCategoryEnd(column, getColumnCount(),
            dataArea, domainEdge);

    RectangleEdge rangeEdge = plot.getRangeAxisEdge();
    int stackIndex = y1 >= 0.0 ? 1 : 0;
    float translatedY1 = translateValue(rangeAxis,
            y1 + stack1[stackIndex], dataArea, rangeEdge);

    GeneralPath left = createAreaSide(rangeAxis, dataArea, rangeEdge,
            centerX, leftX, y1, y0, stack1, stackLeft,
            adjustedStackLeft);
    GeneralPath right = createAreaSide(rangeAxis, dataArea, rangeEdge,
            centerX, rightX, y1, y2, stack1, stackRight,
            adjustedStackRight);

    if (pass == 0) {
        g2.setPaint(getItemPaint(row, column));
        g2.fill(left);
        g2.fill(right);

        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            GeneralPath entityArea = new GeneralPath(left);
            entityArea.append(right, false);
            addItemEntity(entities, dataset, row, column, entityArea);
        }
    }
    else if (pass == 1) {
        drawItemLabel(g2, plot.getOrientation(), dataset, row, column,
                centerX, translatedY1, y1 < 0.0);
    }
}

private double getRenderedValue(CategoryDataset dataset,
                                int row,
                                int column,
                                int[] visibleSeries) {
    Number value = dataset.getValue(row, column);
    if (value == null) {
        return 0.0;
    }

    double result = value.doubleValue();
    if (this.renderAsPercentages) {
        double total = DataUtilities.calculateColumnTotal(dataset, column,
                visibleSeries);
        result = result / total;
    }
    return result;
}

private GeneralPath createAreaSide(ValueAxis rangeAxis,
                                   Rectangle2D dataArea,
                                   RectangleEdge rangeEdge,
                                   double centerX,
                                   double sideX,
                                   double value,
                                   double adjacentValue,
                                   double[] stack,
                                   double[] averageStack,
                                   double[] adjustedStack) {

    int stackIndex = value >= 0.0 ? 1 : 0;
    float centerValue = translateValue(rangeAxis,
            value + stack[stackIndex], dataArea, rangeEdge);
    float centerStack = translateValue(rangeAxis, stack[stackIndex],
            dataArea, rangeEdge);
    float sideStack = translateValue(rangeAxis,
            adjustedStack[stackIndex], dataArea, rangeEdge);

    GeneralPath area = new GeneralPath();
    area.moveTo((float) centerX, centerValue);
    area.lineTo((float) centerX, centerStack);
    area.lineTo((float) sideX, sideStack);

    if (haveSameSign(value, adjacentValue)) {
        double sideValue = (value + adjacentValue) / 2.0
                + averageStack[stackIndex];
        area.lineTo((float) sideX, translateValue(rangeAxis, sideValue,
                dataArea, rangeEdge));
    }

    area.closePath();
    return area;
}

private boolean haveSameSign(double value1, double value2) {
    return (value1 >= 0.0 && value2 >= 0.0)
            || (value1 < 0.0 && value2 < 0.0);
}

private float translateValue(ValueAxis rangeAxis,
                             double value,
                             Rectangle2D dataArea,
                             RectangleEdge rangeEdge) {
    return (float) rangeAxis.valueToJava2D(value, dataArea, rangeEdge);
}