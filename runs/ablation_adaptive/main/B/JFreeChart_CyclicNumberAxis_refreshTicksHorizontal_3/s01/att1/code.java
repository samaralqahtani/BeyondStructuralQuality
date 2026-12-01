protected List refreshTicksHorizontal(Graphics2D g2,
                                      Rectangle2D dataArea,
                                      RectangleEdge edge) {

    List result = new ArrayList();

    g2.setFont(getTickLabelFont());

    if (isAutoTickUnitSelection()) {
        selectAutoTickUnit(g2, dataArea, edge);
    }

    TickValues tickValues = calculateTickValues();

    while (tickValues.currentTickValue <= tickValues.upperValue) {
        tickValues = updateTickValues(tickValues);

        CycleBoundTick tick = createTick(tickValues, dataArea, edge);
        if (tickValues.currentTickValue == tickValues.cycleBound) {
            this.internalMarkerCycleBoundTick = tick;
        }
        result.add(tick);

        tickValues.currentTickValue += getTickUnit().getSize();

        if (tickValues.cycleNow) {
            tickValues.currentTickValue = calculateLowestVisibleTickValue();
            tickValues.upperValue = tickValues.cycleBound;
            tickValues.cycled = true;
            this.boundMappedToLastCycle = true;
        }
    }
    this.boundMappedToLastCycle = tickValues.boundMapping;
    return result;
}

private TickValues calculateTickValues() {
    double unit = getTickUnit().getSize();
    double cycleBound = getCycleBound();
    double currentTickValue = Math.ceil(cycleBound / unit) * unit;
    double upperValue = getRange().getUpperBound();
    boolean cycled = false;

    boolean boundMapping = this.boundMappedToLastCycle;
    this.boundMappedToLastCycle = false;

    if (upperValue == cycleBound) {
        currentTickValue = calculateLowestVisibleTickValue();
        cycled = true;
        this.boundMappedToLastCycle = true;
    }

    return new TickValues(currentTickValue, upperValue, cycleBound, cycled, boundMapping);
}

private TickValues updateTickValues(TickValues tickValues) {
    boolean cycleNow = false;
    if ((tickValues.currentTickValue + getTickUnit().getSize() > tickValues.upperValue) && !tickValues.cycled) {
        cycleNow = true;
    }
    tickValues.cycleNow = cycleNow;
    return tickValues;
}

private CycleBoundTick createTick(TickValues tickValues, Rectangle2D dataArea, RectangleEdge edge) {
    double xx = valueToJava2D(tickValues.currentTickValue, dataArea, edge);
    String tickLabel = getTickLabel(tickValues.currentTickValue);
    TextAnchor anchor = getTextAnchor(edge);
    TextAnchor rotationAnchor = anchor;
    double angle = getAngle(edge);

    return new CycleBoundTick(this.boundMappedToLastCycle, new Double(tickValues.currentTickValue), tickLabel, anchor, rotationAnchor, angle);
}

private String getTickLabel(double currentTickValue) {
    NumberFormat formatter = getNumberFormatOverride();
    if (formatter != null) {
        return formatter.format(currentTickValue);
    } else {
        return getTickUnit().valueToString(currentTickValue);
    }
}

private TextAnchor getTextAnchor(RectangleEdge edge) {
    if (isVerticalTickLabels()) {
        return edge == RectangleEdge.TOP ? TextAnchor.CENTER_RIGHT : TextAnchor.CENTER_LEFT;
    } else {
        return edge == RectangleEdge.TOP ? TextAnchor.BOTTOM_CENTER : TextAnchor.TOP_CENTER;
    }
}

private double getAngle(RectangleEdge edge) {
    if (isVerticalTickLabels()) {
        return edge == RectangleEdge.TOP ? Math.PI / 2.0 : -Math.PI / 2.0;
    } else {
        return 0.0;
    }
}

private class TickValues {
    double currentTickValue;
    double upperValue;
    double cycleBound;
    boolean cycled;
    boolean boundMapping;
    boolean cycleNow;

    TickValues(double currentTickValue, double upperValue, double cycleBound, boolean cycled, boolean boundMapping) {
        this.currentTickValue = currentTickValue;
        this.upperValue = upperValue;
        this.cycleBound = cycleBound;
        this.cycled = cycled;
        this.boundMapping = boundMapping;
    }
}