protected List refreshVerticalTicks(Graphics2D g2,
                                    Rectangle2D dataArea,
                                    RectangleEdge edge) {

    List result = new java.util.ArrayList();
    prepareTickLabelFont(g2, dataArea, edge);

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
            boolean cycleAfterTick = currentTickValue + unit > upperValue
                    && !cycled;

            float y = (float) valueToJava2D(
                    currentTickValue, dataArea, edge);
            String tickLabel = formatTickLabel(currentTickValue);
            TextAnchor anchor = getDefaultTickAnchor(edge);

            if (ticksOverlap(lastTick, lastY, y,
                    currentTickValue, cycleBound)) {
                anchor = resolveTickOverlap(
                        result, lastTick, edge);
            }

            CycleBoundTick tick = new CycleBoundTick(
                    this.boundMappedToLastCycle,
                    Double.valueOf(currentTickValue),
                    tickLabel,
                    anchor,
                    anchor,
                    getTickLabelAngle(edge));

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

private void prepareTickLabelFont(Graphics2D g2,
                                  Rectangle2D dataArea,
                                  RectangleEdge edge) {
    g2.setFont(getTickLabelFont());
    if (isAutoTickUnitSelection()) {
        selectAutoTickUnit(g2, dataArea, edge);
    }
}

private String formatTickLabel(double value) {
    NumberFormat formatter = getNumberFormatOverride();
    return formatter != null
            ? formatter.format(value)
            : getTickUnit().valueToString(value);
}

private boolean ticksOverlap(NumberTick lastTick,
                             float lastY,
                             float currentY,
                             double currentValue,
                             double cycleBound) {
    return lastTick != null
            && lastY == currentY
            && currentValue != cycleBound;
}

private TextAnchor resolveTickOverlap(List result,
                                      NumberTick lastTick,
                                      RectangleEdge edge) {
    TextAnchor previousAnchor = getOverlapAnchor(edge, true);
    TextAnchor currentAnchor = getOverlapAnchor(edge, false);

    result.remove(result.size() - 1);
    result.add(new CycleBoundTick(
            this.boundMappedToLastCycle,
            lastTick.getNumber(),
            lastTick.getText(),
            previousAnchor,
            previousAnchor,
            lastTick.getAngle()));

    this.internalMarkerWhenTicksOverlap = true;
    return currentAnchor;
}

private TextAnchor getDefaultTickAnchor(RectangleEdge edge) {
    if (isVerticalTickLabels()) {
        return TextAnchor.BOTTOM_CENTER;
    }
    return edge == RectangleEdge.LEFT
            ? TextAnchor.CENTER_RIGHT
            : TextAnchor.CENTER_LEFT;
}

private double getTickLabelAngle(RectangleEdge edge) {
    if (!isVerticalTickLabels()) {
        return 0.0;
    }
    return edge == RectangleEdge.LEFT
            ? -Math.PI / 2.0
            : Math.PI / 2.0;
}

private TextAnchor getOverlapAnchor(RectangleEdge edge,
                                    boolean previousTick) {
    if (isVerticalTickLabels()) {
        return getVerticalOverlapAnchor(edge, previousTick);
    }
    return getHorizontalOverlapAnchor(edge, previousTick);
}

private TextAnchor getVerticalOverlapAnchor(RectangleEdge edge,
                                            boolean previousTick) {
    boolean useLeftAnchor = edge == RectangleEdge.LEFT
            ? isInverted() == previousTick
            : isInverted() != previousTick;

    return useLeftAnchor
            ? TextAnchor.BOTTOM_LEFT
            : TextAnchor.BOTTOM_RIGHT;
}

private TextAnchor getHorizontalOverlapAnchor(RectangleEdge edge,
                                              boolean previousTick) {
    boolean bottom = isInverted() == previousTick;

    if (edge == RectangleEdge.LEFT) {
        return bottom
                ? TextAnchor.BOTTOM_RIGHT
                : TextAnchor.TOP_RIGHT;
    }

    return bottom
            ? TextAnchor.BOTTOM_LEFT
            : TextAnchor.TOP_LEFT;
}