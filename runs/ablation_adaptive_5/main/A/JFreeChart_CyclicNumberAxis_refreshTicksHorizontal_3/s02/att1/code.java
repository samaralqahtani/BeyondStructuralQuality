protected List refreshTicksHorizontal(Graphics2D g2,
                                      Rectangle2D dataArea,
                                      RectangleEdge edge) {

    List<CycleBoundTick> ticks = new java.util.ArrayList<CycleBoundTick>();

    g2.setFont(getTickLabelFont());
    if (isAutoTickUnitSelection()) {
        selectAutoTickUnit(g2, dataArea, edge);
    }

    double unit = getTickUnit().getSize();
    double cycleBound = getCycleBound();
    double upperValue = getRange().getUpperBound();
    double currentTickValue = Math.ceil(cycleBound / unit) * unit;
    boolean cycled = false;

    boolean previousBoundMapping = this.boundMappedToLastCycle;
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
            boolean cycleAfterTick =
                    currentTickValue + unit > upperValue && !cycled;
            float x = (float) valueToJava2D(
                    currentTickValue, dataArea, edge);

            TextAnchor anchor = getDefaultHorizontalTickAnchor(edge);
            double angle = getHorizontalTickAngle(edge);

            boolean overlapsPreviousTick = lastTick != null
                    && lastX == x
                    && currentTickValue != cycleBound;

            if (overlapsPreviousTick) {
                TextAnchor previousAnchor =
                        getOverlappingHorizontalTickAnchor(edge, true);
                replaceLastTick(ticks, lastTick, previousAnchor);

                this.internalMarkerWhenTicksOverlap = true;
                anchor = getOverlappingHorizontalTickAnchor(edge, false);
            }

            CycleBoundTick tick = new CycleBoundTick(
                    this.boundMappedToLastCycle,
                    Double.valueOf(currentTickValue),
                    formatTickLabel(currentTickValue),
                    anchor,
                    anchor,
                    angle);

            if (currentTickValue == cycleBound) {
                this.internalMarkerCycleBoundTick = tick;
            }

            ticks.add(tick);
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

        return ticks;
    }
    finally {
        this.boundMappedToLastCycle = previousBoundMapping;
    }
}

private String formatTickLabel(double value) {
    NumberFormat formatter = getNumberFormatOverride();
    return formatter != null
            ? formatter.format(value)
            : getTickUnit().valueToString(value);
}

private TextAnchor getDefaultHorizontalTickAnchor(RectangleEdge edge) {
    if (isVerticalTickLabels()) {
        return TextAnchor.CENTER_RIGHT;
    }
    return edge == RectangleEdge.TOP
            ? TextAnchor.BOTTOM_CENTER
            : TextAnchor.TOP_CENTER;
}

private double getHorizontalTickAngle(RectangleEdge edge) {
    if (!isVerticalTickLabels()) {
        return 0.0;
    }
    return edge == RectangleEdge.TOP
            ? Math.PI / 2.0
            : -Math.PI / 2.0;
}

private TextAnchor getOverlappingHorizontalTickAnchor(
        RectangleEdge edge, boolean previousTick) {

    boolean inverted = isInverted();

    if (isVerticalTickLabels()) {
        boolean useTop = previousTick ? inverted : !inverted;
        return useTop ? TextAnchor.TOP_RIGHT : TextAnchor.BOTTOM_RIGHT;
    }

    if (edge == RectangleEdge.TOP) {
        boolean useLeft = previousTick ? inverted : !inverted;
        return useLeft ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
    }

    boolean useLeft = previousTick ? inverted : !inverted;
    return useLeft ? TextAnchor.TOP_LEFT : TextAnchor.TOP_RIGHT;
}

private void replaceLastTick(List<CycleBoundTick> ticks,
                             CycleBoundTick tick,
                             TextAnchor anchor) {
    ticks.set(ticks.size() - 1, new CycleBoundTick(
            this.boundMappedToLastCycle,
            tick.getNumber(),
            tick.getText(),
            anchor,
            anchor,
            tick.getAngle()));
}