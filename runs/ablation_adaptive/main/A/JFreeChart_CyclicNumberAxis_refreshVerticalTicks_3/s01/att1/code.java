protected List refreshVerticalTicks(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    List result = new ArrayList();
    setGraphicsFont(g2);
    setAutoTickUnitSelection(g2, dataArea, edge);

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

        TextAnchor[] anchors = getAnchors(edge, lastTick, lastY, currentTickValue, cycleBound, result);
        TextAnchor anchor = anchors[0];
        TextAnchor rotationAnchor = anchors[1];
        double angle = getAngle(edge);

        CycleBoundTick tick = new CycleBoundTick(this.boundMappedToLastCycle, new Double(currentTickValue), tickLabel, anchor, rotationAnchor, angle);
        setInternalMarkerCycleBoundTick(currentTickValue, cycleBound, tick);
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

private void setGraphicsFont(Graphics2D g2) {
    Font tickLabelFont = getTickLabelFont();
    g2.setFont(tickLabelFont);
}

private void setAutoTickUnitSelection(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    if (isAutoTickUnitSelection()) {
        selectAutoTickUnit(g2, dataArea, edge);
    }
}

private boolean checkCycleNow(double currentTickValue, double unit, double upperValue, boolean cycled) {
    return (currentTickValue + unit > upperValue) && !cycled;
}

private String getTickLabel(double currentTickValue) {
    NumberFormat formatter = getNumberFormatOverride();
    if (formatter != null) {
        return formatter.format(currentTickValue);
    } else {
        return getTickUnit().valueToString(currentTickValue);
    }
}

private TextAnchor[] getAnchors(RectangleEdge edge, NumberTick lastTick, float lastY, double currentTickValue, double cycleBound, List result) {
    TextAnchor anchor;
    TextAnchor rotationAnchor;
    if (isVerticalTickLabels()) {
        anchor = getVerticalAnchor(edge, lastTick, lastY, currentTickValue, cycleBound, result);
        rotationAnchor = anchor;
    } else {
        anchor = getHorizontalAnchor(edge, lastTick, lastY, currentTickValue, cycleBound, result);
        rotationAnchor = anchor;
    }
    return new TextAnchor[]{anchor, rotationAnchor};
}

private double getAngle(RectangleEdge edge) {
    return edge == RectangleEdge.LEFT ? -Math.PI / 2.0 : Math.PI / 2.0;
}

private void setInternalMarkerCycleBoundTick(double currentTickValue, double cycleBound, CycleBoundTick tick) {
    if (currentTickValue == cycleBound) {
        this.internalMarkerCycleBoundTick = tick;
    }
}