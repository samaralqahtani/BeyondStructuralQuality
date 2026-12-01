protected List refreshVerticalTicks(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    List result = new ArrayList();
    result.clear();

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
        boolean cycleNow = shouldCycle(currentTickValue, unit, upperValue, cycled);

        double yy = valueToJava2D(currentTickValue, dataArea, edge);
        String tickLabel = formatTickLabel(currentTickValue);

        TickAttributes tickAttributes = calculateTickAttributes(edge, lastTick, lastY, currentTickValue, cycleBound);
        CycleBoundTick tick = new CycleBoundTick(
                this.boundMappedToLastCycle, currentTickValue, tickLabel,
                tickAttributes.anchor, tickAttributes.rotationAnchor, tickAttributes.angle
        );

        if (currentTickValue == cycleBound) {
            this.internalMarkerCycleBoundTick = tick;
        }

        if (tickAttributes.overlapResolved) {
            result.remove(result.size() - 1);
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

private TickAttributes calculateTickAttributes(RectangleEdge edge, NumberTick lastTick, float lastY, double currentTickValue, double cycleBound) {
    TickAttributes attributes = new TickAttributes();
    attributes.anchor = TextAnchor.CENTER;
    attributes.rotationAnchor = TextAnchor.CENTER;
    attributes.angle = 0.0;

    if (isVerticalTickLabels()) {
        attributes = calculateVerticalTickAttributes(edge, lastTick, lastY, currentTickValue, cycleBound);
    } else {
        attributes = calculateHorizontalTickAttributes(edge, lastTick, lastY, currentTickValue, cycleBound);
    }

    return attributes;
}

private TickAttributes calculateVerticalTickAttributes(RectangleEdge edge, NumberTick lastTick, float lastY, double currentTickValue, double cycleBound) {
    TickAttributes attributes = new TickAttributes();
    attributes.angle = (edge == RectangleEdge.LEFT) ? -Math.PI / 2.0 : Math.PI / 2.0;

    if (edge == RectangleEdge.LEFT) {
        attributes.anchor = TextAnchor.BOTTOM_CENTER;
        attributes.rotationAnchor = TextAnchor.BOTTOM_CENTER;
    } else {
        attributes.anchor = TextAnchor.BOTTOM_CENTER;
        attributes.rotationAnchor = TextAnchor.BOTTOM_CENTER;
    }

    if (lastTick != null && lastY == valueToJava2D(currentTickValue, null, edge) && currentTickValue != cycleBound) {
        resolveTickOverlap(attributes, edge);
    }

    return attributes;
}

private TickAttributes calculateHorizontalTickAttributes(RectangleEdge edge, NumberTick lastTick, float lastY, double currentTickValue, double cycleBound) {
    TickAttributes attributes = new TickAttributes();

    if (edge == RectangleEdge.LEFT) {
        attributes.anchor = TextAnchor.CENTER_RIGHT;
        attributes.rotationAnchor = TextAnchor.CENTER_RIGHT;
    } else {
        attributes.anchor = TextAnchor.CENTER_LEFT;
        attributes.rotationAnchor = TextAnchor.CENTER_LEFT;
    }

    if (lastTick != null && lastY == valueToJava2D(currentTickValue, null, edge) && currentTickValue != cycleBound) {
        resolveTickOverlap(attributes, edge);
    }

    return attributes;
}

private void resolveTickOverlap(TickAttributes attributes, RectangleEdge edge) {
    attributes.overlapResolved = true;
    if (isInverted()) {
        attributes.anchor = (edge == RectangleEdge.LEFT) ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
    } else {
        attributes.anchor = (edge == RectangleEdge.LEFT) ? TextAnchor.TOP_RIGHT : TextAnchor.TOP_LEFT;
    }
}

private static class TickAttributes {
    TextAnchor anchor;
    TextAnchor rotationAnchor;
    double angle;
    boolean overlapResolved = false;
}