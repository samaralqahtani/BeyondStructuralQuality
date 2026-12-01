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
    float centerX = (float) domainAxis.getCategoryMiddle(
            column, getColumnCount(), dataArea, domainEdge);
    float leftX = (float) domainAxis.getCategoryStart(
            column, getColumnCount(), dataArea, domainEdge);
    float rightX = (float) domainAxis.getCategoryEnd(
            column, getColumnCount(), dataArea, domainEdge);

    GeneralPath left = new GeneralPath();
    GeneralPath right = new GeneralPath();
    float translatedY = createItemPaths(
            left, right, rangeAxis, dataArea, plot.getRangeAxisEdge(),
            centerX, leftX, rightX, y0, y1, y2,
            stack1, stackLeft, stackRight,
            adjustedStackLeft, adjustedStackRight);

    if (pass == 0) {
        drawItemArea(g2, state, dataset, row, column, left, right);
    }
    else if (pass == 1) {
        drawItemLabel(g2, plot.getOrientation(), dataset, row, column,
                centerX, translatedY, y1 < 0.0);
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
        double total = DataUtilities.calculateColumnTotal(
                dataset, column, visibleSeries);
        result = result / total;
    }
    return result;
}

private float createItemPaths(GeneralPath left,
                              GeneralPath right,
                              ValueAxis rangeAxis,
                              Rectangle2D dataArea,
                              RectangleEdge rangeEdge,
                              float centerX,
                              float leftX,
                              float rightX,
                              double y0,
                              double y1,
                              double y2,
                              double[] stack1,
                              double[] stackLeft,
                              double[] stackRight,
                              double[] adjustedStackLeft,
                              double[] adjustedStackRight) {

    int stackIndex = y1 >= 0.0 ? 1 : 0;
    float translatedY = translateValue(
            rangeAxis, dataArea, rangeEdge, y1 + stack1[stackIndex]);
    float translatedStack = translateValue(
            rangeAxis, dataArea, rangeEdge, stack1[stackIndex]);

    createLeftPath(
            left, rangeAxis, dataArea, rangeEdge,
            centerX, leftX, translatedY, translatedStack,
            y0, y1, stackLeft[stackIndex],
            adjustedStackLeft[stackIndex]);

    createRightPath(
            right, rangeAxis, dataArea, rangeEdge,
            centerX, rightX, translatedY, translatedStack,
            y1, y2, stackRight[stackIndex],
            adjustedStackRight[stackIndex]);

    return translatedY;
}

private void createLeftPath(GeneralPath path,
                            ValueAxis rangeAxis,
                            Rectangle2D dataArea,
                            RectangleEdge rangeEdge,
                            float centerX,
                            float leftX,
                            float translatedY,
                            float translatedStack,
                            double previousValue,
                            double value,
                            double averageStack,
                            double adjustedStack) {

    float translatedSideStack = translateValue(
            rangeAxis, dataArea, rangeEdge, adjustedStack);

    if (hasSameSign(previousValue, value)) {
        double sideValue = (previousValue + value) / 2.0 + averageStack;
        float translatedSideValue = translateValue(
                rangeAxis, dataArea, rangeEdge, sideValue);

        path.moveTo(centerX, translatedY);
        path.lineTo(centerX, translatedStack);
        path.lineTo(leftX, translatedSideStack);
        path.lineTo(leftX, translatedSideValue);
    }
    else {
        path.moveTo(centerX, translatedStack);
        path.lineTo(centerX, translatedY);
        path.lineTo(leftX, translatedSideStack);
    }
    path.closePath();
}

private void createRightPath(GeneralPath path,
                             ValueAxis rangeAxis,
                             Rectangle2D dataArea,
                             RectangleEdge rangeEdge,
                             float centerX,
                             float rightX,
                             float translatedY,
                             float translatedStack,
                             double value,
                             double nextValue,
                             double averageStack,
                             double adjustedStack) {

    float translatedSideStack = translateValue(
            rangeAxis, dataArea, rangeEdge, adjustedStack);

    path.moveTo(centerX, translatedStack);
    path.lineTo(centerX, translatedY);

    if (hasSameSign(value, nextValue)) {
        double sideValue = (value + nextValue) / 2.0 + averageStack;
        float translatedSideValue = translateValue(
                rangeAxis, dataArea, rangeEdge, sideValue);
        path.lineTo(rightX, translatedSideValue);
    }

    path.lineTo(rightX, translatedSideStack);
    path.closePath();
}

private boolean hasSameSign(double first, double second) {
    return (first >= 0.0 && second >= 0.0)
            || (first < 0.0 && second < 0.0);
}

private float translateValue(ValueAxis rangeAxis,
                             Rectangle2D dataArea,
                             RectangleEdge rangeEdge,
                             double value) {
    return (float) rangeAxis.valueToJava2D(value, dataArea, rangeEdge);
}

private void drawItemArea(Graphics2D g2,
                          CategoryItemRendererState state,
                          CategoryDataset dataset,
                          int row,
                          int column,
                          GeneralPath left,
                          GeneralPath right) {

    Paint itemPaint = getItemPaint(row, column);
    g2.setPaint(itemPaint);
    g2.fill(left);
    g2.fill(right);

    EntityCollection entities = state.getEntityCollection();
    if (entities != null) {
        GeneralPath entityArea = new GeneralPath(left);
        entityArea.append(right, false);
        addItemEntity(entities, dataset, row, column, entityArea);
    }
}