protected List refreshVerticalTicks(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    List result = new ArrayList();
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
        boolean cycleNow = shouldCycle(currentTickValue, unit, upperValue, cycled);

        double yy = valueToJava2D(currentTickValue, dataArea, edge);
        String tickLabel = formatTickLabel(currentTickValue);

        TickAttributes tickAttributes = calculateTickAttributes(edge, currentTickValue, cycleBound, lastTick, lastY);
        CycleBoundTick tick = createCycleBoundTick(currentTickValue, tickLabel, tickAttributes);

        if (currentTickValue == cycleBound) {
            this.internalMarkerCycleBoundTick = tick;
        }

        result.add(tick);
        lastTick = tick;
        lastY = (float) yy;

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

private boolean shouldCycle(double currentTickValue, double unit, double upperValue, boolean cycled) {
    return (currentTickValue + unit > upperValue) && !cycled;
}

private String formatTickLabel(double currentTickValue) {
    NumberFormat formatter = getNumberFormatOverride();
    return (formatter != null) ? formatter.format(currentTickValue) : getTickUnit().valueToString(currentTickValue);
}

private TickAttributes calculateTickAttributes(RectangleEdge edge, double currentTickValue, double cycleBound, NumberTick lastTick, float lastY) {
    TextAnchor anchor = TextAnchor.CENTER;
    TextAnchor rotationAnchor = TextAnchor.CENTER;
    double angle = 0.0;

    if (isVerticalTickLabels()) {
        if (edge == RectangleEdge.LEFT) {
            anchor = TextAnchor.BOTTOM_CENTER;
            rotationAnchor = anchor;
            angle = -Math.PI / 2.0;
        } else {
            anchor = TextAnchor.BOTTOM_CENTER;
            rotationAnchor = anchor;
            angle = Math.PI / 2.0;
        }
    } else {
        if (edge == RectangleEdge.LEFT) {
            anchor = TextAnchor.CENTER_RIGHT;
            rotationAnchor = anchor;
        } else {
            anchor = TextAnchor.CENTER_LEFT;
            rotationAnchor = anchor;
        }
    }

    if (lastTick != null && lastY == valueToJava2D(currentTickValue, null, edge) && currentTickValue != cycleBound) {
        anchor = adjustAnchorForOverlap(edge, anchor);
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

private CycleBoundTick createCycleBoundTick(double currentTickValue, String tickLabel, TickAttributes attributes) {
    return new CycleBoundTick(
        this.boundMappedToLastCycle,
        currentTickValue,
        tickLabel,
        attributes.anchor,
        attributes.rotationAnchor,
        attributes.angle
    );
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