protected List refreshTicksHorizontal(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    List result = new java.util.ArrayList();
    g2.setFont(getTickLabelFont());

    if (isAutoTickUnitSelection()) {
        selectAutoTickUnit(g2, dataArea, edge);
    }

    double unit = getTickUnit().getSize();
    double cycleBound = getCycleBound();
    double upperValue = getRange().getUpperBound();
    double currentTickValue = calculateInitialTickValue(cycleBound, unit, upperValue);

    boolean cycled = (upperValue == cycleBound);
    boolean originalBoundMapping = this.boundMappedToLastCycle;
    this.boundMappedToLastCycle = cycled;

    CycleBoundTick lastTick = null;
    float lastX = 0.0f;

    while (currentTickValue <= upperValue) {
        boolean cycleNow = shouldCycle(currentTickValue, unit, upperValue, cycled);
        float x = (float) valueToJava2D(currentTickValue, dataArea, edge);

        String tickLabel = formatTickLabel(currentTickValue);
        TickAttributes tickAttributes = determineTickAttributes(edge, x, lastX, currentTickValue, cycleBound, lastTick);

        CycleBoundTick tick = createCycleBoundTick(currentTickValue, tickLabel, tickAttributes);

        if (currentTickValue == cycleBound) {
            this.internalMarkerCycleBoundTick = tick;
        }

        result.add(tick);
        lastTick = tick;
        lastX = x;

        currentTickValue = updateTickValue(currentTickValue, unit, cycleNow, cycleBound);
        if (cycleNow) {
            upperValue = cycleBound;
            cycled = true;
            this.boundMappedToLastCycle = true;
        }
    }

    this.boundMappedToLastCycle = originalBoundMapping;
    return result;
}

private double calculateInitialTickValue(double cycleBound, double unit, double upperValue) {
    if (upperValue == cycleBound) {
        return calculateLowestVisibleTickValue();
    }
    return Math.ceil(cycleBound / unit) * unit;
}

private boolean shouldCycle(double currentTickValue, double unit, double upperValue, boolean cycled) {
    return (currentTickValue + unit > upperValue) && !cycled;
}

private String formatTickLabel(double currentTickValue) {
    NumberFormat formatter = getNumberFormatOverride();
    return (formatter != null) ? formatter.format(currentTickValue) : getTickUnit().valueToString(currentTickValue);
}

private TickAttributes determineTickAttributes(RectangleEdge edge, float x, float lastX, double currentTickValue, double cycleBound, CycleBoundTick lastTick) {
    TextAnchor anchor;
    TextAnchor rotationAnchor;
    double angle = 0.0;

    if (isVerticalTickLabels()) {
        angle = (edge == RectangleEdge.TOP) ? Math.PI / 2.0 : -Math.PI / 2.0;
        anchor = TextAnchor.CENTER_RIGHT;

        if (shouldAdjustForOverlap(lastTick, x, lastX, currentTickValue, cycleBound)) {
            anchor = adjustForOverlap(lastTick, anchor);
        }
        rotationAnchor = anchor;
    } else {
        anchor = (edge == RectangleEdge.TOP) ? TextAnchor.BOTTOM_CENTER : TextAnchor.TOP_CENTER;

        if (shouldAdjustForOverlap(lastTick, x, lastX, currentTickValue, cycleBound)) {
            anchor = adjustForOverlap(lastTick, anchor);
        }
        rotationAnchor = anchor;
    }

    return new TickAttributes(anchor, rotationAnchor, angle);
}

private boolean shouldAdjustForOverlap(CycleBoundTick lastTick, float x, float lastX, double currentTickValue, double cycleBound) {
    return (lastTick != null) && (lastX == x) && (currentTickValue != cycleBound);
}

private TextAnchor adjustForOverlap(CycleBoundTick lastTick, TextAnchor anchor) {
    this.internalMarkerWhenTicksOverlap = true;
    return isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
}

private double updateTickValue(double currentTickValue, double unit, boolean cycleNow, double cycleBound) {
    return cycleNow ? calculateLowestVisibleTickValue() : currentTickValue + unit;
}

private CycleBoundTick createCycleBoundTick(double currentTickValue, String tickLabel, TickAttributes tickAttributes) {
    return new CycleBoundTick(
        this.boundMappedToLastCycle,
        new Double(currentTickValue), // Explicit boxing for compatibility
        tickLabel,
        tickAttributes.anchor,
        tickAttributes.rotationAnchor,
        tickAttributes.angle
    );
}

private static class TickAttributes {
    final TextAnchor anchor;
    final TextAnchor rotationAnchor;
    final double angle;

    TickAttributes(TextAnchor anchor, TextAnchor rotationAnchor, double angle) {
        this.anchor = anchor;
        this.rotationAnchor = rotationAnchor;
        this.angle = angle;
    }
}