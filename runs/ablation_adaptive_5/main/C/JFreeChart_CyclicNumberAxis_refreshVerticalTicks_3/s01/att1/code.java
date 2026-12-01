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

            CycleBoundTick tick = createVerticalTick(
                result, lastTick, lastY, y, currentTickValue,
                cycleBound, edge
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

private CycleBoundTick createVerticalTick(List ticks,
                                          NumberTick lastTick,
                                          float lastY,
                                          float y,
                                          double value,
                                          double cycleBound,
                                          RectangleEdge edge) {

    TextAnchor anchor = getDefaultVerticalTickAnchor(edge);
    boolean overlap = lastTick != null
        && lastY == y
        && value != cycleBound;

    if (overlap) {
        replaceOverlappingTick(ticks, lastTick, edge);
        anchor = getOverlappingVerticalTickAnchor(edge, false);
        this.internalMarkerWhenTicksOverlap = true;
    }

    return new CycleBoundTick(
        this.boundMappedToLastCycle,
        new Double(value),
        formatTickValue(value),
        anchor,
        anchor,
        getVerticalTickAngle(edge)
    );
}

private void replaceOverlappingTick(List ticks,
                                    NumberTick lastTick,
                                    RectangleEdge edge) {

    TextAnchor anchor = getOverlappingVerticalTickAnchor(edge, true);
    CycleBoundTick replacement = new CycleBoundTick(
        this.boundMappedToLastCycle,
        lastTick.getNumber(),
        lastTick.getText(),
        anchor,
        anchor,
        lastTick.getAngle()
    );

    ticks.set(ticks.size() - 1, replacement);
}

private String formatTickValue(double value) {
    NumberFormat formatter = getNumberFormatOverride();
    if (formatter != null) {
        return formatter.format(value);
    }
    return getTickUnit().valueToString(value);
}

private TextAnchor getDefaultVerticalTickAnchor(RectangleEdge edge) {
    if (isVerticalTickLabels()) {
        return TextAnchor.BOTTOM_CENTER;
    }
    if (edge == RectangleEdge.LEFT) {
        return TextAnchor.CENTER_RIGHT;
    }
    return TextAnchor.CENTER_LEFT;
}

private TextAnchor getOverlappingVerticalTickAnchor(RectangleEdge edge,
                                                    boolean previousTick) {

    if (isVerticalTickLabels()) {
        return getOverlappingRotatedTickAnchor(edge, previousTick);
    }
    return getOverlappingHorizontalTickAnchor(edge, previousTick);
}

private TextAnchor getOverlappingRotatedTickAnchor(RectangleEdge edge,
                                                   boolean previousTick) {

    boolean useLeft = isInverted() == previousTick;

    if (edge != RectangleEdge.LEFT) {
        useLeft = !useLeft;
    }

    return useLeft ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
}

private TextAnchor getOverlappingHorizontalTickAnchor(RectangleEdge edge,
                                                      boolean previousTick) {

    boolean bottom = isInverted() == previousTick;

    if (edge == RectangleEdge.LEFT) {
        return bottom
            ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
    }
    return bottom ? TextAnchor.BOTTOM_LEFT : TextAnchor.TOP_LEFT;
}

private double getVerticalTickAngle(RectangleEdge edge) {
    if (!isVerticalTickLabels()) {
        return 0.0;
    }
    return edge == RectangleEdge.LEFT
        ? -Math.PI / 2.0 : Math.PI / 2.0;
}