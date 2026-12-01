protected List refreshTicksHorizontal(Graphics2D g2,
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

    this.boundMappedToLastCycle = false;

    try {
        if (upperValue == cycleBound) {
            currentTickValue = calculateLowestVisibleTickValue();
            cycled = true;
            this.boundMappedToLastCycle = true;
        }

        CycleBoundTick lastTick = null;
        float lastX = 0.0f;

        while (currentTickValue <= upperValue) {
            boolean cycleNow = currentTickValue + unit > upperValue
                    && !cycled;
            float x = (float) valueToJava2D(
                    currentTickValue, dataArea, edge);

            TextAnchor anchor = getHorizontalTickAnchor(edge);
            boolean ticksOverlap = lastTick != null
                    && lastX == x
                    && currentTickValue != cycleBound;

            if (ticksOverlap) {
                anchor = adjustOverlappingHorizontalTick(
                        result, lastTick, edge);
            }

            double angle = getHorizontalTickAngle(edge);
            CycleBoundTick tick = new CycleBoundTick(
                    this.boundMappedToLastCycle,
                    new Double(currentTickValue),
                    formatHorizontalTickLabel(currentTickValue),
                    anchor,
                    anchor,
                    angle);

            if (currentTickValue == cycleBound) {
                this.internalMarkerCycleBoundTick = tick;
            }

            result.add(tick);
            lastTick = tick;
            lastX = x;
            currentTickValue += unit;

            if (cycleNow) {
                currentTickValue = calculateLowestVisibleTickValue();
                upperValue = cycleBound;
                cycled = true;
                this.boundMappedToLastCycle = true;
            }
        }

        return result;
    }
    finally {
        this.boundMappedToLastCycle = originalBoundMapping;
    }
}

private String formatHorizontalTickLabel(double value) {
    NumberFormat formatter = getNumberFormatOverride();
    if (formatter != null) {
        return formatter.format(value);
    }
    return getTickUnit().valueToString(value);
}

private double getHorizontalTickAngle(RectangleEdge edge) {
    if (!isVerticalTickLabels()) {
        return 0.0;
    }
    return edge == RectangleEdge.TOP
            ? Math.PI / 2.0 : -Math.PI / 2.0;
}

private TextAnchor getHorizontalTickAnchor(RectangleEdge edge) {
    if (isVerticalTickLabels()) {
        return TextAnchor.CENTER_RIGHT;
    }
    return edge == RectangleEdge.TOP
            ? TextAnchor.BOTTOM_CENTER : TextAnchor.TOP_CENTER;
}

private TextAnchor adjustOverlappingHorizontalTick(
        List ticks, CycleBoundTick lastTick, RectangleEdge edge) {

    TextAnchor lastAnchor = getOverlappingHorizontalAnchor(edge, true);
    TextAnchor currentAnchor = getOverlappingHorizontalAnchor(edge, false);

    ticks.remove(ticks.size() - 1);
    ticks.add(new CycleBoundTick(
            this.boundMappedToLastCycle,
            lastTick.getNumber(),
            lastTick.getText(),
            lastAnchor,
            lastAnchor,
            lastTick.getAngle()));

    this.internalMarkerWhenTicksOverlap = true;
    return currentAnchor;
}

private TextAnchor getOverlappingHorizontalAnchor(
        RectangleEdge edge, boolean previousTick) {

    boolean inverted = isInverted();

    if (isVerticalTickLabels()) {
        boolean useTop = previousTick ? !inverted : inverted;
        return useTop ? TextAnchor.TOP_RIGHT : TextAnchor.BOTTOM_RIGHT;
    }

    if (edge == RectangleEdge.TOP) {
        boolean useLeft = previousTick ? inverted : !inverted;
        return useLeft
                ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
    }

    boolean useLeft = previousTick ? inverted : !inverted;
    return useLeft ? TextAnchor.TOP_LEFT : TextAnchor.TOP_RIGHT;
}