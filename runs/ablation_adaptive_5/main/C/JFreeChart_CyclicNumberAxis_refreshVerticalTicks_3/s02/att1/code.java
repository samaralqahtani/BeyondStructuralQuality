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
    boolean originalBoundMapping = this.boundMappedToLastCycle;
    NumberFormat formatter = getNumberFormatOverride();

    this.boundMappedToLastCycle = true;

    try {
        if (upperValue == cycleBound) {
            currentTickValue = calculateLowestVisibleTickValue();
            cycled = true;
        }

        NumberTick lastTick = null;
        float lastY = 0.0f;

        while (currentTickValue <= upperValue) {
            boolean cycleNow = !cycled
                    && currentTickValue + unit > upperValue;
            float y = (float) valueToJava2D(
                    currentTickValue, dataArea, edge);

            CycleBoundTick tick = createVerticalTick(
                    result, lastTick, lastY, y, currentTickValue,
                    cycleBound, formatTickLabel(currentTickValue, formatter),
                    edge);

            result.add(tick);
            lastTick = tick;
            lastY = y;

            if (currentTickValue == cycleBound) {
                this.internalMarkerCycleBoundTick = tick;
            }

            currentTickValue += unit;

            if (cycleNow) {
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
    if (formatter != null) {
        return formatter.format(value);
    }
    return getTickUnit().valueToString(value);
}

private CycleBoundTick createVerticalTick(List result,
                                          NumberTick lastTick,
                                          float lastY,
                                          float y,
                                          double value,
                                          double cycleBound,
                                          String label,
                                          RectangleEdge edge) {

    TextAnchor anchor = getDefaultVerticalTickAnchor(edge);
    double angle = getVerticalTickAngle(edge);

    if (lastTick != null && lastY == y && value != cycleBound) {
        replaceOverlappingTick(result, lastTick, edge);
        anchor = getCurrentOverlappingTickAnchor(edge);
        this.internalMarkerWhenTicksOverlap = true;
    }

    return new CycleBoundTick(
            this.boundMappedToLastCycle,
            new Double(value),
            label,
            anchor,
            anchor,
            angle);
}

private void replaceOverlappingTick(List result,
                                    NumberTick lastTick,
                                    RectangleEdge edge) {

    TextAnchor anchor = getPreviousOverlappingTickAnchor(edge);
    CycleBoundTick replacement = new CycleBoundTick(
            this.boundMappedToLastCycle,
            lastTick.getNumber(),
            lastTick.getText(),
            anchor,
            anchor,
            lastTick.getAngle());

    result.set(result.size() - 1, replacement);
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

private double getVerticalTickAngle(RectangleEdge edge) {
    if (!isVerticalTickLabels()) {
        return 0.0;
    }
    if (edge == RectangleEdge.LEFT) {
        return -Math.PI / 2.0;
    }
    return Math.PI / 2.0;
}

private TextAnchor getPreviousOverlappingTickAnchor(RectangleEdge edge) {
    if (isVerticalTickLabels()) {
        if (edge == RectangleEdge.LEFT) {
            return isInverted()
                    ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
        }
        return isInverted()
                ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
    }

    if (edge == RectangleEdge.LEFT) {
        return isInverted()
                ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
    }
    return isInverted()
            ? TextAnchor.BOTTOM_LEFT : TextAnchor.TOP_LEFT;
}

private TextAnchor getCurrentOverlappingTickAnchor(RectangleEdge edge) {
    if (isVerticalTickLabels()) {
        if (edge == RectangleEdge.LEFT) {
            return isInverted()
                    ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
        }
        return isInverted()
                ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
    }

    if (edge == RectangleEdge.LEFT) {
        return isInverted()
                ? TextAnchor.TOP_RIGHT : TextAnchor.BOTTOM_RIGHT;
    }
    return isInverted()
            ? TextAnchor.TOP_LEFT : TextAnchor.BOTTOM_LEFT;
}