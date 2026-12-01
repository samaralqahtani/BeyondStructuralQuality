protected List<NumberTick> refreshVerticalTicks(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    List<NumberTick> ticks = new ArrayList<>();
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
        TickAttributes tickAttributes = determineTickAttributes(edge, y, lastY, currentTickValue, cycleBound, lastTick);

        CycleBoundTick tick = new CycleBoundTick(
            this.boundMappedToLastCycle,
            currentTickValue,
            tickLabel,
            tickAttributes.anchor,
            tickAttributes.rotationAnchor,
            tickAttributes.angle
        );

        if (currentTickValue == cycleBound) {
            this.internalMarkerCycleBoundTick = tick;
        }

        ticks.add(tick);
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
    return ticks;
}

private String formatTickLabel(double tickValue) {
    NumberFormat formatter = getNumberFormatOverride();
    return (formatter != null) ? formatter.format(tickValue) : getTickUnit().valueToString(tickValue);
}

private TickAttributes determineTickAttributes(RectangleEdge edge, float y, float lastY, double currentTickValue, double cycleBound, NumberTick lastTick) {
    TextAnchor anchor = TextAnchor.CENTER;
    TextAnchor rotationAnchor = TextAnchor.CENTER;
    double angle = 0.0;

    if (isVerticalTickLabels()) {
        if (edge == RectangleEdge.LEFT) {
            anchor = TextAnchor.BOTTOM_CENTER;
            rotationAnchor = TextAnchor.BOTTOM_CENTER;
            angle = -Math.PI / 2.0;
        } else {
            anchor = TextAnchor.BOTTOM_CENTER;
            rotationAnchor = TextAnchor.BOTTOM_CENTER;
            angle = Math.PI / 2.0;
        }
    } else {
        if (edge == RectangleEdge.LEFT) {
            anchor = TextAnchor.CENTER_RIGHT;
            rotationAnchor = TextAnchor.CENTER_RIGHT;
        } else {
            anchor = TextAnchor.CENTER_LEFT;
            rotationAnchor = TextAnchor.CENTER_LEFT;
        }
    }

    if (lastTick != null && lastY == y && currentTickValue != cycleBound) {
        anchor = adjustAnchorForOverlap(edge, anchor);
        rotationAnchor = anchor;
        this.internalMarkerWhenTicksOverlap = true;
    }

    return new TickAttributes(anchor, rotationAnchor, angle);
}

private TextAnchor adjustAnchorForOverlap(RectangleEdge edge, TextAnchor anchor) {
    if (edge == RectangleEdge.LEFT) {
        return isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
    } else {
        return isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.TOP_LEFT;
    }
}

private static class TickAttributes {
    final TextAnchor anchor;
    final TextAnchor rotationAnchor;
    final double angle;

    TickAttributes(TextAnchor anchor, TextAnchor rotationAnchor, double angle) {
        this.anchor = anchor;
        this.rotationAnchor = rotationAnchor;
        this.angle = angle;
    }
}