protected List refreshVerticalTicks(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    List result = new java.util.ArrayList();
    Font tickLabelFont = getTickLabelFont();
    g2.setFont(tickLabelFont);

    if (isAutoTickUnitSelection()) {
        selectAutoTickUnit(g2, dataArea, edge);
    }

    double unit = getTickUnit().getSize();
    double cycleBound = getCycleBound();
    double currentTickValue = Math.ceil(cycleBound / unit) * unit;
    double upperValue = getRange().getUpperBound();
    boolean cycled = false;

    boolean originalBoundMapping = this.boundMappedToLastCycle;
    this.boundMappedToLastCycle = true;

    if (upperValue == cycleBound) {
        currentTickValue = calculateLowestVisibleTickValue();
        cycled = true;
    }

    NumberTick lastTick = null;
    float lastY = 0.0f;

    while (currentTickValue <= upperValue) {
        boolean cycleNow = (currentTickValue + unit > upperValue) && !cycled;

        double yy = valueToJava2D(currentTickValue, dataArea, edge);
        String tickLabel = formatTickLabel(currentTickValue);

        float y = (float) yy;
        TextAnchor[] anchors = determineTickAnchors(edge, y, lastY, lastTick, currentTickValue, cycleBound);
        TextAnchor anchor = anchors[0];
        TextAnchor rotationAnchor = anchors[1];
        double angle = anchors[2] == TextAnchor.BOTTOM_CENTER ? -Math.PI / 2.0 : Math.PI / 2.0;

        CycleBoundTick tick = new CycleBoundTick(
            this.boundMappedToLastCycle, new Double(currentTickValue), tickLabel, anchor, rotationAnchor, angle
        );

        if (currentTickValue == cycleBound) {
            this.internalMarkerCycleBoundTick = tick;
        }

        result.add(tick);
        lastTick = tick;
        lastY = y;

        currentTickValue += unit;

        if (cycleNow) {
            currentTickValue = calculateLowestVisibleTickValue();
            upperValue = cycleBound;
            cycled = true;
            this.boundMappedToLastCycle = false;
        }
    }

    this.boundMappedToLastCycle = originalBoundMapping;
    return result;
}

private String formatTickLabel(double value) {
    NumberFormat formatter = getNumberFormatOverride();
    return (formatter != null) ? formatter.format(value) : getTickUnit().valueToString(value);
}

private TextAnchor[] determineTickAnchors(RectangleEdge edge, float y, float lastY, NumberTick lastTick, 
                                          double currentTickValue, double cycleBound) {
    TextAnchor anchor = TextAnchor.CENTER_RIGHT;
    TextAnchor rotationAnchor = anchor;

    if (isVerticalTickLabels()) {
        if (edge == RectangleEdge.LEFT) {
            anchor = TextAnchor.BOTTOM_CENTER;
        } else {
            anchor = TextAnchor.BOTTOM_CENTER;
        }
    } else {
        if (edge == RectangleEdge.LEFT) {
            anchor = TextAnchor.CENTER_RIGHT;
        } else {
            anchor = TextAnchor.CENTER_LEFT;
        }
    }

    if (lastTick != null && lastY == y && currentTickValue != cycleBound) {
        anchor = adjustAnchorForOverlap(edge, anchor);
        rotationAnchor = anchor;
        this.internalMarkerWhenTicksOverlap = true;
    }

    return new TextAnchor[]{anchor, rotationAnchor, anchor};
}

private TextAnchor adjustAnchorForOverlap(RectangleEdge edge, TextAnchor anchor) {
    if (edge == RectangleEdge.LEFT) {
        return isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
    } else {
        return isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.TOP_LEFT;
    }
}