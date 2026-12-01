public void contourRenderer(Graphics2D g2,
                            Rectangle2D dataArea,
                            PlotRenderingInfo info,
                            ContourPlot plot,
                            ValueAxis horizontalAxis,
                            ValueAxis verticalAxis,
                            ColorBar colorBar,
                            ContourDataset data,
                            CrosshairState crosshairState) {

    EntityCollection entities = getEntityCollection(info);
    Object antiAlias = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);

    try {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_OFF);

        Number[] xValues = data.getXValues();
        Number[] yValues = data.getYValues();
        Number[] zValues = data.getZValues();
        double[] x = toDoubleArray(xValues);
        double[] y = toDoubleArray(yValues);

        int[] xIndex = data.indexX();
        int[] columnStarts = data.getXIndices();
        int maximumColumn = xIndex[xIndex.length - 1];

        boolean verticalInverted
                = ((NumberAxis) verticalAxis).isInverted();
        boolean horizontalInverted = isInverted(horizontalAxis);

        ContourRenderingState state = new ContourRenderingState();

        for (int item = 0; item < x.length; item++) {
            if (!updateCellBounds(state, item, x, y, xIndex,
                    columnStarts, maximumColumn, dataArea,
                    horizontalAxis, verticalAxis, horizontalInverted,
                    verticalInverted)) {
                continue;
            }

            paintCell(g2, state.rectangle, zValues[item], colorBar);
            addEntity(entities, state.rectangle, data, item);
            updateCrosshairs(plot, crosshairState, x[item], y[item],
                    state.transformedX, state.transformedY);
        }
    }
    finally {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, antiAlias);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    if (info == null) {
        return null;
    }
    return info.getOwner().getEntityCollection();
}

private double[] toDoubleArray(Number[] values) {
    double[] result = new double[values.length];
    for (int i = 0; i < values.length; i++) {
        result[i] = values[i].doubleValue();
    }
    return result;
}

private boolean isInverted(ValueAxis axis) {
    return axis instanceof NumberAxis
            && ((NumberAxis) axis).isInverted();
}

private boolean updateCellBounds(ContourRenderingState state,
                                 int item,
                                 double[] x,
                                 double[] y,
                                 int[] xIndex,
                                 int[] columnStarts,
                                 int maximumColumn,
                                 Rectangle2D dataArea,
                                 ValueAxis horizontalAxis,
                                 ValueAxis verticalAxis,
                                 boolean horizontalInverted,
                                 boolean verticalInverted) {

    int column = xIndex[item];

    if (columnStarts[column] == item) {
        updateColumnBounds(state, item, column, maximumColumn, x,
                columnStarts, dataArea, horizontalAxis, horizontalInverted);

        state.transformedY = verticalAxis.valueToJava2D(
                y[item], dataArea, RectangleEdge.LEFT);
        state.previousY = state.transformedY;

        if (item + 1 == y.length) {
            return false;
        }

        state.nextY = verticalAxis.valueToJava2D(
                y[item + 1], dataArea, RectangleEdge.LEFT);
        state.previousYDistance = Math.abs(
                0.5 * (state.transformedY - state.previousY));
        state.nextYDistance = Math.abs(
                0.5 * (state.transformedY - state.nextY));
    }
    else if (isEndOfColumn(item, column, x.length, columnStarts)) {
        state.transformedY = verticalAxis.valueToJava2D(
                y[item], dataArea, RectangleEdge.LEFT);
        state.previousY = verticalAxis.valueToJava2D(
                y[item - 1], dataArea, RectangleEdge.LEFT);
        state.nextY = state.transformedY;
        state.previousYDistance = Math.abs(
                0.5 * (state.transformedY - state.previousY));
        state.nextYDistance = Math.abs(
                0.5 * (state.transformedY - state.nextY));
    }
    else {
        state.transformedY = verticalAxis.valueToJava2D(
                y[item], dataArea, RectangleEdge.LEFT);
        state.nextY = verticalAxis.valueToJava2D(
                y[item + 1], dataArea, RectangleEdge.LEFT);
        state.previousYDistance = state.nextYDistance;
        state.nextYDistance = Math.abs(
                0.5 * (state.transformedY - state.nextY));
    }

    if (verticalInverted) {
        state.transformedY -= state.previousYDistance;
    }
    else {
        state.transformedY -= state.nextYDistance;
    }

    double height = state.previousYDistance + state.nextYDistance;
    state.rectangle.setRect(state.transformedX, state.transformedY,
            state.width, height);
    return true;
}

