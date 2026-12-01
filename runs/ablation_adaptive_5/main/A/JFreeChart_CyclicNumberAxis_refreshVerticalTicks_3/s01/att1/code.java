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
    double upperValue = getRange().getUpperBound();
    double currentTickValue = Math.ceil(cycleBound / unit) * unit;
    boolean cycled = false;

    if (upperValue == cycleBound) {
        currentTickValue = calculateLowestVisibleTickValue();
        cycled = true;
    }

    boolean originalBoundMapping = this.boundMappedToLastCycle;
    this.boundMappedToLastCycle = true;

    try {
        NumberTick lastTick = null;
        float lastY = 0.0f;
        NumberFormat formatter = getNumberFormatOverride();

        while (currentTickValue <= upperValue) {
            boolean cycleAfterTick =
                    currentTickValue + unit > upperValue && !cycled;
            float y = (float) valueToJava2D(
                    currentTickValue, dataArea, edge);

            TickPosition position = createTickPosition(
                    result, lastTick, lastY, y,
                    currentTickValue, cycleBound, edge);

            CycleBoundTick tick = new CycleBoundTick(
                    this.boundMappedToLastCycle,
                    Double.valueOf(currentTickValue),
                    formatTickLabel(currentTickValue, formatter),
                    position.anchor,
                    position.anchor,
                    position.angle);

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

private String formatTickLabel(double value, NumberFormat formatter) {
    return formatter != null
            ? formatter.format(value)
            : getTickUnit().valueToString(value);
}

private TickPosition createTickPosition(List ticks,
                                        NumberTick lastTick,
                                        float lastY,
                                        float currentY,
                                        double currentValue,
                                        double cycleBound,
                                        RectangleEdge edge) {
    boolean leftEdge = edge == RectangleEdge.LEFT;
    boolean verticalLabels = isVerticalTickLabels();
    TextAnchor anchor = getDefaultAnchor(verticalLabels, leftEdge);
    double angle = getTickLabelAngle(verticalLabels, leftEdge);

    if (lastTick != null
            && lastY == currentY
            && currentValue != cycleBound) {
        TextAnchor previousAnchor = getOverlapAnchor(
                verticalLabels, leftEdge, true);
        replaceLastTick(ticks, lastTick, previousAnchor);

        this.internalMarkerWhenTicksOverlap = true;
        anchor = getOverlapAnchor(verticalLabels, leftEdge, false);
    }

    return new TickPosition(anchor, angle);
}

private TextAnchor getDefaultAnchor(boolean verticalLabels,
                                    boolean leftEdge) {
    if (verticalLabels) {
        return TextAnchor.BOTTOM_CENTER;
    }
    return leftEdge ? TextAnchor.CENTER_RIGHT : TextAnchor.CENTER_LEFT;
}

private double getTickLabelAngle(boolean verticalLabels,
                                 boolean leftEdge) {
    if (!verticalLabels) {
        return 0.0;
    }
    return leftEdge ? -Math.PI / 2.0 : Math.PI / 2.0;
}

private TextAnchor getOverlapAnchor(boolean verticalLabels,
                                    boolean leftEdge,
                                    boolean previousTick) {
    boolean inverted = isInverted();

    if (verticalLabels) {
        boolean useLeft = leftEdge
                ? inverted == previousTick
                : inverted != previousTick;
        return useLeft
                ? TextAnchor.BOTTOM_LEFT
                : TextAnchor.BOTTOM_RIGHT;
    }

    boolean useBottom = inverted == previousTick;
    if (leftEdge) {
        return useBottom
                ? TextAnchor.BOTTOM_RIGHT
                : TextAnchor.TOP_RIGHT;
    }
    return useBottom
            ? TextAnchor.BOTTOM_LEFT
            : TextAnchor.TOP_LEFT;
}

private void replaceLastTick(List ticks,
                             NumberTick lastTick,
                             TextAnchor anchor) {
    ticks.set(ticks.size() - 1, new CycleBoundTick(
            this.boundMappedToLastCycle,
            lastTick.getNumber(),
            lastTick.getText(),
            anchor,
            anchor,
            lastTick.getAngle()));
}

private static final class TickPosition {

    private final TextAnchor anchor;
    private final double angle;

    private TickPosition(TextAnchor anchor, double angle) {
        this.anchor = anchor;
        this.angle = angle;
    }
}