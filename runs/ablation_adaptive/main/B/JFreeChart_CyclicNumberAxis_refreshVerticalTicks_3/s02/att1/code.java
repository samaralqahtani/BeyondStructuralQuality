protected List refreshVerticalTicks(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    List result = new ArrayList();

    g2.setFont(getTickLabelFont());
    if (isAutoTickUnitSelection()) {
        selectAutoTickUnit(g2, dataArea, edge);
    }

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
        boolean cyclenow = (currentTickValue + unit > upperValue) && !cycled;

        double yy = valueToJava2D(currentTickValue, dataArea, edge);
        String tickLabel = getTickLabel(currentTickValue);

        float y = (float) yy;
        TextAnchor anchor = null;
        TextAnchor rotationAnchor = null;
        double angle = 0.0;

        if (isVerticalTickLabels()) {
            anchor = getVerticalTickLabelAnchor(edge, lastTick, lastY, currentTickValue, cycleBound);
            rotationAnchor = anchor;
            angle = (edge == RectangleEdge.LEFT) ? -Math.PI / 2.0 : Math.PI / 2.0;
        } else {
            anchor = getHorizontalTickLabelAnchor(edge, lastTick, lastY, currentTickValue, cycleBound);
            rotationAnchor = anchor;
        }

        CycleBoundTick tick = new CycleBoundTick(this.boundMappedToLastCycle, new Double(currentTickValue),
                tickLabel, anchor, rotationAnchor, angle);
        if (currentTickValue == cycleBound) {
            this.internalMarkerCycleBoundTick = tick;
        }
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

private String getTickLabel(double currentTickValue) {
    NumberFormat formatter = getNumberFormatOverride();
    return (formatter != null) ? formatter.format(currentTickValue) : getTickUnit().valueToString(currentTickValue);
}

private TextAnchor getVerticalTickLabelAnchor(RectangleEdge edge, NumberTick lastTick, float lastY, double currentTickValue, double cycleBound) {
    TextAnchor anchor = TextAnchor.BOTTOM_CENTER;
    if ((lastTick != null) && (lastY == lastY) && (currentTickValue != cycleBound)) {
        anchor = isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
        updateLastTick(anchor, lastTick);
        anchor = isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
    }
    return anchor;
}

private TextAnchor getHorizontalTickLabelAnchor(RectangleEdge edge, NumberTick lastTick, float lastY, double currentTickValue, double cycleBound) {
    TextAnchor anchor = (edge == RectangleEdge.LEFT) ? TextAnchor.CENTER_RIGHT : TextAnchor.CENTER_LEFT;
    if ((lastTick != null) && (lastY == lastY) && (currentTickValue != cycleBound)) {
        anchor = isInverted() ? ((edge == RectangleEdge.LEFT) ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT)
                : ((edge == RectangleEdge.LEFT) ? TextAnchor.TOP_RIGHT : TextAnchor.TOP_LEFT);
        updateLastTick(anchor, lastTick);
        anchor = isInverted() ? ((edge == RectangleEdge.LEFT) ? TextAnchor.TOP_RIGHT : TextAnchor.TOP_LEFT)
                : ((edge == RectangleEdge.LEFT) ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT);
    }
    return anchor;
}

private void updateLastTick(TextAnchor anchor, NumberTick lastTick) {
    removeLastTick();
    addNewCycleBoundTick(anchor, lastTick);
    this.internalMarkerWhenTicksOverlap = true;
}

private void removeLastTick() {
    result.remove(result.size() - 1);
}

private void addNewCycleBoundTick(TextAnchor anchor, NumberTick lastTick) {
    result.add(new CycleBoundTick(this.boundMappedToLastCycle, lastTick.getNumber(),
            lastTick.getText(), anchor, anchor, lastTick.getAngle()));
}