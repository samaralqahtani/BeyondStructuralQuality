protected List refreshTicksHorizontal(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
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

    if (upperValue == cycleBound) {
        currentTickValue = calculateLowestVisibleTickValue();
        cycled = true;
        this.boundMappedToLastCycle = true;
    }

    CycleBoundTick lastTick = null;
    float lastX = 0.0f;

    while (currentTickValue <= upperValue) {
        boolean cycleNow = shouldCycle(currentTickValue, unit, upperValue, cycled);

        float x = (float) valueToJava2D(currentTickValue, dataArea, edge);
        String tickLabel = formatTickLabel(currentTickValue);
        TextAnchor[] anchors = determineAnchors(edge, x, lastX, currentTickValue, cycleBound, lastTick);

        CycleBoundTick tick = new CycleBoundTick(
            this.boundMappedToLastCycle,
            new Double(currentTickValue),
            tickLabel,
            anchors[0],
            anchors[1],
            anchors[2] == null ? 0.0 : (double) anchors[2]
        );

        if (currentTickValue == cycleBound) {
            this.internalMarkerCycleBoundTick = tick;
        }

        if (anchors[3] != null) {
            result.remove(result.size() - 1);
            result.add(anchors[3]);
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

    this.boundMappedToLastCycle = originalBoundMapping;
    return result;
}

private boolean shouldCycle(double currentTickValue, double unit, double upperValue, boolean cycled) {
    return (currentTickValue + unit > upperValue) && !cycled;
}

private String formatTickLabel(double currentTickValue) {
    NumberFormat formatter = getNumberFormatOverride();
    return (formatter != null) ? formatter.format(currentTickValue) : getTickUnit().valueToString(currentTickValue);
}

private TextAnchor[] determineAnchors(RectangleEdge edge, float x, float lastX, double currentTickValue, double cycleBound, CycleBoundTick lastTick) {
    TextAnchor anchor = null;
    TextAnchor rotationAnchor = null;
    Double angle = null;
    CycleBoundTick updatedLastTick = null;

    if (isVerticalTickLabels()) {
        angle = (edge == RectangleEdge.TOP) ? Math.PI / 2.0 : -Math.PI / 2.0;
        anchor = TextAnchor.CENTER_RIGHT;

        if (ticksOverlap(lastTick, lastX, x, currentTickValue, cycleBound)) {
            anchor = isInverted() ? TextAnchor.TOP_RIGHT : TextAnchor.BOTTOM_RIGHT;
            updatedLastTick = updateLastTick(lastTick, anchor);
            anchor = isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
        }
        rotationAnchor = anchor;
    } else {
        anchor = (edge == RectangleEdge.TOP) ? TextAnchor.BOTTOM_CENTER : TextAnchor.TOP_CENTER;

        if (ticksOverlap(lastTick, lastX, x, currentTickValue, cycleBound)) {
            anchor = adjustHorizontalAnchor(edge, isInverted());
            updatedLastTick = updateLastTick(lastTick, anchor);
            anchor = adjustHorizontalAnchor(edge, !isInverted());
        }
        rotationAnchor = anchor;
    }

    return new TextAnchor[]{anchor, rotationAnchor, angle, updatedLastTick};
}

private boolean ticksOverlap(CycleBoundTick lastTick, float lastX, float x, double currentTickValue, double cycleBound) {
    return (lastTick != null) && (lastX == x) && (currentTickValue != cycleBound);
}

private CycleBoundTick updateLastTick(CycleBoundTick lastTick, TextAnchor anchor) {
    this.internalMarkerWhenTicksOverlap = true;
    return new CycleBoundTick(
        this.boundMappedToLastCycle,
        lastTick.getNumber(),
        lastTick.getText(),
        anchor,
        anchor,
        lastTick.getAngle()
    );
}

private TextAnchor adjustHorizontalAnchor(RectangleEdge edge, boolean inverted) {
    if (edge == RectangleEdge.TOP) {
        return inverted ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
    } else {
        return inverted ? TextAnchor.TOP_LEFT : TextAnchor.TOP_RIGHT;
    }
}