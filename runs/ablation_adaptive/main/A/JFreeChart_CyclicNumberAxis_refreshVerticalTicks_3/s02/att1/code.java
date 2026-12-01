protected List refreshVerticalTicks(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    List result = new ArrayList();
    setupGraphicsContext(g2);
    double unit = getTickUnit().getSize();
    double cycleBound = getCycleBound();
    double currentTickValue = Math.ceil(cycleBound / unit) * unit;
    double upperValue = getRange().getUpperBound();
    boolean cycled = false;
    boolean boundMapping = this.boundMappedToLastCycle;
    this.boundMappedToLastCycle = true;
    NumberTick lastTick = null;
    float lastY = 0.0f;
    if (upperValue == cycleBound) {
        currentTickValue = calculateLowestVisibleTickValue();
        cycled = true;
        this.boundMappedToLastCycle = true;
    }
    while (currentTickValue <= upperValue) {
        boolean cyclenow = checkCycleNow(currentTickValue, unit, upperValue, cycled);
        double yy = valueToJava2D(currentTickValue, dataArea, edge);
        String tickLabel = getTickLabel(currentTickValue);
        float y = (float) yy;
        TextAnchor[] anchors = getAnchors(edge, isVerticalTickLabels(), lastTick, lastY, currentTickValue, cycleBound, result);
        CycleBoundTick tick = new CycleBoundTick(this.boundMappedToLastCycle, new Double(currentTickValue), tickLabel, anchors[0], anchors[1], anchors[2].getRotation());
        updateInternalMarkers(currentTickValue, cycleBound, tick);
        result.add(tick);
        lastTick = tick;
        lastY = y;
        currentTickValue += unit;
        if (cyclenow) {
            currentTickValue = calculateLowestVisibleTickValue();
            upperValue = cycleBound;
            cycled = true;
            this.boundMappedToLastCycle = false;
        }
    }
    this.boundMappedToLastCycle = boundMapping;
    return result;
}

private void setupGraphicsContext(Graphics2D g2) {
    Font tickLabelFont = getTickLabelFont();
    g2.setFont(tickLabelFont);
    if (isAutoTickUnitSelection()) {
        selectAutoTickUnit(g2, dataArea, edge);
    }
}

private boolean checkCycleNow(double currentTickValue, double unit, double upperValue, boolean cycled) {
    return (currentTickValue + unit > upperValue) && !cycled;
}

private String getTickLabel(double currentTickValue) {
    NumberFormat formatter = getNumberFormatOverride();
    return formatter != null ? formatter.format(currentTickValue) : getTickUnit().valueToString(currentTickValue);
}

private TextAnchor[] getAnchors(RectangleEdge edge, boolean isVertical, NumberTick lastTick, float lastY, double currentTickValue, double cycleBound, List result) {
    TextAnchor anchor = null;
    TextAnchor rotationAnchor = null;
    double angle = 0.0;
    if (isVertical) {
        anchor = getVerticalAnchor(edge, lastTick, lastY, currentTickValue, cycleBound, result);
        rotationAnchor = anchor;
        angle = edge == RectangleEdge.LEFT ? -Math.PI / 2.0 : Math.PI / 2.0;
    } else {
        anchor = getHorizontalAnchor(edge, lastTick, lastY, currentTickValue, cycleBound, result);
        rotationAnchor = anchor;
    }
    return new TextAnchor[]{anchor, rotationAnchor, new TextAnchor(angle)};
}

private TextAnchor getVerticalAnchor(RectangleEdge edge, NumberTick lastTick, float lastY, double currentTickValue, double cycleBound, List result) {
    TextAnchor anchor = TextAnchor.BOTTOM_CENTER;
    if ((lastTick != null) && (lastY == y) && (currentTickValue != cycleBound)) {
        anchor = updateAnchorAndTick(edge, lastTick, anchor, result);
    }
    return anchor;
}

private TextAnchor getHorizontalAnchor(RectangleEdge edge, NumberTick lastTick, float lastY, double currentTickValue, double cycleBound, List result) {
    TextAnchor anchor = edge == RectangleEdge.LEFT ? TextAnchor.CENTER_RIGHT : TextAnchor.CENTER_LEFT;
    if ((lastTick != null) && (lastY == y) && (currentTickValue != cycleBound)) {
        anchor = updateAnchorAndTick(edge, lastTick, anchor, result);
    }
    return anchor;
}

private TextAnchor updateAnchorAndTick(RectangleEdge edge, NumberTick lastTick, TextAnchor anchor, List result) {
    anchor = isInverted() ? (edge == RectangleEdge.LEFT ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT) : (edge == RectangleEdge.LEFT ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT);
    result.remove(result.size() - 1);
    result.add(new CycleBoundTick(this.boundMappedToLastCycle, lastTick.getNumber(), lastTick.getText(), anchor, anchor, lastTick.getAngle()));
    this.internalMarkerWhenTicksOverlap = true;
    return isInverted() ? (edge == RectangleEdge.LEFT ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT) : (edge == RectangleEdge.LEFT ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT);
}

private void updateInternalMarkers(double currentTickValue, double cycleBound, CycleBoundTick tick) {
    if (currentTickValue == cycleBound) {
        this.internalMarkerCycleBoundTick = tick;
    }
}