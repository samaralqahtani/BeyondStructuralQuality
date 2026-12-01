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
    Object antiAliasHint = g2.getRenderingHint(RenderingHints.KEY_ANTIALIASING);

    try {
        g2.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_OFF
        );

        double[] xValues = toDoubleArray(data.getXValues());
        double[] yValues = toDoubleArray(data.getYValues());
        Number[] zValues = data.getZValues();
        int[] columnByItem = data.indexX();
        int[] firstItemByColumn = data.getXIndices();

        boolean horizontalInverted = isInverted(horizontalAxis);
        boolean verticalInverted = ((NumberAxis) verticalAxis).isInverted();
        int maximumColumn = columnByItem[columnByItem.length - 1];

        CellGeometry geometry = new CellGeometry();
        Rectangle2D.Double cell = new Rectangle2D.Double();

        for (int item = 0; item < xValues.length; item++) {
            if (!updateGeometry(
                    geometry,
                    item,
                    xValues,
                    yValues,
                    columnByItem,
                    firstItemByColumn,
                    maximumColumn,
                    horizontalAxis,
                    verticalAxis,
                    dataArea,
                    horizontalInverted,
                    verticalInverted)) {
                continue;
            }

            cell.setRect(
                    geometry.x,
                    geometry.y,
                    geometry.width,
                    geometry.height
            );

            paintCell(g2, cell, zValues[item], colorBar);
            addEntity(entities, cell, data, item);
            updateCrosshair(plot, crosshairState, xValues[item],
                    yValues[item], geometry.x, geometry.y);
        }
    } finally {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, antiAliasHint);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return info == null ? null : info.getOwner().getEntityCollection();
}

private double[] toDoubleArray(Number[] values) {
    double[] result = new double[values.length];
    for (int i = 0; i < values.length; i++) {
        result[i] = values[i].doubleValue();
    }
    return result;
}

private boolean isInverted(ValueAxis axis) {
    return axis instanceof NumberAxis && ((NumberAxis) axis).isInverted();
}

private boolean updateGeometry(CellGeometry geometry,
                               int item,
                               double[] xValues,
                               double[] yValues,
                               int[] columnByItem,
                               int[] firstItemByColumn,
                               int maximumColumn,
                               ValueAxis horizontalAxis,
                               ValueAxis verticalAxis,
                               Rectangle2D dataArea,
                               boolean horizontalInverted,
                               boolean verticalInverted) {

    int column = columnByItem[item];
    boolean firstItemInColumn = firstItemByColumn[column] == item;

    if (firstItemInColumn) {
        updateHorizontalGeometry(
                geometry,
                item,
                column,
                maximumColumn,
                xValues,
                firstItemByColumn,
                horizontalAxis,
                dataArea,
                horizontalInverted
        );

        geometry.y = translateY(verticalAxis, yValues[item], dataArea);
        geometry.halfHeightBefore = 0.0;

        if (item + 1 == yValues.length) {
            return false;
        }

        double nextY = translateY(verticalAxis, yValues[item + 1], dataArea);
        geometry.halfHeightAfter = halfDistance(geometry.y, nextY);
    } else if (isLastItemInColumn(
            item, column, xValues.length, firstItemByColumn)) {
        geometry.y = translateY(verticalAxis, yValues[item], dataArea);
        double previousY = translateY(
                verticalAxis, yValues[item - 1], dataArea);
        geometry.halfHeightBefore = halfDistance(geometry.y, previousY);
        geometry.halfHeightAfter = 0.0;
    } else {
        geometry.y = translateY(verticalAxis, yValues[item], dataArea);
        double nextY = translateY(verticalAxis, yValues[item + 1], dataArea);
        geometry.halfHeightBefore = geometry.halfHeightAfter;
        geometry.halfHeightAfter = halfDistance(geometry.y, nextY);
    }

    geometry.y -= verticalInverted
            ? geometry.halfHeightBefore
            : geometry.halfHeightAfter;
    geometry.height = geometry.halfHeightBefore + geometry.halfHeightAfter;

    return true;
}

