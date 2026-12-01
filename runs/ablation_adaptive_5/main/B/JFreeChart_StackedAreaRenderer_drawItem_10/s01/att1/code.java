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

    double y0 = getItemValue(dataset, row, previousColumn, visibleSeries);
    double y1 = getItemValue(dataset, row, column, visibleSeries);
    double y2 = getItemValue(dataset, row, nextColumn, visibleSeries);

    double[] stack0 = getStackValues(dataset, row, previousColumn,
            visibleSeries);
    double[] stack1 = getStackValues(dataset, row, column, visibleSeries);
    double[] stack2 = getStackValues(dataset, row, nextColumn, visibleSeries);

    double[] stackLeft = averageStackValues(stack0, stack1);
    double[] stackRight = averageStackValues(stack1, stack2);
    double[] adjustedStackLeft = adjustedStackValues(stack0, stack1);
    double[] adjustedStackRight = adjustedStackValues(stack1, stack2);

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    double xx1 = domainAxis.getCategoryMiddle(column, getColumnCount(),
            dataArea, domainEdge);
    double xxLeft = domainAxis.getCategoryStart(column, getColumnCount(),
            dataArea, domainEdge);
    double xxRight = domainAxis.getCategoryEnd(column, getColumnCount(),
            dataArea, domainEdge);

    RectangleEdge rangeEdge = plot.getRangeAxisEdge();
    int stackIndex = y1 >= 0.0 ? 1 : 0;
    float transY1 = translateValue(rangeAxis,
            y1 + stack1[stackIndex], dataArea, rangeEdge);
    float transStack1 = translateValue(rangeAxis,
            stack1[stackIndex], dataArea, rangeEdge);

    GeneralPath left = createAreaHalf(
            rangeAxis, dataArea, rangeEdge,
            xx1, xxLeft, transY1, transStack1,
            y1, y0, stackLeft[stackIndex],
            adjustedStackLeft[stackIndex]);

    GeneralPath right = createAreaHalf(
            rangeAxis, dataArea, rangeEdge,
            xx1, xxRight, transY1, transStack1,
            y1, y2, stackRight[stackIndex],
            adjustedStackRight[stackIndex]);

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
                xx1, transY1, y1 < 0.0);
    }
}

private double getItemValue(CategoryDataset dataset,
                            int row,
                            int column,
                            int[] visibleSeries) {
    Number value = dataset.getValue(row, column);
    if (value == null) {
        return 0.0;
    }

    double result = value.doubleValue();
    if (this.renderAsPercentages) {
        double total = DataUtilities.calculateColumnTotal(
                dataset, column, visibleSeries);
        result = result / total;
    }
    return result;
}

private GeneralPath createAreaHalf(ValueAxis rangeAxis,
                                   Rectangle2D dataArea,
                                   RectangleEdge rangeEdge,
                                   double centerX,
                                   double edgeX,
                                   float centerValueY,
                                   float centerStackY,
                                   double centerValue,
                                   double edgeValue,
                                   double averageStack,
                                   double adjustedStack) {

    float edgeStackY = translateValue(
            rangeAxis, adjustedStack, dataArea, rangeEdge);

    GeneralPath area = new GeneralPath();
    area.moveTo((float) centerX, centerStackY);
    area.lineTo((float) centerX, centerValueY);

    if (valuesHaveSameSign(centerValue, edgeValue)) {
        double edgeValueWithStack
                = (centerValue + edgeValue) / 2.0 + averageStack;
        float edgeValueY = translateValue(
                rangeAxis, edgeValueWithStack, dataArea, rangeEdge);
        area.lineTo((float) edgeX, edgeValueY);
    }

    area.lineTo((float) edgeX, edgeStackY);
    area.closePath();
    return area;
}

private boolean valuesHaveSameSign(double first, double second) {
    return (first >= 0.0) == (second >= 0.0);
}

private float translateValue(ValueAxis rangeAxis,
                             double value,
                             Rectangle2D dataArea,
                             RectangleEdge rangeEdge) {
    return (float) rangeAxis.valueToJava2D(value, dataArea, rangeEdge);
}