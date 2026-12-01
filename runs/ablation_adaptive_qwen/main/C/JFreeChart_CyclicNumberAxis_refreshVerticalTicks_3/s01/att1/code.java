protected List refreshVerticalTicks(Graphics2D g2,
                                    Rectangle2D dataArea,
                                    RectangleEdge edge)
{
    List result = new java.util.ArrayList();
    result.clear();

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
        boolean cyclenow = shouldCycleNow(currentTickValue, unit, upperValue, cycled);
        double yy = valueToJava2D(currentTickValue, dataArea, edge);
        String tickLabel = formatTickLabel(currentTickValue);
        float y = (float) yy;
        
        TickAnchors anchors = calculateTickAnchors(edge, lastTick, lastY, y, currentTickValue, cycleBound, result);
        if (anchors != null) {
            anchor = anchors.mainAnchor;
            rotationAnchor = anchors.rotationAnchor;
            angle = anchors.angle;
        }

        CycleBoundTick tick = createCycleBoundTick(currentTickValue, tickLabel, anchor, rotationAnchor, angle);
        handleCycleBoundTick(result, tick, currentTickValue, cycleBound);
        lastTick = tick;
        lastY = y;

        currentTickValue += unit;

        if (cyclenow) {
            updateCycleState(currentTickValue, cycleBound, cycled);
        }
    }
    
    this.boundMappedToLastCycle = boundMapping;
    return result;
}

private boolean shouldCycleNow(double currentTickValue, double unit, double upperValue, boolean cycled) {
    return (currentTickValue + unit > upperValue) && !cycled;
}

private String formatTickLabel(double currentTickValue) {
    NumberFormat formatter = getNumberFormatOverride();
    if (formatter != null) {
        return formatter.format(currentTickValue);
    } else {
        return getTickUnit().valueToString(currentTickValue);
    }
}

private TickAnchors calculateTickAnchors(RectangleEdge edge, NumberTick lastTick, float lastY, 
                                       float y, double currentTickValue, double cycleBound, List result) {
    TextAnchor anchor = null;
    TextAnchor rotationAnchor = null;
    double angle = 0.0;
    boolean overlap = (lastTick != null) && (lastY == y) && (currentTickValue != cycleBound);
    
    if (isVerticalTickLabels()) {
        if (edge == RectangleEdge.LEFT) {
            anchor = TextAnchor.BOTTOM_CENTER;
            if (overlap) {
                anchor = isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
                updatePreviousTick(result, lastTick, anchor);
                anchor = isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
            }
            rotationAnchor = anchor;
            angle = -Math.PI / 2.0;
        } else {
            anchor = TextAnchor.BOTTOM_CENTER;
            if (overlap) {
                anchor = isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
                updatePreviousTick(result, lastTick, anchor);
                anchor = isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
            }
            rotationAnchor = anchor;
            angle = Math.PI / 2.0;
        }
    } else {
        if (edge == RectangleEdge.LEFT) {
            anchor = TextAnchor.CENTER_RIGHT;
            if (overlap) {
                anchor = isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
                updatePreviousTick(result, lastTick, anchor);
                anchor = isInverted() ? TextAnchor.TOP_RIGHT : TextAnchor.BOTTOM_RIGHT;
            }
            rotationAnchor = anchor;
        } else {
            anchor = TextAnchor.CENTER_LEFT;
            if (overlap) {
                anchor = isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.TOP_LEFT;
                updatePreviousTick(result, lastTick, anchor);
                anchor = isInverted() ? TextAnchor.TOP_LEFT : TextAnchor.BOTTOM_LEFT;
            }
            rotationAnchor = anchor;
        }
    }
    
    return new TickAnchors(anchor, rotationAnchor, angle);
}

private void updatePreviousTick(List result, NumberTick lastTick, TextAnchor anchor) {
    result.remove(result.size() - 1);
    result.add(new CycleBoundTick(
        this.boundMappedToLastCycle, lastTick.getNumber(),
        lastTick.getText(), anchor, anchor,
        lastTick.getAngle())
    );
    this.internalMarkerWhenTicksOverlap = true;
}

private CycleBoundTick createCycleBoundTick(double currentTickValue, String tickLabel, 
                                          TextAnchor anchor, TextAnchor rotationAnchor, double angle) {
    return new CycleBoundTick(
        this.boundMappedToLastCycle, new Double(currentTickValue),
        tickLabel, anchor, rotationAnchor, angle
    );
}

private void handleCycleBoundTick(List result, CycleBoundTick tick, 
                                double currentTickValue, double cycleBound) {
    if (currentTickValue == cycleBound) {
        this.internalMarkerCycleBoundTick = tick;
    }
    result.add(tick);
}

private void updateCycleState(double currentTickValue, double cycleBound, boolean cycled) {
    currentTickValue = calculateLowestVisibleTickValue();
    upperValue = cycleBound;
    cycled = true;
    this.boundMappedToLastCycle = false;
}

private static class TickAnchors {
    final TextAnchor mainAnchor;
    final TextAnchor rotationAnchor;
    final double angle;
    
    TickAnchors(TextAnchor mainAnchor, TextAnchor rotationAnchor, double angle) {
        this.mainAnchor = mainAnchor;
        this.rotationAnchor = rotationAnchor;
        this.angle = angle;
    }
}