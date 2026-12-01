protected List refreshVerticalTicks(Graphics2D g2,
                                    Rectangle2D dataArea,
                                    RectangleEdge edge) {
    List result = new java.util.ArrayList();

    g2.setFont(getTickLabelFont());
    if (isAutoTickUnitSelection()) {
        selectAutoTickUnit(g2, dataArea, edge);
    }

    double unit = getTickUnit().getSize();
    double cycleBound = getCycleBound();
    double currentTickValue = Math.ceil(cycleBound / unit) * unit;
    double upperValue = getRange().getUpperBound();
    boolean cycled = false;

    boolean originalBoundMapping = this.boundMappedToLastCycle;
    this.boundMappedToLastCycle = true;

    try {
        if (upperValue == cycleBound) {
            currentTickValue = calculateLowestVisibleTickValue();
            cycled = true;
        }

        NumberTick lastTick = null;
        float lastY = 0.0f;

        while (currentTickValue <= upperValue) {
            boolean cycleAfterTick =
                currentTickValue + unit > upperValue && !cycled;

            float y = (float) valueToJava2D(
                currentTickValue, dataArea, edge
            );
            boolean ticksOverlap = lastTick != null
                && lastY == y
                && currentTickValue != cycleBound;

            TickLabelPosition position = createVerticalTickLabelPosition(
                edge, ticksOverlap
            );

            if (ticksOverlap) {
                replaceOverlappingTick(
                    result, lastTick, position.previousTickAnchor
                );
            }

            CycleBoundTick tick = new CycleBoundTick(
                this.boundMappedToLastCycle,
                new Double(currentTickValue),
                formatTickLabel(currentTickValue),
                position.anchor,
                position.anchor,
                position.angle
            );

            result.add(tick);
            lastTick = tick;
            lastY = y;

            if (currentTickValue == cycleBound) {
                this.internalMarkerCycleBoundTick = tick;
            }

            currentTickValue += unit;

            if (cycleAfterTick) {
                currentTickValue = calculateLowestVisibleTickValue();
                upperValue = cycleBound;
                cycled = true;
                this.boundMappedToLastCycle = false;
            }
        }

        return result;
    }
    finally {
        this.boundMappedToLastCycle = originalBoundMapping;
    }
}

private String formatTickLabel(double value) {
    NumberFormat formatter = getNumberFormatOverride();
    if (formatter != null) {
        return formatter.format(value);
    }
    return getTickUnit().valueToString(value);
}

private void replaceOverlappingTick(List ticks,
                                    NumberTick tick,
                                    TextAnchor anchor) {
    ticks.remove(ticks.size() - 1);
    ticks.add(new CycleBoundTick(
        this.boundMappedToLastCycle,
        tick.getNumber(),
        tick.getText(),
        anchor,
        anchor,
        tick.getAngle()
    ));
    this.internalMarkerWhenTicksOverlap = true;
}

private TickLabelPosition createVerticalTickLabelPosition(
        RectangleEdge edge, boolean ticksOverlap) {

    if (!ticksOverlap) {
        return createDefaultVerticalTickLabelPosition(edge);
    }

    if (isVerticalTickLabels()) {
        return createRotatedOverlappingTickLabelPosition(edge);
    }
    return createHorizontalOverlappingTickLabelPosition(edge);
}

private TickLabelPosition createDefaultVerticalTickLabelPosition(
        RectangleEdge edge) {

    if (isVerticalTickLabels()) {
        double angle = edge == RectangleEdge.LEFT
            ? -Math.PI / 2.0 : Math.PI / 2.0;
        return new TickLabelPosition(
            TextAnchor.BOTTOM_CENTER, null, angle
        );
    }

    TextAnchor anchor = edge == RectangleEdge.LEFT
        ? TextAnchor.CENTER_RIGHT : TextAnchor.CENTER_LEFT;
    return new TickLabelPosition(anchor, null, 0.0);
}

private TickLabelPosition createRotatedOverlappingTickLabelPosition(
        RectangleEdge edge) {

    boolean leftEdge = edge == RectangleEdge.LEFT;
    boolean inverted = isInverted();
    TextAnchor previousAnchor;
    TextAnchor currentAnchor;

    if (leftEdge) {
        previousAnchor = inverted
            ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
        currentAnchor = inverted
            ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
    }
    else {
        previousAnchor = inverted
            ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
        currentAnchor = inverted
            ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
    }

    double angle = leftEdge ? -Math.PI / 2.0 : Math.PI / 2.0;
    return new TickLabelPosition(
        currentAnchor, previousAnchor, angle
    );
}

private TickLabelPosition createHorizontalOverlappingTickLabelPosition(
        RectangleEdge edge) {

    boolean leftEdge = edge == RectangleEdge.LEFT;
    boolean inverted = isInverted();
    TextAnchor previousAnchor;
    TextAnchor currentAnchor;

    if (leftEdge) {
        previousAnchor = inverted
            ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
        currentAnchor = inverted
            ? TextAnchor.TOP_RIGHT : TextAnchor.BOTTOM_RIGHT;
    }
    else {
        previousAnchor = inverted
            ? TextAnchor.BOTTOM_LEFT : TextAnchor.TOP_LEFT;
        currentAnchor = inverted
            ? TextAnchor.TOP_LEFT : TextAnchor.BOTTOM_LEFT;
    }

    return new TickLabelPosition(
        currentAnchor, previousAnchor, 0.0
    );
}

private static final class TickLabelPosition {

    private final TextAnchor anchor;
    private final TextAnchor previousTickAnchor;
    private final double angle;

    private TickLabelPosition(TextAnchor anchor,
                              TextAnchor previousTickAnchor,
                              double angle) {
        this.anchor = anchor;
        this.previousTickAnchor = previousTickAnchor;
        this.angle = angle;
    }
}