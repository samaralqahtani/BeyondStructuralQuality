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

        Number[] zValues = data.getZValues();
        CellGeometry geometry = new CellGeometry(
                data, horizontalAxis, verticalAxis, dataArea);

        for (int item = 0; item < geometry.getItemCount(); item++) {
            if (!geometry.update(item)) {
                continue;
            }

            Rectangle2D.Double cell = geometry.getCell();
            drawContourCell(g2, cell, zValues[item], colorBar);
            addContourEntity(entities, cell, data, item);
            updateCrosshair(plot, crosshairState, geometry, item);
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

private void drawContourCell(Graphics2D g2,
                             Rectangle2D.Double cell,
                             Number zValue,
                             ColorBar colorBar) {
    Paint paint = this.missingPaint;
    if (zValue != null) {
        paint = colorBar.getPaint(zValue.doubleValue());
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

    Rectangle2D.Double entityArea
            = (Rectangle2D.Double) cell.clone();
    ContourEntity entity = new ContourEntity(entityArea, toolTip, null);
    entity.setIndex(item);
    entities.add(entity);
}

private void updateCrosshair(ContourPlot plot,
                             CrosshairState crosshairState,
                             CellGeometry geometry,
                             int item) {
    boolean domainLocked = plot.isDomainCrosshairLockedOnData();
    boolean rangeLocked = plot.isRangeCrosshairLockedOnData();

    if (domainLocked && rangeLocked) {
        crosshairState.updateCrosshairPoint(
                geometry.getX(item),
                geometry.getY(item),
                geometry.getTranslatedX(),
                geometry.getTranslatedY(),
                PlotOrientation.VERTICAL);
    }
    else if (domainLocked) {
        crosshairState.updateCrosshairX(geometry.getTranslatedX());
    }
    else if (rangeLocked) {
        crosshairState.updateCrosshairY(geometry.getTranslatedY());
    }
}

private static final class CellGeometry {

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
    private final Rectangle2D.Double cell;

    private double translatedX;
    private double translatedY;
    private double previousHalfWidth;
    private double nextHalfWidth;
    private double previousHalfHeight;
    private double nextHalfHeight;

    CellGeometry(ContourDataset data,
                 ValueAxis horizontalAxis,
                 ValueAxis verticalAxis,
                 Rectangle2D dataArea) {
        this.horizontalAxis = horizontalAxis;
        this.verticalAxis = verticalAxis;
        this.dataArea = dataArea;
        this.xValues = toPrimitiveArray(data.getXValues());
        this.yValues = toPrimitiveArray(data.getYValues());
        this.xIndex = data.indexX();
        this.columnStarts = data.getXIndices();
        this.maximumColumn = this.xIndex[this.xIndex.length - 1];
        this.horizontalInverted = horizontalAxis instanceof NumberAxis
                && ((NumberAxis) horizontalAxis).isInverted();
        this.verticalInverted = ((NumberAxis) verticalAxis).isInverted();
        this.cell = new Rectangle2D.Double();
    }

    int getItemCount() {
        return this.xValues.length;
    }

    double getX(int item) {
        return this.xValues[item];
    }

    double getY(int item) {
        return this.yValues[item];
    }

    double getTranslatedX() {
        return this.translatedX;
    }

    double getTranslatedY() {
        return this.translatedY;
    }

    Rectangle2D.Double getCell() {
        return this.cell;
    }

    boolean update(int item) {
        int column = this.xIndex[item];

        if (isStartOfColumn(item, column)) {
            updateHorizontalBounds(item, column);
            if (!initializeVerticalBounds(item)) {
                return false;
            }
        }
        else if (isEndOfColumn(item, column)) {
            updateLastVerticalBounds(item);
        }
        else {
            updateMiddleVerticalBounds(item);
        }

        positionVerticalCell();

        this.cell.setRect(
                this.translatedX,
                this.translatedY,
                this.previousHalfWidth + this.nextHalfWidth,
                this.previousHalfHeight + this.nextHalfHeight);
        return true;
    }

    private boolean isStartOfColumn(int item, int column) {
        return this.columnStarts[column] == item;
    }

    private boolean isEndOfColumn(int item, int column) {
        return item == this.xValues.length - 1
                || (column < this.columnStarts.length - 1
                && this.columnStarts[column + 1] - 1 == item);
    }

    private void updateHorizontalBounds(int item, int column) {
        this.translatedX = translateX(this.xValues[item]);

        if (column == 0) {
            double nextX = translateX(
                    this.xValues[this.columnStarts[column + 1]]);
            this.previousHalfWidth = 0.0;
            this.nextHalfWidth = halfDistance(this.translatedX, nextX);
        }
        else if (column == this.maximumColumn) {
            double previousX = translateX(
                    this.xValues[this.columnStarts[column - 1]]);
            this.previousHalfWidth
                    = halfDistance(this.translatedX, previousX);
            this.nextHalfWidth = 0.0;
        }
        else {
            double nextX = translateX(
                    this.xValues[this.columnStarts[column + 1]]);
            this.previousHalfWidth = this.nextHalfWidth;
            this.nextHalfWidth = halfDistance(this.translatedX, nextX);
        }

        if (this.horizontalInverted) {
            this.translatedX -= this.nextHalfWidth;
        }
        else {
            this.translatedX -= this.previousHalfWidth;
        }
    }

    private boolean initializeVerticalBounds(int item) {
        this.translatedY = translateY(this.yValues[item]);
        if (item + 1 == this.yValues.length) {
            return false;
        }

        double nextY = translateY(this.yValues[item + 1]);
        this.previousHalfHeight = 0.0;
        this.nextHalfHeight = halfDistance(this.translatedY, nextY);
        return true;
    }

    private void updateLastVerticalBounds(int item) {
        this.translatedY = translateY(this.yValues[item]);
        double previousY = translateY(this.yValues[item - 1]);
        this.previousHalfHeight
                = halfDistance(this.translatedY, previousY);
        this.nextHalfHeight = 0.0;
    }

    private void updateMiddleVerticalBounds(int item) {
        this.translatedY = translateY(this.yValues[item]);
        double nextY = translateY(this.yValues[item + 1]);
        this.previousHalfHeight = this.nextHalfHeight;
        this.nextHalfHeight = halfDistance(this.translatedY, nextY);
    }

    private void positionVerticalCell() {
        if (this.verticalInverted) {
            this.translatedY -= this.previousHalfHeight;
        }
        else {
            this.translatedY -= this.nextHalfHeight;
        }
    }

    private double translateX(double value) {
        return this.horizontalAxis.valueToJava2D(
                value, this.dataArea, RectangleEdge.BOTTOM);
    }

    private double translateY(double value) {
        return this.verticalAxis.valueToJava2D(
                value, this.dataArea, RectangleEdge.LEFT);
    }

    private static double halfDistance(double first, double second) {
        return Math.abs(0.5 * (first - second));
    }

    private static double[] toPrimitiveArray(Number[] values) {
        double[] result = new double[values.length];
        for (int i = 0; i < values.length; i++) {
            result[i] = values[i].doubleValue();
        }
        return result;
    }
}