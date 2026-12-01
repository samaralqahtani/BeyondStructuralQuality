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

    CycleBoundTick lastTick = null;
    float lastX = 0.0f;

    try {
        if (upperValue == cycleBound) {
            currentTickValue = calculateLowestVisibleTickValue();
            cycled = true;
            this.boundMappedToLastCycle = true;
        }

        while (currentTickValue <= upperValue) {
            boolean cycleAfterTick =
                currentTickValue + unit > upperValue && !cycled;

            float x = (float) valueToJava2D(
                currentTickValue, dataArea, edge
            );
            boolean ticksOverlap = lastTick != null
                && lastX == x
                && currentTickValue != cycleBound;

            TextAnchor anchor = createHorizontalTickAnchor(
                result, lastTick, edge, ticksOverlap
            );
            double angle = calculateHorizontalTickAngle(edge);

            CycleBoundTick tick = new CycleBoundTick(
                this.boundMappedToLastCycle,
                new Double(currentTickValue),
                formatTickLabel(currentTickValue),
                anchor,
                anchor,
                angle
            );

            if (currentTickValue == cycleBound) {
                this.internalMarkerCycleBoundTick = tick;
            }

            result.add(tick);
            lastTick = tick;
            lastX = x;
            currentTickValue += unit;

            if (cycleAfterTick) {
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

private String formatTickLabel(double value) {
    NumberFormat formatter = getNumberFormatOverride();
    if (formatter != null) {
        return formatter.format(value);
    }
    return getTickUnit().valueToString(value);
}

private double calculateHorizontalTickAngle(RectangleEdge edge) {
    if (!isVerticalTickLabels()) {
        return 0.0;
    }
    return edge == RectangleEdge.TOP
        ? Math.PI / 2.0 : -Math.PI / 2.0;
}

private TextAnchor createHorizontalTickAnchor(List ticks,
                                              CycleBoundTick lastTick,
                                              RectangleEdge edge,
                                              boolean ticksOverlap) {

    if (!ticksOverlap) {
        return getDefaultHorizontalTickAnchor(edge);
    }

    TextAnchor previousAnchor = getOverlapAnchor(edge, true);
    replaceLastTick(ticks, lastTick, previousAnchor);
    this.internalMarkerWhenTicksOverlap = true;

    return getOverlapAnchor(edge, false);
}

private TextAnchor getDefaultHorizontalTickAnchor(RectangleEdge edge) {
    if (isVerticalTickLabels()) {
        return TextAnchor.CENTER_RIGHT;
    }
    return edge == RectangleEdge.TOP
        ? TextAnchor.BOTTOM_CENTER : TextAnchor.TOP_CENTER;
}

private TextAnchor getOverlapAnchor(RectangleEdge edge,
                                    boolean previousTick) {

    boolean inverted = isInverted();

    if (isVerticalTickLabels()) {
        if (previousTick) {
            return inverted
                ? TextAnchor.TOP_RIGHT : TextAnchor.BOTTOM_RIGHT;
        }
        return inverted
            ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
    }

    if (edge == RectangleEdge.TOP) {
        if (previousTick) {
            return inverted
                ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
        }
        return inverted
            ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
    }

    if (previousTick) {
        return inverted
            ? TextAnchor.TOP_LEFT : TextAnchor.TOP_RIGHT;
    }
    return inverted
        ? TextAnchor.TOP_RIGHT : TextAnchor.TOP_LEFT;
}

private void replaceLastTick(List ticks,
                             CycleBoundTick lastTick,
                             TextAnchor anchor) {

    ticks.remove(ticks.size() - 1);
    ticks.add(new CycleBoundTick(
        this.boundMappedToLastCycle,
        lastTick.getNumber(),
        lastTick.getText(),
        anchor,
        anchor,
        lastTick.getAngle()
    ));
}