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
        TickProperties tickProperties = determineTickProperties(edge, lastTick, lastY, y, currentTickValue, cycleBound);

        if (tickProperties.overlapOccurred) {
            result.remove(result.size() - 1);
            result.add(tickProperties.overlappingTick);
            this.internalMarkerWhenTicksOverlap = true;
        }

        CycleBoundTick tick = new CycleBoundTick(
            this.boundMappedToLastCycle, new Double(currentTickValue),
            tickLabel, tickProperties.anchor, tickProperties.rotationAnchor, tickProperties.angle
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

private TickProperties determineTickProperties(RectangleEdge edge, NumberTick lastTick, float lastY, float currentY, 
                                               double currentTickValue, double cycleBound) {
    TextAnchor anchor = null;
    TextAnchor rotationAnchor = null;
    double angle = 0.0;
    boolean overlapOccurred = false;
    CycleBoundTick overlappingTick = null;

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

    if (lastTick != null && lastY == currentY && currentTickValue != cycleBound) {
        overlapOccurred = true;
        anchor = adjustAnchorForOverlap(edge, isInverted());
        overlappingTick = new CycleBoundTick(
            this.boundMappedToLastCycle, lastTick.getNumber(), lastTick.getText(),
            anchor, anchor, lastTick.getAngle()
        );
        anchor = adjustAnchorForOverlap(edge, !isInverted());
    }

    return new TickProperties(anchor, rotationAnchor, angle, overlapOccurred, overlappingTick);
}

private TextAnchor adjustAnchorForOverlap(RectangleEdge edge, boolean inverted) {
    if (edge == RectangleEdge.LEFT) {
        return inverted ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
    } else {
        return inverted ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
    }
}

private static class TickProperties {
    final TextAnchor anchor;
    final TextAnchor rotationAnchor;
    final double angle;
    final boolean overlapOccurred;
    final CycleBoundTick overlappingTick;

    TickProperties(TextAnchor anchor, TextAnchor rotationAnchor, double angle, boolean overlapOccurred, CycleBoundTick overlappingTick) {
        this.anchor = anchor;
        this.rotationAnchor = rotationAnchor;
        this.angle = angle;
        this.overlapOccurred = overlapOccurred;
        this.overlappingTick = overlappingTick;
    }
}