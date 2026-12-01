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

        Number[] xNumbers = data.getXValues();
        Number[] yNumbers = data.getYValues();
        Number[] zNumbers = data.getZValues();
        double[] xValues = toDoubleArray(xNumbers);
        double[] yValues = toDoubleArray(yNumbers);

        CellGeometry geometry = new CellGeometry(
                horizontalAxis, verticalAxis, dataArea, data,
                xValues, yValues);

        Rectangle2D.Double cell = new Rectangle2D.Double();

        for (int item = 0; item < xValues.length; item++) {
            if (!geometry.update(item)) {
                continue;
            }

            cell.setRect(geometry.x, geometry.y,
                    geometry.width, geometry.height);

            fillContourCell(g2, cell, zNumbers[item], colorBar);
            addContourEntity(entities, cell, data, item);
            updateCrosshairs(plot, crosshairState,
                    xValues[item], yValues[item],
                    geometry.x, geometry.y);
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

private void fillContourCell(Graphics2D g2,
                             Rectangle2D cell,
                             Number zValue,
                             ColorBar colorBar) {
    Paint paint = null;

    if (zValue != null) {
        paint = colorBar.getPaint(zValue.doubleValue());
    }
    else {
        paint = this.missingPaint;
    }

    if (paint != null) {
        g2.setPaint(paint);
        g2.fill(cell);
    }
}

private void addContourEntity(EntityCollection entities,
                              Rectangle2D.Double cell,
                              ContourDataset data,
                              int item) {
    if (entities == null) {
        return;
    }

    String toolTip = "";
    ContourToolTipGenerator generator = getToolTipGenerator();
    if (generator != null) {
        toolTip = generator.generateToolTip(data, item);
    }

    ContourEntity entity = new ContourEntity(
            (Rectangle2D.Double) cell.clone(), toolTip, null);
    entity.setIndex(item);
    entities.add(entity);
}

private void updateCrosshairs(ContourPlot plot,
                              CrosshairState crosshairState,
                              double dataX,
                              double dataY,
                              double java2DX,
                              double java2DY) {
    if (plot.isDomainCrosshairLockedOnData()) {
        if (plot.isRangeCrosshairLockedOnData()) {
            crosshairState.updateCrosshairPoint(
                    dataX, dataY, java2DX, java2DY,
                    PlotOrientation.VERTICAL);
        }
        else {
            crosshairState.updateCrosshairX(java2DX);
        }
    }
    else if (plot.isRangeCrosshairLockedOnData()) {
        crosshairState.updateCrosshairY(java2DY);
    }
}

private static class CellGeometry {

    private final ValueAxis horizontalAxis;
    private final ValueAxis verticalAxis;
    private final Rectangle2D dataArea;
    private final double[] xValues;
    private final double[] yValues;
    private final int[] xIndex;
    private final int[] columnStarts;
    private final int maximumColumn;
    private final boolean horizontalInverted;
    private final boolean verticalInverted;

    private double x;
    private double y;
    private double width;
    private double height;

    private double previousHalfWidth;
    private double nextHalfWidth;
    private double previousHalfHeight;
    private double nextHalfHeight;

    CellGeometry(ValueAxis horizontalAxis,
                 ValueAxis verticalAxis,
                 Rectangle2D dataArea,
                 ContourDataset data,
                 double[] xValues,
                 double[] yValues) {
        this.horizontalAxis = horizontalAxis;
        this.verticalAxis = verticalAxis;
        this.dataArea = dataArea;
        this.xValues = xValues;
        this.yValues = yValues;
        this.xIndex = data.indexX();
        this.columnStarts = data.getXIndices();
        this.maximumColumn = this.xIndex[this.xIndex.length - 1];
        this.horizontalInverted = isInverted(horizontalAxis);
        this.verticalInverted = ((NumberAxis) verticalAxis).isInverted();
    }

    boolean update(int item) {
        int column = this.xIndex[item];

        if (isFirstItemInColumn(item, column)) {
            updateHorizontalGeometry(item, column);
            if (!initializeVerticalGeometry(item)) {
                return false;
            }
        }
        else if (isLastItemInColumn(item, column)) {
            updateLastVerticalGeometry(item);
        }
        else {
            updateMiddleVerticalGeometry(item);
        }

        positionVerticalCell();
        return true;
    }

    private boolean isFirstItemInColumn(int item, int column) {
        return this.columnStarts[column] == item;
    }

    private boolean isLastItemInColumn(int item, int column) {
        return (column < this.columnStarts.length - 1
                && this.columnStarts[column + 1] - 1 == item)
                || item == this.xValues.length - 1;
    }

    private void updateHorizontalGeometry(int item, int column) {
        double center = toHorizontalJava2D(this.xValues[item]);

        if (column == 0) {
            this.previousHalfWidth = 0.0;
            this.nextHalfWidth = halfDistance(center,
                    toHorizontalJava2D(
                            this.xValues[this.columnStarts[column + 1]]));
        }
        else if (column == this.maximumColumn) {
            this.previousHalfWidth = halfDistance(center,
                    toHorizontalJava2D(
                            this.xValues[this.columnStarts[column - 1]]));
            this.nextHalfWidth = 0.0;
        }
        else {
            this.previousHalfWidth = this.nextHalfWidth;
            this.nextHalfWidth = halfDistance(center,
                    toHorizontalJava2D(
                            this.xValues[this.columnStarts[column + 1]]));
        }

        this.x = center - (this.horizontalInverted
                ? this.nextHalfWidth : this.previousHalfWidth);
        this.width = this.previousHalfWidth + this.nextHalfWidth;
    }

    private boolean initializeVerticalGeometry(int item) {
        this.y = toVerticalJava2D(this.yValues[item]);
        this.previousHalfHeight = 0.0;

        if (item + 1 == this.yValues.length) {
            return false;
        }

        this.nextHalfHeight = halfDistance(this.y,
                toVerticalJava2D(this.yValues[item + 1]));
        return true;
    }

    private void updateLastVerticalGeometry(int item) {
        this.y = toVerticalJava2D(this.yValues[item]);
        this.previousHalfHeight = halfDistance(this.y,
                toVerticalJava2D(this.yValues[item - 1]));
        this.nextHalfHeight = 0.0;
    }

    private void updateMiddleVerticalGeometry(int item) {
        this.y = toVerticalJava2D(this.yValues[item]);
        this.previousHalfHeight = this.nextHalfHeight;
        this.nextHalfHeight = halfDistance(this.y,
                toVerticalJava2D(this.yValues[item + 1]));
    }

    private void positionVerticalCell() {
        this.y -= this.verticalInverted
                ? this.previousHalfHeight : this.nextHalfHeight;
        this.height = this.previousHalfHeight + this.nextHalfHeight;
    }

    private double toHorizontalJava2D(double value) {
        return this.horizontalAxis.valueToJava2D(
                value, this.dataArea, RectangleEdge.BOTTOM);
    }

    private double toVerticalJava2D(double value) {
        return this.verticalAxis.valueToJava2D(
                value, this.dataArea, RectangleEdge.LEFT);
    }

    private double halfDistance(double first, double second) {
        return Math.abs(0.5 * (first - second));
    }

    private static boolean isInverted(ValueAxis axis) {
        return axis instanceof NumberAxis
                && ((NumberAxis) axis).isInverted();
    }
}