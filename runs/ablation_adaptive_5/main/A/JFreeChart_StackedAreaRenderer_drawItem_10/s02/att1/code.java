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

    ItemPoint previous = createItemPoint(
            dataset, row, previousColumn, visibleSeries);
    ItemPoint current = createItemPoint(
            dataset, row, column, visibleSeries);
    ItemPoint next = createItemPoint(
            dataset, row, nextColumn, visibleSeries);

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    int columnCount = getColumnCount();

    float centerX = (float) domainAxis.getCategoryMiddle(
            column, columnCount, dataArea, domainEdge);
    float leftX = (float) domainAxis.getCategoryStart(
            column, columnCount, dataArea, domainEdge);
    float rightX = (float) domainAxis.getCategoryEnd(
            column, columnCount, dataArea, domainEdge);

    double[] leftStack = averageStackValues(
            previous.stack, current.stack);
    double[] rightStack = averageStackValues(
            current.stack, next.stack);
    double[] adjustedLeftStack = adjustedStackValues(
            previous.stack, current.stack);
    double[] adjustedRightStack = adjustedStackValues(
            current.stack, next.stack);

    boolean currentIsPositive = current.value >= 0.0;
    int stackIndex = currentIsPositive ? 1 : 0;
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();

    float translatedValue = translate(
            rangeAxis,
            current.value + current.stack[stackIndex],
            dataArea,
            rangeEdge);
    float translatedStack = translate(
            rangeAxis,
            current.stack[stackIndex],
            dataArea,
            rangeEdge);
    float translatedLeftStack = translate(
            rangeAxis,
            adjustedLeftStack[stackIndex],
            dataArea,
            rangeEdge);
    float translatedRightStack = translate(
            rangeAxis,
            adjustedRightStack[stackIndex],
            dataArea,
            rangeEdge);

    boolean previousHasSameSign =
            (previous.value >= 0.0) == currentIsPositive;
    boolean nextHasSameSign =
            (next.value >= 0.0) == currentIsPositive;

    float translatedLeftValue = translatedLeftStack;
    if (previousHasSameSign) {
        double leftValue = (previous.value + current.value) / 2.0
                + leftStack[stackIndex];
        translatedLeftValue = translate(
                rangeAxis, leftValue, dataArea, rangeEdge);
    }

    float translatedRightValue = translatedRightStack;
    if (nextHasSameSign) {
        double rightValue = (current.value + next.value) / 2.0
                + rightStack[stackIndex];
        translatedRightValue = translate(
                rangeAxis, rightValue, dataArea, rangeEdge);
    }

    GeneralPath left = createSidePath(
            true,
            previousHasSameSign,
            centerX,
            leftX,
            translatedValue,
            translatedStack,
            translatedLeftValue,
            translatedLeftStack);

    GeneralPath right = createSidePath(
            false,
            nextHasSameSign,
            centerX,
            rightX,
            translatedValue,
            translatedStack,
            translatedRightValue,
            translatedRightStack);

    if (pass == 0) {
        g2.setPaint(getItemPaint(row, column));
        g2.fill(left);
        g2.fill(right);

        EntityCollection entities = state.getEntityCollection();
        if (entities != null) {
            GeneralPath entityArea = new GeneralPath(left);
            entityArea.append(right, false);
            addItemEntity(
                    entities, dataset, row, column, entityArea);
        }
    } else if (pass == 1) {
        drawItemLabel(
                g2,
                plot.getOrientation(),
                dataset,
                row,
                column,
                centerX,
                translatedValue,
                current.value < 0.0);
    }
}

private ItemPoint createItemPoint(CategoryDataset dataset,
                                  int row,
                                  int column,
                                  int[] visibleSeries) {
    double value = getItemValue(dataset, row, column, visibleSeries);
    double[] stack = getStackValues(
            dataset, row, column, visibleSeries);
    return new ItemPoint(value, stack);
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
        result /= total;
    }
    return result;
}

private static float translate(ValueAxis axis,
                               double value,
                               Rectangle2D dataArea,
                               RectangleEdge edge) {
    return (float) axis.valueToJava2D(value, dataArea, edge);
}

private static GeneralPath createSidePath(boolean leftSide,
                                          boolean sameSign,
                                          float centerX,
                                          float edgeX,
                                          float centerValueY,
                                          float centerStackY,
                                          float edgeValueY,
                                          float edgeStackY) {
    GeneralPath path = new GeneralPath();

    if (!sameSign) {
        path.moveTo(centerX, centerStackY);
        path.lineTo(centerX, centerValueY);
        path.lineTo(edgeX, edgeStackY);
        path.closePath();
        return path;
    }

    if (leftSide) {
        path.moveTo(centerX, centerValueY);
        path.lineTo(centerX, centerStackY);
        path.lineTo(edgeX, edgeStackY);
        path.lineTo(edgeX, edgeValueY);
    } else {
        path.moveTo(centerX, centerStackY);
        path.lineTo(centerX, centerValueY);
        path.lineTo(edgeX, edgeValueY);
        path.lineTo(edgeX, edgeStackY);
    }

    path.closePath();
    return path;
}

private static final class ItemPoint {

    private final double value;
    private final double[] stack;

    private ItemPoint(double value, double[] stack) {
        this.value = value;
        this.stack = stack;
    }
}