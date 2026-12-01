protected List refreshVerticalTicks(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    List result = new java.util.ArrayList();
    result.clear();

    setupGraphics(g2);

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

        float y = (float) yy;
        TickAttributes tickAttributes = determineTickAttributes(edge, lastTick, lastY, y, currentTickValue, cycleBound);

        CycleBoundTick tick = createCycleBoundTick(currentTickValue, tickLabel, tickAttributes);

        if (currentTickValue == cycleBound) {
            this.internalMarkerCycleBoundTick = tick;
        }

        if (tickAttributes.shouldReplaceLastTick) {
            result.remove(result.size() - 1);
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

private void setupGraphics(Graphics2D g2) {
    Font tickLabelFont = getTickLabelFont();
    g2.setFont(tickLabelFont);

    if (isAutoTickUnitSelection()) {
        selectAutoTickUnit(g2, null, null);
    }
}

private boolean shouldCycle(double currentTickValue, double unit, double upperValue, boolean cycled) {
    return (currentTickValue + unit > upperValue) && !cycled;
}

private String formatTickLabel(double currentTickValue) {
    NumberFormat formatter = getNumberFormatOverride();
    return (formatter != null) ? formatter.format(currentTickValue) : getTickUnit().valueToString(currentTickValue);
}

private TickAttributes determineTickAttributes(RectangleEdge edge, NumberTick lastTick, float lastY, float y, double currentTickValue, double cycleBound) {
    TextAnchor anchor = TextAnchor.CENTER_RIGHT;
    TextAnchor rotationAnchor = anchor;
    double angle = 0.0;
    boolean shouldReplaceLastTick = false;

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
        } else {
            anchor = TextAnchor.CENTER_LEFT;
        }
    }

    if (lastTick != null && lastY == y && currentTickValue != cycleBound) {
        anchor = adjustAnchorForOverlap(edge, anchor);
        shouldReplaceLastTick = true;
    }

    return new TickAttributes(anchor, rotationAnchor, angle, shouldReplaceLastTick);
}

private TextAnchor adjustAnchorForOverlap(RectangleEdge edge, TextAnchor anchor) {
    if (edge == RectangleEdge.LEFT) {
        return isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
    } else {
        return isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.TOP_LEFT;
    }
}

private CycleBoundTick createCycleBoundTick(double currentTickValue, String tickLabel, TickAttributes tickAttributes) {
    return new CycleBoundTick(
        this.boundMappedToLastCycle,
        new Double(currentTickValue),
        tickLabel,
        tickAttributes.anchor,
        tickAttributes.rotationAnchor,
        tickAttributes.angle
    );
}

private static class TickAttributes {
    final TextAnchor anchor;
    final TextAnchor rotationAnchor;
    final double angle;
    final boolean shouldReplaceLastTick;

    TickAttributes(TextAnchor anchor, TextAnchor rotationAnchor, double angle, boolean shouldReplaceLastTick) {
        this.anchor = anchor;
        this.rotationAnchor = rotationAnchor;
        this.angle = angle;
        this.shouldReplaceLastTick = shouldReplaceLastTick;
    }
}