private void updateColumnBounds(ContourRenderingState state,
                                int item,
                                int column,
                                int maximumColumn,
                                double[] x,
                                int[] columnStarts,
                                Rectangle2D dataArea,
                                ValueAxis horizontalAxis,
                                boolean horizontalInverted) {

    state.transformedX = horizontalAxis.valueToJava2D(
            x[item], dataArea, RectangleEdge.BOTTOM);

    if (column == 0) {
        state.previousX = state.transformedX;
        state.nextX = horizontalAxis.valueToJava2D(
                x[columnStarts[column + 1]], dataArea,
                RectangleEdge.BOTTOM);
        state.previousXDistance = Math.abs(
                0.5 * (state.transformedX - state.previousX));
        state.nextXDistance = Math.abs(
                0.5 * (state.transformedX - state.nextX));
    }
    else if (column == maximumColumn) {
        state.previousX = horizontalAxis.valueToJava2D(
                x[columnStarts[column - 1]], dataArea,
                RectangleEdge.BOTTOM);
        state.nextX = state.transformedX;
        state.previousXDistance = Math.abs(
                0.5 * (state.transformedX - state.previousX));
        state.nextXDistance = Math.abs(
                0.5 * (state.transformedX - state.nextX));
    }
    else {
        state.nextX = horizontalAxis.valueToJava2D(
                x[columnStarts[column + 1]], dataArea,
                RectangleEdge.BOTTOM);
        state.previousXDistance = state.nextXDistance;
        state.nextXDistance = Math.abs(
                0.5 * (state.transformedX - state.nextX));
    }

    if (horizontalInverted) {
        state.transformedX -= state.nextXDistance;
    }
    else {
        state.transformedX -= state.previousXDistance;
    }

    state.width = state.previousXDistance + state.nextXDistance;
}

private boolean isEndOfColumn(int item,
                              int column,
                              int itemCount,
                              int[] columnStarts) {
    return item == itemCount - 1
            || (column < columnStarts.length - 1
            && columnStarts[column + 1] - 1 == item);
}

private void paintCell(Graphics2D g2,
                       Rectangle2D rectangle,
                       Number zValue,
                       ColorBar colorBar) {
    if (zValue != null) {
        g2.setPaint(colorBar.getPaint(zValue.doubleValue()));
        g2.fill(rectangle);
    }
    else if (this.missingPaint != null) {
        g2.setPaint(this.missingPaint);
        g2.fill(rectangle);
    }
}

private void addEntity(EntityCollection entities,
                       Rectangle2D.Double entityArea,
                       ContourDataset data,
                       int item) {
    if (entities == null) {
        return;
    }

    String toolTip = "";
    if (getToolTipGenerator() != null) {
        toolTip = this.toolTipGenerator.generateToolTip(data, item);
    }

    ContourEntity entity = new ContourEntity(
            (Rectangle2D.Double) entityArea.clone(), toolTip, null);
    entity.setIndex(item);
    entities.add(entity);
}

private void updateCrosshairs(ContourPlot plot,
                              CrosshairState crosshairState,
                              double x,
                              double y,
                              double transformedX,
                              double transformedY) {
    if (plot.isDomainCrosshairLockedOnData()) {
        if (plot.isRangeCrosshairLockedOnData()) {
            crosshairState.updateCrosshairPoint(
                    x, y, transformedX, transformedY,
                    PlotOrientation.VERTICAL);
        }
        else {
            crosshairState.updateCrosshairX(transformedX);
        }
    }
    else if (plot.isRangeCrosshairLockedOnData()) {
        crosshairState.updateCrosshairY(transformedY);
    }
}

private static class ContourRenderingState {
    private final Rectangle2D.Double rectangle
            = new Rectangle2D.Double();

    private double transformedX;
    private double previousX;
    private double nextX;
    private double previousXDistance;
    private double nextXDistance;
    private double width;

    private double transformedY;
    private double previousY;
    private double nextY;
    private double previousYDistance;
    private double nextYDistance;
}