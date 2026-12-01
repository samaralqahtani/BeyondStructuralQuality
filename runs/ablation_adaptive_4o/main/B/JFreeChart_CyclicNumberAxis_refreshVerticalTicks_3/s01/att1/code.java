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
        TickAttributes tickAttributes = determineTickAttributes(edge, lastTick, lastY, y, currentTickValue, cycleBound);

        if (tickAttributes.overlap) {
            updateLastTick(result, lastTick, tickAttributes.anchor);
        }

        CycleBoundTick tick = createCycleBoundTick(currentTickValue, tickLabel, tickAttributes);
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

private TickAttributes determineTickAttributes(RectangleEdge edge, NumberTick lastTick, float lastY, float y, double currentTickValue, double cycleBound) {
    boolean overlap = (lastTick != null) && (lastY == y) && (currentTickValue != cycleBound);
    TextAnchor anchor = getDefaultAnchor(edge, overlap);
    TextAnchor rotationAnchor = anchor;
    double angle = getTickLabelAngle(edge);

    if (overlap) {
        this.internalMarkerWhenTicksOverlap = true;
    }

    return new TickAttributes(anchor, rotationAnchor, angle, overlap);
}

private TextAnchor getDefaultAnchor(RectangleEdge edge, boolean overlap) {
    if (isVerticalTickLabels()) {
        if (edge == RectangleEdge.LEFT) {
            return overlap ? (isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT) : TextAnchor.BOTTOM_CENTER;
        } else {
            return overlap ? (isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT) : TextAnchor.BOTTOM_CENTER;
        }
    } else {
        if (edge == RectangleEdge.LEFT) {
            return overlap ? (isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT) : TextAnchor.CENTER_RIGHT;
        } else {
            return overlap ? (isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.TOP_LEFT) : TextAnchor.CENTER_LEFT;
        }
    }
}

private double getTickLabelAngle(RectangleEdge edge) {
    if (isVerticalTickLabels()) {
        return (edge == RectangleEdge.LEFT) ? -Math.PI / 2.0 : Math.PI / 2.0;
    }
    return 0.0;
}

private void updateLastTick(List result, NumberTick lastTick, TextAnchor anchor) {
    result.remove(result.size() - 1);
    result.add(new CycleBoundTick(this.boundMappedToLastCycle, lastTick.getNumber(), lastTick.getText(), anchor, anchor, lastTick.getAngle()));
}

private CycleBoundTick createCycleBoundTick(double value, String label, TickAttributes attributes) {
    return new CycleBoundTick(this.boundMappedToLastCycle, new Double(value), label, attributes.anchor, attributes.rotationAnchor, attributes.angle);
}

private static class TickAttributes {
    final TextAnchor anchor;
    final TextAnchor rotationAnchor;
    final double angle;
    final boolean overlap;

    TickAttributes(TextAnchor anchor, TextAnchor rotationAnchor, double angle, boolean overlap) {
        this.anchor = anchor;
        this.rotationAnchor = rotationAnchor;
        this.angle = angle;
        this.overlap = overlap;
    }
}