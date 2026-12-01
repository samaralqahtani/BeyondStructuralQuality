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
        TextAnchor anchor = anchors[0];
        TextAnchor rotationAnchor = anchors[1];
        double angle = anchors[2] == TextAnchor.CENTER_RIGHT ? Math.PI / 2.0 : -Math.PI / 2.0;

        CycleBoundTick tick = new CycleBoundTick(
            this.boundMappedToLastCycle,
            new Double(currentTickValue),
            tickLabel,
            anchor,
            rotationAnchor,
            angle
        );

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

private TextAnchor[] determineAnchors(RectangleEdge edge, float x, float lastX, double currentTickValue, double cycleBound, CycleBoundTick lastTick) {
    TextAnchor anchor = null;
    TextAnchor rotationAnchor = null;

    if (isVerticalTickLabels()) {
        anchor = TextAnchor.CENTER_RIGHT;
        if (shouldUpdateLastTick(x, lastX, currentTickValue, cycleBound, lastTick)) {
            updateLastTick(lastTick, TextAnchor.TOP_RIGHT, TextAnchor.BOTTOM_RIGHT);
            anchor = isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
        }
        rotationAnchor = anchor;
    } else {
        anchor = (edge == RectangleEdge.TOP) ? TextAnchor.BOTTOM_CENTER : TextAnchor.TOP_CENTER;
        if (shouldUpdateLastTick(x, lastX, currentTickValue, cycleBound, lastTick)) {
            updateLastTick(lastTick, TextAnchor.BOTTOM_LEFT, TextAnchor.BOTTOM_RIGHT);
            anchor = isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
        }
        rotationAnchor = anchor;
    }

    return new TextAnchor[]{anchor, rotationAnchor, anchor};
}

private boolean shouldUpdateLastTick(float x, float lastX, double currentTickValue, double cycleBound, CycleBoundTick lastTick) {
    return (lastTick != null) && (lastX == x) && (currentTickValue != cycleBound);
}

private void updateLastTick(CycleBoundTick lastTick, TextAnchor invertedAnchor, TextAnchor nonInvertedAnchor) {
    TextAnchor anchor = isInverted() ? invertedAnchor : nonInvertedAnchor;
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