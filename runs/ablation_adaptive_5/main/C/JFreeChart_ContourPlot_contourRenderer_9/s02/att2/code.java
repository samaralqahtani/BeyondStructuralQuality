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
    Object antiAlias = g2.getRenderingHint(
            RenderingHints.KEY_ANTIALIASING);

    try {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_OFF);

        Number[] xValues = data.getXValues();
        Number[] yValues = data.getYValues();
        Number[] zValues = data.getZValues();
        int[] xIndices = data.indexX();
        int[] columnStarts = data.getXIndices();

        boolean horizontalInverted = isAxisInverted(horizontalAxis);
        boolean verticalInverted = isAxisInverted(verticalAxis);
        CellBounds horizontalBounds = null;

        for (int item = 0; item < xValues.length; item++) {
            int column = xIndices[item];

            if (columnStarts[column] == item) {
                horizontalBounds = calculateHorizontalBounds(
                        horizontalAxis, dataArea, xValues, columnStarts,
                        column, xIndices[xIndices.length - 1],
                        horizontalInverted);
            }

            CellBounds verticalBounds = calculateVerticalBounds(
                    verticalAxis, dataArea, yValues, columnStarts,
                    column, item, verticalInverted);

            Rectangle2D.Double cell = new Rectangle2D.Double(
                    horizontalBounds.getStart(),
                    verticalBounds.getStart(),
                    horizontalBounds.getSize(),
                    verticalBounds.getSize());

            drawContourCell(g2, cell, zValues[item], colorBar);
            addContourEntity(entities, cell, data, item);
            updateCrosshair(plot, crosshairState, xValues[item].doubleValue(),
                    yValues[item].doubleValue(), cell.getX(), cell.getY());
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

private boolean isAxisInverted(ValueAxis axis) {
    return axis instanceof NumberAxis
            && ((NumberAxis) axis).isInverted();
}

private CellBounds calculateHorizontalBounds(ValueAxis axis,
                                             Rectangle2D dataArea,
                                             Number[] values,
                                             int[] columnStarts,
                                             int column,
                                             int lastColumn,
                                             boolean inverted) {

    double center = axis.valueToJava2D(
            values[columnStarts[column]].doubleValue(), dataArea,
            RectangleEdge.BOTTOM);
    double previous = center;
    double next = center;

    if (column > 0) {
        previous = axis.valueToJava2D(
                values[columnStarts[column - 1]].doubleValue(), dataArea,
                RectangleEdge.BOTTOM);
    }
    if (column < lastColumn) {
        next = axis.valueToJava2D(
                values[columnStarts[column + 1]].doubleValue(), dataArea,
                RectangleEdge.BOTTOM);
    }

    return createCellBounds(center, previous, next, inverted, false);
}

private CellBounds calculateVerticalBounds(ValueAxis axis,
                                           Rectangle2D dataArea,
                                           Number[] values,
                                           int[] columnStarts,
                                           int column,
                                           int item,
                                           boolean inverted) {

    int columnStart = columnStarts[column];
    int columnEnd = values.length - 1;
    if (column < columnStarts.length - 1) {
        columnEnd = columnStarts[column + 1] - 1;
    }

    double center = axis.valueToJava2D(
            values[item].doubleValue(), dataArea, RectangleEdge.LEFT);
    double previous = center;
    double next = center;

    if (item > columnStart) {
        previous = axis.valueToJava2D(
                values[item - 1].doubleValue(), dataArea,
                RectangleEdge.LEFT);
    }
    if (item < columnEnd) {
        next = axis.valueToJava2D(
                values[item + 1].doubleValue(), dataArea,
                RectangleEdge.LEFT);
    }

    return createCellBounds(center, previous, next, inverted, true);
}

private CellBounds createCellBounds(double center,
                                    double previous,
                                    double next,
                                    boolean inverted,
                                    boolean vertical) {

    double previousHalf = Math.abs(0.5 * (center - previous));
    double nextHalf = Math.abs(0.5 * (center - next));
    double offset;

    if (vertical) {
        offset = inverted ? previousHalf : nextHalf;
    }
    else {
        offset = inverted ? nextHalf : previousHalf;
    }

    return new CellBounds(center - offset, previousHalf + nextHalf);
}

private void drawContourCell(Graphics2D g2,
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
    if (this.toolTipGenerator != null) {
        toolTip = this.toolTipGenerator.generateToolTip(data, item);
    }

    ContourEntity entity = new ContourEntity(
            (Rectangle2D.Double) cell.clone(), toolTip, null);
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
            crosshairState.updateCrosshairPoint(x, y, translatedX,
                    translatedY, PlotOrientation.VERTICAL);
        }
        else {
            crosshairState.updateCrosshairX(translatedX);
        }
    }
    else if (plot.isRangeCrosshairLockedOnData()) {
        crosshairState.updateCrosshairY(translatedY);
    }
}

private static final class CellBounds {

    private final double start;
    private final double size;

    private CellBounds(double start, double size) {
        this.start = start;
        this.size = size;
    }

    private double getStart() {
        return this.start;
    }

    private double getSize() {
        return this.size;
    }
}