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
        boolean horizontalInverted
                = isHorizontalAxisInverted(horizontalAxis);

        CellDimensions cell = new CellDimensions();
        Rectangle2D.Double rectangle = new Rectangle2D.Double();

        for (int item = 0; item < x.length; item++) {
            int column = xIndex[item];

            if (columnStarts[column] == item) {
                calculateHorizontalDimensions(cell, item, column,
                        maximumColumn, x, columnStarts, horizontalAxis,
                        dataArea, horizontalInverted);

                if (!calculateFirstVerticalDimensions(cell, item, y,
                        verticalAxis, dataArea)) {
                    continue;
                }
            }
            else if (isEndOfColumn(item, column, x.length, columnStarts)) {
                calculateLastVerticalDimensions(cell, item, y,
                        verticalAxis, dataArea);
            }
            else {
                calculateMiddleVerticalDimensions(cell, item, y,
                        verticalAxis, dataArea);
            }

            positionVerticalCell(cell, verticalInverted);
            rectangle.setRect(cell.x, cell.y, cell.width, cell.height);

            fillCell(g2, rectangle, zValues[item], colorBar);
            addEntity(entities, rectangle, data, item);
            updateCrosshair(plot, crosshairState, x[item], y[item],
                    cell.x, cell.y);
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

private boolean isHorizontalAxisInverted(ValueAxis axis) {
    return axis instanceof NumberAxis
            && ((NumberAxis) axis).isInverted();
}

private void calculateHorizontalDimensions(CellDimensions cell,
                                           int item,
                                           int column,
                                           int maximumColumn,
                                           double[] x,
                                           int[] columnStarts,
                                           ValueAxis axis,
                                           Rectangle2D dataArea,
                                           boolean inverted) {

    cell.x = axis.valueToJava2D(x[item], dataArea, RectangleEdge.BOTTOM);

    if (column == 0) {
        double nextX = axis.valueToJava2D(
                x[columnStarts[column + 1]], dataArea,
                RectangleEdge.BOTTOM);
        cell.previousHalfWidth = 0.0;
        cell.nextHalfWidth = halfDistance(cell.x, nextX);
    }
    else if (column == maximumColumn) {
        double previousX = axis.valueToJava2D(
                x[columnStarts[column - 1]], dataArea,
                RectangleEdge.BOTTOM);
        cell.previousHalfWidth = halfDistance(cell.x, previousX);
        cell.nextHalfWidth = 0.0;
    }
    else {
        double nextX = axis.valueToJava2D(
                x[columnStarts[column + 1]], dataArea,
                RectangleEdge.BOTTOM);
        cell.previousHalfWidth = cell.nextHalfWidth;
        cell.nextHalfWidth = halfDistance(cell.x, nextX);
    }

    if (inverted) {
        cell.x -= cell.nextHalfWidth;
    }
    else {
        cell.x -= cell.previousHalfWidth;
    }
    cell.width = cell.previousHalfWidth + cell.nextHalfWidth;
}

private boolean calculateFirstVerticalDimensions(CellDimensions cell,
                                                 int item,
                                                 double[] y,
                                                 ValueAxis axis,
                                                 Rectangle2D dataArea) {

    cell.y = axis.valueToJava2D(y[item], dataArea, RectangleEdge.LEFT);
    if (item + 1 == y.length) {
        return false;
    }

    double nextY = axis.valueToJava2D(
            y[item + 1], dataArea, RectangleEdge.LEFT);
    cell.previousHalfHeight = 0.0;
    cell.nextHalfHeight = halfDistance(cell.y, nextY);
    return true;
}

private void calculateLastVerticalDimensions(CellDimensions cell,
                                             int item,
                                             double[] y,
                                             ValueAxis axis,
                                             Rectangle2D dataArea) {

    cell.y = axis.valueToJava2D(y[item], dataArea, RectangleEdge.LEFT);
    double previousY = axis.valueToJava2D(
            y[item - 1], dataArea, RectangleEdge.LEFT);
    cell.previousHalfHeight = halfDistance(cell.y, previousY);
    cell.nextHalfHeight = 0.0;
}

private void calculateMiddleVerticalDimensions(CellDimensions cell,
                                               int item,
                                               double[] y,
                                               ValueAxis axis,
                                               Rectangle2D dataArea) {

    cell.y = axis.valueToJava2D(y[item], dataArea, RectangleEdge.LEFT);
    double nextY = axis.valueToJava2D(
            y[item + 1], dataArea, RectangleEdge.LEFT);
    cell.previousHalfHeight = cell.nextHalfHeight;
    cell.nextHalfHeight = halfDistance(cell.y, nextY);
}

private boolean isEndOfColumn(int item,
                              int column,
                              int itemCount,
                              int[] columnStarts) {

    return (column < columnStarts.length - 1
            && columnStarts[column + 1] - 1 == item)
            || item == itemCount - 1;
}

private void positionVerticalCell(CellDimensions cell, boolean inverted) {
    if (inverted) {
        cell.y -= cell.previousHalfHeight;
    }
    else {
        cell.y -= cell.nextHalfHeight;
    }
    cell.height = cell.previousHalfHeight + cell.nextHalfHeight;
}

private double halfDistance(double first, double second) {
    return Math.abs(0.5 * (first - second));
}

private void fillCell(Graphics2D g2,
                      Rectangle2D rectangle,
                      Number zValue,
                      ColorBar colorBar) {

    Paint paint = null;
    if (zValue != null) {
        paint = colorBar.getPaint(zValue.doubleValue());
    }
    else if (this.missingPaint != null) {
        paint = this.missingPaint;
    }

    if (paint != null) {
        g2.setPaint(paint);
        g2.fill(rectangle);
    }
}

private void addEntity(EntityCollection entities,
                       Rectangle2D.Double rectangle,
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
            (Rectangle2D.Double) rectangle.clone(), toolTip, null);
    entity.setIndex(item);
    entities.add(entity);
}

private void updateCrosshair(ContourPlot plot,
                             CrosshairState crosshairState,
                             double x,
                             double y,
                             double translatedX,
                             double translatedY) {

    if (plot.isDomainCrosshairLockedOnData()) {
        if (plot.isRangeCrosshairLockedOnData()) {
            crosshairState.updateCrosshairPoint(
                    x, y, translatedX, translatedY,
                    PlotOrientation.VERTICAL);
        }
        else {
            crosshairState.updateCrosshairX(translatedX);
        }
    }
    else if (plot.isRangeCrosshairLockedOnData()) {
        crosshairState.updateCrosshairY(translatedY);
    }
}

private static class CellDimensions {

    private double x;
    private double y;
    private double width;
    private double height;
    private double previousHalfWidth;
    private double nextHalfWidth;
    private double previousHalfHeight;
    private double nextHalfHeight;
}