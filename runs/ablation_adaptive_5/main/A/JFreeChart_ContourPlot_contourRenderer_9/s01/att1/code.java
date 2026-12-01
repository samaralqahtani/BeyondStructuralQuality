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

    g2.setRenderingHint(
            RenderingHints.KEY_ANTIALIASING,
            RenderingHints.VALUE_ANTIALIAS_OFF
    );

    try {
        renderContourItems(
                g2,
                dataArea,
                plot,
                horizontalAxis,
                verticalAxis,
                colorBar,
                data,
                crosshairState,
                entities
        );
    }
    finally {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, antiAliasHint);
    }
}

private void renderContourItems(Graphics2D g2,
                                Rectangle2D dataArea,
                                ContourPlot plot,
                                ValueAxis horizontalAxis,
                                ValueAxis verticalAxis,
                                ColorBar colorBar,
                                ContourDataset data,
                                CrosshairState crosshairState,
                                EntityCollection entities) {

    Number[] xValues = data.getXValues();
    Number[] yValues = data.getYValues();
    Number[] zValues = data.getZValues();
    int[] columnByItem = data.indexX();
    int[] columnStarts = data.getXIndices();

    boolean horizontalInverted = isInverted(horizontalAxis);
    boolean verticalInverted = isInverted(verticalAxis);
    int lastColumn = columnByItem[columnByItem.length - 1];

    Rectangle2D.Double rectangle = new Rectangle2D.Double();
    CellBounds horizontalBounds = null;

    for (int item = 0; item < xValues.length; item++) {
        int column = columnByItem[item];

        if (columnStarts[column] == item) {
            horizontalBounds = calculateHorizontalBounds(
                    horizontalAxis,
                    dataArea,
                    xValues,
                    columnStarts,
                    item,
                    column,
                    lastColumn,
                    horizontalInverted
            );
        }

        CellBounds verticalBounds = calculateVerticalBounds(
                verticalAxis,
                dataArea,
                yValues,
                columnStarts,
                item,
                column,
                verticalInverted
        );

        if (verticalBounds == null) {
            continue;
        }

        rectangle.setRect(
                horizontalBounds.position,
                verticalBounds.position,
                horizontalBounds.size,
                verticalBounds.size
        );

        paintItem(g2, rectangle, zValues[item], colorBar);
        addEntity(entities, rectangle, data, item);
        updateCrosshair(
                plot,
                crosshairState,
                xValues[item].doubleValue(),
                yValues[item].doubleValue(),
                horizontalBounds.position,
                verticalBounds.position
        );
    }
}

private CellBounds calculateHorizontalBounds(ValueAxis axis,
                                             Rectangle2D dataArea,
                                             Number[] xValues,
                                             int[] columnStarts,
                                             int item,
                                             int column,
                                             int lastColumn,
                                             boolean inverted) {

    double center = toJava2D(
            axis,
            xValues[item].doubleValue(),
            dataArea,
            RectangleEdge.BOTTOM
    );

    double previous = center;
    if (column > 0) {
        previous = toJava2D(
                axis,
                xValues[columnStarts[column - 1]].doubleValue(),
                dataArea,
                RectangleEdge.BOTTOM
        );
    }

    double next = center;
    if (column < lastColumn) {
        next = toJava2D(
                axis,
                xValues[columnStarts[column + 1]].doubleValue(),
                dataArea,
                RectangleEdge.BOTTOM
        );
    }

    return createBounds(center, previous, next, inverted);
}

private CellBounds calculateVerticalBounds(ValueAxis axis,
                                           Rectangle2D dataArea,
                                           Number[] yValues,
                                           int[] columnStarts,
                                           int item,
                                           int column,
                                           boolean inverted) {

    double center = toJava2D(
            axis,
            yValues[item].doubleValue(),
            dataArea,
            RectangleEdge.LEFT
    );

    if (columnStarts[column] == item) {
        if (item + 1 == yValues.length) {
            return null;
        }

        double next = toJava2D(
                axis,
                yValues[item + 1].doubleValue(),
                dataArea,
                RectangleEdge.LEFT
        );
        return createBounds(center, center, next, inverted);
    }

    if (isEndOfColumn(item, column, columnStarts, yValues.length)) {
        double previous = toJava2D(
                axis,
                yValues[item - 1].doubleValue(),
                dataArea,
                RectangleEdge.LEFT
        );
        return createBounds(center, previous, center, inverted);
    }

    double previous = toJava2D(
            axis,
            yValues[item - 1].doubleValue(),
            dataArea,
            RectangleEdge.LEFT
    );
    double next = toJava2D(
            axis,
            yValues[item + 1].doubleValue(),
            dataArea,
            RectangleEdge.LEFT
    );

    return createBounds(center, previous, next, inverted);
}

private CellBounds createBounds(double center,
                                double previous,
                                double next,
                                boolean inverted) {

    double previousHalf = Math.abs((center - previous) * 0.5);
    double nextHalf = Math.abs((center - next) * 0.5);
    double position = center - (inverted ? nextHalf : previousHalf);

    return new CellBounds(position, previousHalf + nextHalf);
}

private boolean isEndOfColumn(int item,
                              int column,
                              int[] columnStarts,
                              int itemCount) {

    return item == itemCount - 1
            || (column < columnStarts.length - 1
                && columnStarts[column + 1] - 1 == item);
}

private double toJava2D(ValueAxis axis,
                        double value,
                        Rectangle2D dataArea,
                        RectangleEdge edge) {

    return axis.valueToJava2D(value, dataArea, edge);
}

private boolean isInverted(ValueAxis axis) {
    return axis instanceof NumberAxis && ((NumberAxis) axis).isInverted();
}

private void paintItem(Graphics2D g2,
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
                       Rectangle2D.Double rectangle,
                       ContourDataset data,
                       int item) {

    if (entities == null) {
        return;
    }

    String toolTip = "";
    if (getToolTipGenerator() != null) {
        toolTip = getToolTipGenerator().generateToolTip(data, item);
    }

    ContourEntity entity = new ContourEntity(
            (Rectangle2D.Double) rectangle.clone(),
            toolTip,
            null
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
                x,
                y,
                translatedX,
                translatedY,
                PlotOrientation.VERTICAL
        );
    }
    else if (domainLocked) {
        crosshairState.updateCrosshairX(translatedX);
    }
    else if (rangeLocked) {
        crosshairState.updateCrosshairY(translatedY);
    }
}

private EntityCollection getEntityCollection(PlotRenderingInfo info) {
    return info == null ? null : info.getOwner().getEntityCollection();
}

private static final class CellBounds {

    private final double position;
    private final double size;

    private CellBounds(double position, double size) {
        this.position = position;
        this.size = size;
    }
}