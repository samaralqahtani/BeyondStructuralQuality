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
    NumberFormat formatter = getNumberFormatOverride();
    NumberTick lastTick = null;
    float lastY = 0.0f;

    this.boundMappedToLastCycle = true;

    try {
        if (upperValue == cycleBound) {
            currentTickValue = calculateLowestVisibleTickValue();
            cycled = true;
        }

        while (currentTickValue <= upperValue) {
            boolean cycleAfterTick =
                    currentTickValue + unit > upperValue && !cycled;
            float y = (float) valueToJava2D(
                    currentTickValue, dataArea, edge);
            boolean ticksOverlap = lastTick != null
                    && lastY == y
                    && currentTickValue != cycleBound;

            TextAnchor anchor = getVerticalTickAnchor(edge);
            if (ticksOverlap) {
                replaceOverlappingTick(result, lastTick, edge);
                anchor = getOverlappingVerticalTickAnchor(edge);
            }

            double angle = getVerticalTickAngle(edge);
            CycleBoundTick tick = new CycleBoundTick(
                    this.boundMappedToLastCycle,
                    new Double(currentTickValue),
                    formatVerticalTickLabel(currentTickValue, formatter),
                    anchor,
                    anchor,
                    angle);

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

private String formatVerticalTickLabel(double value,
                                       NumberFormat formatter) {
    if (formatter != null) {
        return formatter.format(value);
    }
    return getTickUnit().valueToString(value);
}

private TextAnchor getVerticalTickAnchor(RectangleEdge edge) {
    if (isVerticalTickLabels()) {
        return TextAnchor.BOTTOM_CENTER;
    }
    if (edge == RectangleEdge.LEFT) {
        return TextAnchor.CENTER_RIGHT;
    }
    return TextAnchor.CENTER_LEFT;
}

private double getVerticalTickAngle(RectangleEdge edge) {
    if (!isVerticalTickLabels()) {
        return 0.0;
    }
    if (edge == RectangleEdge.LEFT) {
        return -Math.PI / 2.0;
    }
    return Math.PI / 2.0;
}

private void replaceOverlappingTick(List ticks,
                                    NumberTick previousTick,
                                    RectangleEdge edge) {
    TextAnchor anchor = getPreviousOverlappingTickAnchor(edge);
    ticks.remove(ticks.size() - 1);
    ticks.add(new CycleBoundTick(
            this.boundMappedToLastCycle,
            previousTick.getNumber(),
            previousTick.getText(),
            anchor,
            anchor,
            previousTick.getAngle()));
    this.internalMarkerWhenTicksOverlap = true;
}

private TextAnchor getPreviousOverlappingTickAnchor(RectangleEdge edge) {
    boolean leftEdge = edge == RectangleEdge.LEFT;

    if (isVerticalTickLabels()) {
        if (leftEdge) {
            return isInverted()
                    ? TextAnchor.BOTTOM_LEFT
                    : TextAnchor.BOTTOM_RIGHT;
        }
        return isInverted()
                ? TextAnchor.BOTTOM_RIGHT
                : TextAnchor.BOTTOM_LEFT;
    }

    if (leftEdge) {
        return isInverted()
                ? TextAnchor.BOTTOM_RIGHT
                : TextAnchor.TOP_RIGHT;
    }
    return isInverted()
            ? TextAnchor.BOTTOM_LEFT
            : TextAnchor.TOP_LEFT;
}

private TextAnchor getOverlappingVerticalTickAnchor(RectangleEdge edge) {
    boolean leftEdge = edge == RectangleEdge.LEFT;

    if (isVerticalTickLabels()) {
        if (leftEdge) {
            return isInverted()
                    ? TextAnchor.BOTTOM_RIGHT
                    : TextAnchor.BOTTOM_LEFT;
        }
        return isInverted()
                ? TextAnchor.BOTTOM_LEFT
                : TextAnchor.BOTTOM_RIGHT;
    }

    if (leftEdge) {
        return isInverted()
                ? TextAnchor.TOP_RIGHT
                : TextAnchor.BOTTOM_RIGHT;
    }
    return isInverted()
            ? TextAnchor.TOP_LEFT
            : TextAnchor.BOTTOM_LEFT;
}