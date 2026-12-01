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
    RenderingHints originalHints = g2.getRenderingHints();

    try {
        g2.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_OFF
        );

        Number[] xValues = data.getXValues();
        Number[] yValues = data.getYValues();
        Number[] zValues = data.getZValues();
        int[] columnByItem = data.indexX();
        int[] firstItemByColumn = data.getXIndices();

        boolean horizontalInverted = horizontalAxis instanceof NumberAxis
                && ((NumberAxis) horizontalAxis).isInverted();
        boolean verticalInverted = ((NumberAxis) verticalAxis).isInverted();
        int lastColumn = columnByItem[columnByItem.length - 1];

        for (int item = 0; item < xValues.length; item++) {
            Rectangle2D.Double cell = createCell(
                    item,
                    xValues,
                    yValues,
                    columnByItem,
                    firstItemByColumn,
                    lastColumn,
                    horizontalAxis,
                    verticalAxis,
                    dataArea,
                    horizontalInverted,
                    verticalInverted
            );

            if (cell == null) {
                continue;
            }

            paintCell(g2, cell, zValues[item], colorBar);
            addEntity(entities, data, item, cell);
            updateCrosshair(plot, crosshairState, xValues[item].doubleValue(),
                    yValues[item].doubleValue(), cell.getX(), cell.getY());
        }
    } finally {
        g2.setRenderingHints(originalHints);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return info == null ? null : info.getOwner().getEntityCollection();
}

private Rectangle2D.Double createCell(int item,
                                      Number[] xValues,
                                      Number[] yValues,
                                      int[] columnByItem,
                                      int[] firstItemByColumn,
                                      int lastColumn,
                                      ValueAxis horizontalAxis,
                                      ValueAxis verticalAxis,
                                      Rectangle2D dataArea,
                                      boolean horizontalInverted,
                                      boolean verticalInverted) {

    int column = columnByItem[item];
    boolean firstInColumn = firstItemByColumn[column] == item;

    if (firstInColumn && item + 1 == yValues.length) {
        return null;
    }

    double centerX = toJava2D(
            horizontalAxis, xValues[item], dataArea, RectangleEdge.BOTTOM
    );
    double previousX = column == 0
            ? centerX
            : toJava2D(horizontalAxis, xValues[firstItemByColumn[column - 1]],
                    dataArea, RectangleEdge.BOTTOM);
    double nextX = column == lastColumn
            ? centerX
            : toJava2D(horizontalAxis, xValues[firstItemByColumn[column + 1]],
                    dataArea, RectangleEdge.BOTTOM);

    double previousHalfWidth = halfDistance(centerX, previousX);
    double nextHalfWidth = halfDistance(centerX, nextX);
    double cellX = centerX
            - (horizontalInverted ? nextHalfWidth : previousHalfWidth);

    double centerY = toJava2D(
            verticalAxis, yValues[item], dataArea, RectangleEdge.LEFT
    );
    double previousY;
    double nextY;

    if (firstInColumn) {
        previousY = centerY;
        nextY = toJava2D(
                verticalAxis, yValues[item + 1], dataArea, RectangleEdge.LEFT
        );
    } else if (isLastInColumn(item, column, firstItemByColumn, yValues.length)) {
        previousY = toJava2D(
                verticalAxis, yValues[item - 1], dataArea, RectangleEdge.LEFT
        );
        nextY = centerY;
    } else {
        previousY = toJava2D(
                verticalAxis, yValues[item - 1], dataArea, RectangleEdge.LEFT
        );
        nextY = toJava2D(
                verticalAxis, yValues[item + 1], dataArea, RectangleEdge.LEFT
        );
    }

    double previousHalfHeight = halfDistance(centerY, previousY);
    double nextHalfHeight = halfDistance(centerY, nextY);
    double cellY = centerY
            - (verticalInverted ? previousHalfHeight : nextHalfHeight);

    return new Rectangle2D.Double(
            cellX,
            cellY,
            previousHalfWidth + nextHalfWidth,
            previousHalfHeight + nextHalfHeight
    );
}

private boolean isLastInColumn(int item,
                               int column,
                               int[] firstItemByColumn,
                               int itemCount) {
    return item == itemCount - 1
            || (column < firstItemByColumn.length - 1
            && firstItemByColumn[column + 1] - 1 == item);
}

private double toJava2D(ValueAxis axis,
                        Number value,
                        Rectangle2D dataArea,
                        RectangleEdge edge) {
    return axis.valueToJava2D(value.doubleValue(), dataArea, edge);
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
                       ContourDataset data,
                       int item,
                       Rectangle2D.Double cell) {
    if (entities == null) {
        return;
    }

    String toolTip = "";
    if (getToolTipGenerator() != null) {
        toolTip = getToolTipGenerator().generateToolTip(data, item);
    }

    ContourEntity entity = new ContourEntity(
            (Rectangle2D.Double) cell.clone(), toolTip, null
    );
    entity.setIndex(item);
    entities.add(entity);
}

private void updateCrosshair(ContourPlot plot,
                             CrosshairState crosshairState,
                             double x,
                             double y,
                             double translatedX,
                             double translatedY) {
    boolean domainLocked = plot.isDomainCrosshairLockedOnData();
    boolean rangeLocked = plot.isRangeCrosshairLockedOnData();

    if (domainLocked && rangeLocked) {
        crosshairState.updateCrosshairPoint(
                x, y, translatedX, translatedY, PlotOrientation.VERTICAL
        );
    } else if (domainLocked) {
        crosshairState.updateCrosshairX(translatedX);
    } else if (rangeLocked) {
        crosshairState.updateCrosshairY(translatedY);
    }
}