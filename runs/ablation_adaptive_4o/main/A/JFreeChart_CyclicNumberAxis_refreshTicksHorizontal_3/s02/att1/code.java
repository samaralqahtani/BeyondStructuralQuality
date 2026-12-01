protected List<CycleBoundTick> refreshTicksHorizontal(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    List<CycleBoundTick> result = new ArrayList<>();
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
        TickLabelInfo labelInfo = determineTickLabelInfo(edge, x, lastX, currentTickValue, cycleBound, lastTick);

        if (labelInfo.overlap) {
            updateLastTick(result, lastTick, labelInfo.anchor);
        }

        CycleBoundTick tick = createTick(currentTickValue, tickLabel, labelInfo);
        if (currentTickValue == cycleBound) {
            this.internalMarkerCycleBoundTick = tick;
        }

        result.add(tick);
        lastTick = tick;
        lastX = x;

        currentTickValue = updateTickValue(currentTickValue, unit, cycleNow, cycled);
        if (cycleNow) {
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
    boolean overlap = (lastTick != null) && (lastX == x) && (currentTickValue != cycleBound);

    if (isVerticalTickLabels()) {
        angle = (edge == RectangleEdge.TOP) ? Math.PI / 2.0 : -Math.PI / 2.0;
        anchor = overlap ? getVerticalOverlapAnchor() : TextAnchor.CENTER_RIGHT;
    } else {
        anchor = (edge == RectangleEdge.TOP) ? TextAnchor.BOTTOM_CENTER : TextAnchor.TOP_CENTER;
        if (overlap) {
            anchor = getHorizontalOverlapAnchor(edge);
        }
    }
    rotationAnchor = anchor;

    return new TickLabelInfo(anchor, rotationAnchor, angle, overlap);
}

private TextAnchor getVerticalOverlapAnchor() {
    return isInverted() ? TextAnchor.TOP_RIGHT : TextAnchor.BOTTOM_RIGHT;
}

private TextAnchor getHorizontalOverlapAnchor(RectangleEdge edge) {
    if (edge == RectangleEdge.TOP) {
        return isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
    } else {
        return isInverted() ? TextAnchor.TOP_LEFT : TextAnchor.TOP_RIGHT;
    }
}

private void updateLastTick(List<CycleBoundTick> result, CycleBoundTick lastTick, TextAnchor anchor) {
    result.remove(result.size() - 1);
    result.add(new CycleBoundTick(
        this.boundMappedToLastCycle,
        lastTick.getNumber(),
        lastTick.getText(),
        anchor,
        anchor,
        lastTick.getAngle()
    ));
    this.internalMarkerWhenTicksOverlap = true;
}

private CycleBoundTick createTick(double currentTickValue, String tickLabel, TickLabelInfo labelInfo) {
    return new CycleBoundTick(
        this.boundMappedToLastCycle,
        currentTickValue,
        tickLabel,
        labelInfo.anchor,
        labelInfo.rotationAnchor,
        labelInfo.angle
    );
}

private double updateTickValue(double currentTickValue, double unit, boolean cycleNow, boolean cycled) {
    return cycleNow ? calculateLowestVisibleTickValue() : currentTickValue + unit;
}

private static class TickLabelInfo {
    final TextAnchor anchor;
    final TextAnchor rotationAnchor;
    final double angle;
    final boolean overlap;

    TickLabelInfo(TextAnchor anchor, TextAnchor rotationAnchor, double angle, boolean overlap) {
        this.anchor = anchor;
        this.rotationAnchor = rotationAnchor;
        this.angle = angle;
        this.overlap = overlap;
    }
}