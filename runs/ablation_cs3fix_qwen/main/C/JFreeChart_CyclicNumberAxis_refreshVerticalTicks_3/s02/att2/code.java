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
        
        String tickLabel = formatTickValue(currentTickValue);
        float y = (float) yy;
        
        TickAnchors anchors = calculateTickAnchors(edge, lastTick, lastY, currentTickValue, cycleBound, result);
        
        CycleBoundTick tick = createCycleBoundTick(currentTickValue, tickLabel, anchors, yy);
        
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

private boolean shouldCycleNow(double currentTickValue, double unit, double upperValue, boolean cycled) {
    return (currentTickValue + unit > upperValue) && !cycled;
}

private String formatTickValue(double currentTickValue) {
    NumberFormat formatter = getNumberFormatOverride();
    if (formatter != null) {
        return formatter.format(currentTickValue);
    } else {
        return getTickUnit().valueToString(currentTickValue);
    }
}

private TickAnchors calculateTickAnchors(RectangleEdge edge, NumberTick lastTick, 
                                       float lastY, double currentTickValue, 
                                       double cycleBound, List result) {
    TextAnchor anchor = null;
    TextAnchor rotationAnchor = null;
    double angle = 0.0;
    boolean isVertical = isVerticalTickLabels();
    boolean hasOverlap = (lastTick != null) && (lastY == currentTickValue) 
                         && (currentTickValue != cycleBound);
    
    if (isVertical) {
        if (edge == RectangleEdge.LEFT) {
            anchor = TextAnchor.BOTTOM_CENTER;
            if (hasOverlap) {
                anchor = isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
                updateOverlappingTick(result, lastTick, anchor, cycleBound);
                anchor = isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
            }
            rotationAnchor = anchor;
            angle = -Math.PI / 2.0;
        } else {
            anchor = TextAnchor.BOTTOM_CENTER;
            if (hasOverlap) {
                anchor = isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
                updateOverlappingTick(result, lastTick, anchor, cycleBound);
                anchor = isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
            }
            rotationAnchor = anchor;
            angle = Math.PI / 2.0;
        }
    } else {
        if (edge == RectangleEdge.LEFT) {
            anchor = TextAnchor.CENTER_RIGHT;
            if (hasOverlap) {
                anchor = isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
                updateOverlappingTick(result, lastTick, anchor, cycleBound);
                anchor = isInverted() ? TextAnchor.TOP_RIGHT : TextAnchor.BOTTOM_RIGHT;
            }
            rotationAnchor = anchor;
        } else {
            anchor = TextAnchor.CENTER_LEFT;
            if (hasOverlap) {
                anchor = isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.TOP_LEFT;
                updateOverlappingTick(result, lastTick, anchor, cycleBound);
                anchor = isInverted() ? TextAnchor.TOP_LEFT : TextAnchor.BOTTOM_LEFT;
            }
            rotationAnchor = anchor;
        }
    }
    
    return new TickAnchors(anchor, rotationAnchor, angle);
}

private void updateOverlappingTick(List result, NumberTick lastTick, TextAnchor anchor, double cycleBound) {
    result.remove(result.size() - 1);
    result.add(new CycleBoundTick(
        this.boundMappedToLastCycle, lastTick.getNumber(),
        lastTick.getText(), anchor, anchor,
        lastTick.getAngle())
    );
    this.internalMarkerWhenTicksOverlap = true;
}

private CycleBoundTick createCycleBoundTick(double currentTickValue, String tickLabel, 
                                          TickAnchors anchors, double yy) {
    return new CycleBoundTick(
        this.boundMappedToLastCycle, new Double(currentTickValue),
        tickLabel, anchors.anchor, anchors.rotationAnchor, anchors.angle
    );
}

private static class TickAnchors {
    final TextAnchor anchor;
    final TextAnchor rotationAnchor;
    final double angle;
    
    TickAnchors(TextAnchor anchor, TextAnchor rotationAnchor, double angle) {
        this.anchor = anchor;
        this.rotationAnchor = rotationAnchor;
        this.angle = angle;
    }
}