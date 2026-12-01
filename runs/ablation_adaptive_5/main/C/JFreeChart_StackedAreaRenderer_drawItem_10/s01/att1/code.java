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
    int itemCount = dataset.getColumnCount();
    int previousColumn = Math.max(column - 1, 0);
    int nextColumn = Math.min(column + 1, itemCount - 1);

    double y0 = getStackedItemValue(dataset, row, previousColumn,
            visibleSeries);
    double y1 = getStackedItemValue(dataset, row, column, visibleSeries);
    double y2 = getStackedItemValue(dataset, row, nextColumn, visibleSeries);

    double[] stack0 = getStackValues(dataset, row, previousColumn,
            visibleSeries);
    double[] stack1 = getStackValues(dataset, row, column, visibleSeries);
    double[] stack2 = getStackValues(dataset, row, nextColumn,
            visibleSeries);

    double[] stackLeft = averageStackValues(stack0, stack1);
    double[] stackRight = averageStackValues(stack1, stack2);
    double[] adjustedStackLeft = adjustedStackValues(stack0, stack1);
    double[] adjustedStackRight = adjustedStackValues(stack1, stack2);

    RectangleEdge domainEdge = plot.getDomainAxisEdge();
    double x = domainAxis.getCategoryMiddle(column, getColumnCount(),
            dataArea, domainEdge);
    double leftX = domainAxis.getCategoryStart(column, getColumnCount(),
            dataArea, domainEdge);
    double rightX = domainAxis.getCategoryEnd(column, getColumnCount(),
            dataArea, domainEdge);

    int stackIndex = y1 >= 0.0 ? 1 : 0;
    RectangleEdge rangeEdge = plot.getRangeAxisEdge();

    float translatedY = translateValue(rangeAxis,
            y1 + stack1[stackIndex], dataArea, rangeEdge);
    float translatedStack = translateValue(rangeAxis, stack1[stackIndex],
            dataArea, rangeEdge);

    GeneralPath left = createAreaSide(rangeAxis, dataArea, rangeEdge,
            true, x, leftX, y1, y0, translatedY, translatedStack,
            stackLeft[stackIndex], adjustedStackLeft[stackIndex]);

    GeneralPath right = createAreaSide(rangeAxis, dataArea, rangeEdge,
            false, x, rightX, y1, y2, translatedY, translatedStack,
            stackRight[stackIndex], adjustedStackRight[stackIndex]);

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
                x, translatedY, y1 < 0.0);
    }
}

private double getStackedItemValue(CategoryDataset dataset,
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
                                   boolean leftSide,
                                   double x,
                                   double sideX,
                                   double value,
                                   double adjacentValue,
                                   float translatedY,
                                   float translatedStack,
                                   double averageStack,
                                   double adjustedStack) {

    float translatedSideStack = translateValue(rangeAxis, adjustedStack,
            dataArea, rangeEdge);
    boolean sameSide = (value >= 0.0) == (adjacentValue >= 0.0);

    GeneralPath area = new GeneralPath();

    if (leftSide && sameSide) {
        area.moveTo((float) x, translatedY);
        area.lineTo((float) x, translatedStack);
    }
    else {
        area.moveTo((float) x, translatedStack);
        area.lineTo((float) x, translatedY);
    }

    if (sameSide) {
        double sideValue = (value + adjacentValue) / 2.0 + averageStack;
        float translatedSideValue = translateValue(rangeAxis, sideValue,
                dataArea, rangeEdge);

        if (leftSide) {
            area.lineTo((float) sideX, translatedSideStack);
            area.lineTo((float) sideX, translatedSideValue);
        }
        else {
            area.lineTo((float) sideX, translatedSideValue);
            area.lineTo((float) sideX, translatedSideStack);
        }
    }
    else {
        area.lineTo((float) sideX, translatedSideStack);
    }

    area.closePath();
    return area;
}

private float translateValue(ValueAxis axis,
                             double value,
                             Rectangle2D dataArea,
                             RectangleEdge edge) {
    return (float) axis.valueToJava2D(value, dataArea, edge);
}