private void updateHorizontalGeometry(CellGeometry geometry,
                                      int item,
                                      int column,
                                      int maximumColumn,
                                      double[] xValues,
                                      int[] firstItemByColumn,
                                      ValueAxis horizontalAxis,
                                      Rectangle2D dataArea,
                                      boolean horizontalInverted) {

    geometry.x = translateX(horizontalAxis, xValues[item], dataArea);

    if (column == 0) {
        geometry.halfWidthBefore = 0.0;
        double nextX = translateX(
                horizontalAxis,
                xValues[firstItemByColumn[column + 1]],
                dataArea
        );
        geometry.halfWidthAfter = halfDistance(geometry.x, nextX);
    } else if (column == maximumColumn) {
        double previousX = translateX(
                horizontalAxis,
                xValues[firstItemByColumn[column - 1]],
                dataArea
        );
        geometry.halfWidthBefore = halfDistance(geometry.x, previousX);
        geometry.halfWidthAfter = 0.0;
    } else {
        double nextX = translateX(
                horizontalAxis,
                xValues[firstItemByColumn[column + 1]],
                dataArea
        );
        geometry.halfWidthBefore = geometry.halfWidthAfter;
        geometry.halfWidthAfter = halfDistance(geometry.x, nextX);
    }

    geometry.x -= horizontalInverted
            ? geometry.halfWidthAfter
            : geometry.halfWidthBefore;
    geometry.width = geometry.halfWidthBefore + geometry.halfWidthAfter;
}

private boolean isLastItemInColumn(int item,
                                   int column,
                                   int itemCount,
                                   int[] firstItemByColumn) {
    return item == itemCount - 1
            || (column < firstItemByColumn.length - 1
            && firstItemByColumn[column + 1] - 1 == item);
}

private double translateX(ValueAxis axis,
                          double value,
                          Rectangle2D dataArea) {
    return axis.valueToJava2D(value, dataArea, RectangleEdge.BOTTOM);
}

private double translateY(ValueAxis axis,
                          double value,
                          Rectangle2D dataArea) {
    return axis.valueToJava2D(value, dataArea, RectangleEdge.LEFT);
}

private double halfDistance(double first, double second) {
    return Math.abs(0.5 * (first - second));
}

private void paintCell(Graphics2D g2,
                       Rectangle2D cell,
                       Number zValue,
                       ColorBar colorBar) {
    if (zValue != null) {
        g2.setPaint(colorBar.getPaint(zValue.doubleValue()));
        g2.fill(cell);
    } else if (this.missingPaint != null) {
        g2.setPaint(this.missingPaint);
        g2.fill(cell);
    }
}

private void addEntity(EntityCollection entities,
                       Rectangle2D.Double cell,
                       ContourDataset data,
                       int item) {
    if (entities == null) {
        return;
    }

    String toolTip = "";
    if (getToolTipGenerator() != null) {
        toolTip = this.toolTipGenerator.generateToolTip(data, item);
    }

    Rectangle2D.Double entityArea = new Rectangle2D.Double(
            cell.x, cell.y, cell.width, cell.height);
    ContourEntity entity = new ContourEntity(entityArea, toolTip, null);
    entity.setIndex(item);
    entities.add(entity);
}

private void updateCrosshair(ContourPlot plot,
                             CrosshairState crosshairState,
                             double dataX,
                             double dataY,
                             double translatedX,
                             double translatedY) {
    if (plot.isDomainCrosshairLockedOnData()) {
        if (plot.isRangeCrosshairLockedOnData()) {
            crosshairState.updateCrosshairPoint(
                    dataX,
                    dataY,
                    translatedX,
                    translatedY,
                    PlotOrientation.VERTICAL
            );
        } else {
            crosshairState.updateCrosshairX(translatedX);
        }
    } else if (plot.isRangeCrosshairLockedOnData()) {
        crosshairState.updateCrosshairY(translatedY);
    }
}

private static final class CellGeometry {
    private double x;
    private double y;
    private double width;
    private double height;
    private double halfWidthBefore;
    private double halfWidthAfter;
    private double halfHeightBefore;
    private double halfHeightAfter;
}