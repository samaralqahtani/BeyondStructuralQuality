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
        boolean verticalLabels = isVerticalTickLabels();
        double angle = calculateHorizontalTickAngle(verticalLabels, edge);

        while (currentTickValue <= upperValue) {
            boolean cycleAfterTick =
                    currentTickValue + unit > upperValue && !cycled;
            float x = (float) valueToJava2D(
                    currentTickValue, dataArea, edge);
            boolean ticksOverlap = lastTick != null
                    && lastX == x
                    && currentTickValue != cycleBound;

            TextAnchor anchor = getHorizontalTickAnchor(
                    edge, verticalLabels, ticksOverlap, false);

            if (ticksOverlap) {
                TextAnchor lastTickAnchor = getHorizontalTickAnchor(
                        edge, verticalLabels, true, true);
                replaceLastTick(result, lastTick, lastTickAnchor);
                this.internalMarkerWhenTicksOverlap = true;
            }

            CycleBoundTick tick = new CycleBoundTick(
                    this.boundMappedToLastCycle,
                    new Double(currentTickValue),
                    formatTickLabel(currentTickValue),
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

private double calculateHorizontalTickAngle(boolean verticalLabels,
                                            RectangleEdge edge) {
    if (!verticalLabels) {
        return 0.0;
    }
    if (edge == RectangleEdge.TOP) {
        return Math.PI / 2.0;
    }
    return -Math.PI / 2.0;
}

private TextAnchor getHorizontalTickAnchor(RectangleEdge edge,
                                           boolean verticalLabels,
                                           boolean overlap,
                                           boolean previousTick) {
    if (verticalLabels) {
        if (!overlap) {
            return TextAnchor.CENTER_RIGHT;
        }
        if (previousTick == isInverted()) {
            return TextAnchor.TOP_RIGHT;
        }
        return TextAnchor.BOTTOM_RIGHT;
    }

    boolean topEdge = edge == RectangleEdge.TOP;
    if (!overlap) {
        return topEdge
                ? TextAnchor.BOTTOM_CENTER
                : TextAnchor.TOP_CENTER;
    }

    boolean useLeftAnchor = previousTick == isInverted();
    if (topEdge) {
        return useLeftAnchor
                ? TextAnchor.BOTTOM_LEFT
                : TextAnchor.BOTTOM_RIGHT;
    }
    return useLeftAnchor
            ? TextAnchor.TOP_LEFT
            : TextAnchor.TOP_RIGHT;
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
            lastTick.getAngle()));
}