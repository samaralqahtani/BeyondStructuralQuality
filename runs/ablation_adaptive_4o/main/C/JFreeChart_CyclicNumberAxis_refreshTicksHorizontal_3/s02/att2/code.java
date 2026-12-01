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

        double xx = valueToJava2D(currentTickValue, dataArea, edge);
        String tickLabel = formatTickLabel(currentTickValue);

        float x = (float) xx;
        TickLabelInfo tickLabelInfo = determineTickLabelInfo(edge, x, lastX, currentTickValue, cycleBound, lastTick);

        if (tickLabelInfo.updateLastTick) {
            updateLastTick(result, lastTick, tickLabelInfo.anchor);
        }

        CycleBoundTick tick = createCycleBoundTick(currentTickValue, tickLabel, tickLabelInfo);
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

private TickLabelInfo determineTickLabelInfo(RectangleEdge edge, float x, float lastX, double currentTickValue, double cycleBound, CycleBoundTick lastTick) {
    TextAnchor anchor = null;
    TextAnchor rotationAnchor = null;
    double angle = 0.0;

    if (isVerticalTickLabels()) {
        angle = (edge == RectangleEdge.TOP) ? Math.PI / 2.0 : -Math.PI / 2.0;
        anchor = TextAnchor.CENTER_RIGHT;
    } else {
        anchor = (edge == RectangleEdge.TOP) ? TextAnchor.BOTTOM_CENTER : TextAnchor.TOP_CENTER;
    }

    boolean updateLastTick = (lastTick != null) && (lastX == x) && (currentTickValue != cycleBound);
    if (updateLastTick) {
        anchor = adjustAnchorForOverlap(edge, anchor);
        this.internalMarkerWhenTicksOverlap = true;
    }

    rotationAnchor = anchor;
    return new TickLabelInfo(anchor, rotationAnchor, angle, updateLastTick);
}

private TextAnchor adjustAnchorForOverlap(RectangleEdge edge, TextAnchor anchor) {
    if (isInverted()) {
        return (edge == RectangleEdge.TOP) ? TextAnchor.BOTTOM_LEFT : TextAnchor.TOP_LEFT;
    } else {
        return (edge == RectangleEdge.TOP) ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
    }
}

private void updateLastTick(List result, CycleBoundTick lastTick, TextAnchor anchor) {
    result.remove(result.size() - 1);
    result.add(new CycleBoundTick(
        this.boundMappedToLastCycle,
        lastTick.getNumber(),
        lastTick.getText(),
        anchor,
        anchor,
        lastTick.getAngle()
    ));
}

private CycleBoundTick createCycleBoundTick(double currentTickValue, String tickLabel, TickLabelInfo tickLabelInfo) {
    return new CycleBoundTick(
        this.boundMappedToLastCycle,
        new Double(currentTickValue),
        tickLabel,
        tickLabelInfo.anchor,
        tickLabelInfo.rotationAnchor,
        tickLabelInfo.angle
    );
}

private static class TickLabelInfo {
    final TextAnchor anchor;
    final TextAnchor rotationAnchor;
    final double angle;
    final boolean updateLastTick;

    TickLabelInfo(TextAnchor anchor, TextAnchor rotationAnchor, double angle, boolean updateLastTick) {
        this.anchor = anchor;
        this.rotationAnchor = rotationAnchor;
        this.angle = angle;
        this.updateLastTick = updateLastTick;
    }
}