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

    StackPoint previous = createStackPoint(
            dataset, row, previousColumn, visibleSeries);
    StackPoint current = createStackPoint(
            dataset, row, column, visibleSeries);
    StackPoint next = createStackPoint(
            dataset, row, nextColumn, visibleSeries);

    double centerX = domainAxis.getCategoryMiddle(
            column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    double leftX = domainAxis.getCategoryStart(
            column, getColumnCount(), dataArea, plot.getDomainAxisEdge());
    double rightX = domainAxis.getCategoryEnd(
            column, getColumnCount(), dataArea, plot.getDomainAxisEdge());

    ItemGeometry geometry = createItemGeometry(
            rangeAxis,
            dataArea,
            plot.getRangeAxisEdge(),
            previous,
            current,
            next,
            centerX,
            leftX,
            rightX);

    if (pass == 0) {
        drawItemArea(g2, state.getEntityCollection(), dataset, row, column,
                geometry);
    } else if (pass == 1) {
        drawItemLabel(g2, plot.getOrientation(), dataset, row, column,
                centerX, geometry.translatedValue, current.value < 0.0);
    }
}

private StackPoint createStackPoint(CategoryDataset dataset,
                                    int row,
                                    int column,
                                    int[] visibleSeries) {
    Number value = dataset.getValue(row, column);
    double itemValue = value != null ? value.doubleValue() : 0.0;

    if (renderAsPercentages) {
        double total = DataUtilities.calculateColumnTotal(
                dataset, column, visibleSeries);
        itemValue /= total;
    }

    return new StackPoint(
            itemValue,
            getStackValues(dataset, row, column, visibleSeries));
}

private ItemGeometry createItemGeometry(ValueAxis rangeAxis,
                                        Rectangle2D dataArea,
                                        RectangleEdge edge,
                                        StackPoint previous,
                                        StackPoint current,
                                        StackPoint next,
                                        double centerX,
                                        double leftX,
                                        double rightX) {

    int stackIndex = current.value >= 0.0 ? 1 : 0;
    double[] leftStack = averageStackValues(previous.stack, current.stack);
    double[] rightStack = averageStackValues(current.stack, next.stack);
    double[] adjustedLeftStack =
            adjustedStackValues(previous.stack, current.stack);
    double[] adjustedRightStack =
            adjustedStackValues(current.stack, next.stack);

    float translatedValue = translate(
            rangeAxis,
            current.value + current.stack[stackIndex],
            dataArea,
            edge);
    float translatedStack = translate(
            rangeAxis, current.stack[stackIndex], dataArea, edge);

    GeneralPath left = createSidePath(
            rangeAxis,
            dataArea,
            edge,
            centerX,
            leftX,
            translatedValue,
            translatedStack,
            adjustedLeftStack[stackIndex],
            leftStack[stackIndex],
            current.value,
            previous.value,
            true);

    GeneralPath right = createSidePath(
            rangeAxis,
            dataArea,
            edge,
            centerX,
            rightX,
            translatedValue,
            translatedStack,
            adjustedRightStack[stackIndex],
            rightStack[stackIndex],
            current.value,
            next.value,
            false);

    return new ItemGeometry(left, right, translatedValue);
}

private GeneralPath createSidePath(ValueAxis rangeAxis,
                                   Rectangle2D dataArea,
                                   RectangleEdge edge,
                                   double centerX,
                                   double sideX,
                                   float translatedValue,
                                   float translatedStack,
                                   double adjustedSideStack,
                                   double averagedSideStack,
                                   double currentValue,
                                   double adjacentValue,
                                   boolean leftSide) {

    float translatedSideStack = translate(
            rangeAxis, adjustedSideStack, dataArea, edge);
    boolean sameSign = hasSameSign(currentValue, adjacentValue);

    GeneralPath path = new GeneralPath();

    if (!sameSign) {
        path.moveTo((float) centerX, translatedStack);
        path.lineTo((float) centerX, translatedValue);
        path.lineTo((float) sideX, translatedSideStack);
        path.closePath();
        return path;
    }

    double sideValue = (currentValue + adjacentValue) / 2.0
            + averagedSideStack;
    float translatedSideValue = translate(
            rangeAxis, sideValue, dataArea, edge);

    if (leftSide) {
        path.moveTo((float) centerX, translatedValue);
        path.lineTo((float) centerX, translatedStack);
        path.lineTo((float) sideX, translatedSideStack);
        path.lineTo((float) sideX, translatedSideValue);
    } else {
        path.moveTo((float) centerX, translatedStack);
        path.lineTo((float) centerX, translatedValue);
        path.lineTo((float) sideX, translatedSideValue);
        path.lineTo((float) sideX, translatedSideStack);
    }

    path.closePath();
    return path;
}

private boolean hasSameSign(double first, double second) {
    return (first >= 0.0) == (second >= 0.0);
}

private float translate(ValueAxis rangeAxis,
                        double value,
                        Rectangle2D dataArea,
                        RectangleEdge edge) {
    return (float) rangeAxis.valueToJava2D(value, dataArea, edge);
}

private void drawItemArea(Graphics2D g2,
                          EntityCollection entities,
                          CategoryDataset dataset,
                          int row,
                          int column,
                          ItemGeometry geometry) {

    g2.setPaint(getItemPaint(row, column));
    g2.fill(geometry.left);
    g2.fill(geometry.right);

    if (entities != null) {
        GeneralPath entityArea = new GeneralPath(geometry.left);
        entityArea.append(geometry.right, false);
        addItemEntity(entities, dataset, row, column, entityArea);
    }
}

private static final class StackPoint {

    private final double value;
    private final double[] stack;

    private StackPoint(double value, double[] stack) {
        this.value = value;
        this.stack = stack;
    }
}

private static final class ItemGeometry {

    private final GeneralPath left;
    private final GeneralPath right;
    private final float translatedValue;

    private ItemGeometry(GeneralPath left,
                         GeneralPath right,
                         float translatedValue) {
        this.left = left;
        this.right = right;
        this.translatedValue = translatedValue;
    }
}