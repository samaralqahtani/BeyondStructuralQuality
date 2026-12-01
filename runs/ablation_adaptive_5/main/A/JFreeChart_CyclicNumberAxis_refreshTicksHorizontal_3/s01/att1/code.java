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
            boolean cycleAfterTick =
                    currentTickValue + unit > upperValue && !cycled;
            float x = (float) valueToJava2D(
                    currentTickValue, dataArea, edge);

            TickLabelLayout layout = createTickLabelLayout(edge);
            if (lastTick != null
                    && lastX == x
                    && currentTickValue != cycleBound) {
                layout = adjustOverlappingTicks(
                        ticks, lastTick, layout, edge);
            }

            CycleBoundTick tick = new CycleBoundTick(
                    this.boundMappedToLastCycle,
                    Double.valueOf(currentTickValue),
                    formatTickLabel(currentTickValue),
                    layout.anchor,
                    layout.anchor,
                    layout.angle);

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
    } finally {
        this.boundMappedToLastCycle = originalBoundMapping;
    }
}

private String formatTickLabel(double value) {
    NumberFormat formatter = getNumberFormatOverride();
    return formatter != null
            ? formatter.format(value)
            : getTickUnit().valueToString(value);
}

private TickLabelLayout createTickLabelLayout(RectangleEdge edge) {
    if (isVerticalTickLabels()) {
        double angle = edge == RectangleEdge.TOP
                ? Math.PI / 2.0
                : -Math.PI / 2.0;
        return new TickLabelLayout(TextAnchor.CENTER_RIGHT, angle);
    }

    TextAnchor anchor = edge == RectangleEdge.TOP
            ? TextAnchor.BOTTOM_CENTER
            : TextAnchor.TOP_CENTER;
    return new TickLabelLayout(anchor, 0.0);
}

private TickLabelLayout adjustOverlappingTicks(
        List<CycleBoundTick> ticks,
        CycleBoundTick lastTick,
        TickLabelLayout layout,
        RectangleEdge edge) {
    TextAnchor previousAnchor = getOverlapAnchor(edge, true);
    replaceLastTick(ticks, lastTick, previousAnchor);

    this.internalMarkerWhenTicksOverlap = true;
    return new TickLabelLayout(
            getOverlapAnchor(edge, false),
            layout.angle);
}

private TextAnchor getOverlapAnchor(RectangleEdge edge,
                                    boolean previousTick) {
    boolean inverted = isInverted();

    if (isVerticalTickLabels()) {
        if (previousTick) {
            return inverted
                    ? TextAnchor.TOP_RIGHT
                    : TextAnchor.BOTTOM_RIGHT;
        }
        return inverted
                ? TextAnchor.BOTTOM_RIGHT
                : TextAnchor.TOP_RIGHT;
    }

    if (edge == RectangleEdge.TOP) {
        if (previousTick) {
            return inverted
                    ? TextAnchor.BOTTOM_LEFT
                    : TextAnchor.BOTTOM_RIGHT;
        }
        return inverted
                ? TextAnchor.BOTTOM_RIGHT
                : TextAnchor.BOTTOM_LEFT;
    }

    if (previousTick) {
        return inverted
                ? TextAnchor.TOP_LEFT
                : TextAnchor.TOP_RIGHT;
    }
    return inverted
            ? TextAnchor.TOP_RIGHT
            : TextAnchor.TOP_LEFT;
}

private void replaceLastTick(List<CycleBoundTick> ticks,
                             CycleBoundTick lastTick,
                             TextAnchor anchor) {
    CycleBoundTick replacement = new CycleBoundTick(
            this.boundMappedToLastCycle,
            lastTick.getNumber(),
            lastTick.getText(),
            anchor,
            anchor,
            lastTick.getAngle());
    ticks.set(ticks.size() - 1, replacement);
}

private static final class TickLabelLayout {
    private final TextAnchor anchor;
    private final double angle;

    private TickLabelLayout(TextAnchor anchor, double angle) {
        this.anchor = anchor;
        this.angle = angle;
    }
}