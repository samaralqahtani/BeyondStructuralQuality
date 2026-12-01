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
        TickAnchorInfo anchorInfo = calculateTickAnchors(edge, lastTick, lastY, y, currentTickValue, cycleBound, result);
        
        CycleBoundTick tick = new CycleBoundTick(
            this.boundMappedToLastCycle, new Double(currentTickValue),
            tickLabel, anchorInfo.anchor, anchorInfo.rotationAnchor, anchorInfo.angle
        );
        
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

private String formatTickValue(double value) {
    NumberFormat formatter = getNumberFormatOverride();
    if (formatter != null) {
        return formatter.format(value);
    } else {
        return getTickUnit().valueToString(value);
    }
}

private TickAnchorInfo calculateTickAnchors(RectangleEdge edge, NumberTick lastTick, 
                                           float lastY, float y, double currentTickValue, 
                                           double cycleBound, List result) {
    TextAnchor anchor = null;
    TextAnchor rotationAnchor = null;
    double angle = 0.0;
    
    if (isVerticalTickLabels()) {
        angle = (edge == RectangleEdge.LEFT) ? -Math.PI / 2.0 : Math.PI / 2.0;
        anchor = TextAnchor.BOTTOM_CENTER;
        
        if (shouldAdjustAnchor(lastTick, lastY, y, currentTickValue, cycleBound)) {
            boolean isInverted = isInverted();
            if (edge == RectangleEdge.LEFT) {
                anchor = isInverted ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
                adjustPreviousTick(result, lastTick, anchor, cycleBound);
                anchor = isInverted ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
            } else {
                anchor = isInverted ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
                adjustPreviousTick(result, lastTick, anchor, cycleBound);
                anchor = isInverted ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
            }
        }
        rotationAnchor = anchor;
    } else {
        if (edge == RectangleEdge.LEFT) {
            anchor = TextAnchor.CENTER_RIGHT;
            if (shouldAdjustAnchor(lastTick, lastY, y, currentTickValue, cycleBound)) {
                boolean isInverted = isInverted();
                anchor = isInverted ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
                adjustPreviousTick(result, lastTick, anchor, cycleBound);
                anchor = isInverted ? TextAnchor.TOP_RIGHT : TextAnchor.BOTTOM_RIGHT;
            }
        } else {
            anchor = TextAnchor.CENTER_LEFT;
            if (shouldAdjustAnchor(lastTick, lastY, y, currentTickValue, cycleBound)) {
                boolean isInverted = isInverted();
                anchor = isInverted ? TextAnchor.BOTTOM_LEFT : TextAnchor.TOP_LEFT;
                adjustPreviousTick(result, lastTick, anchor, cycleBound);
                anchor = isInverted ? TextAnchor.TOP_LEFT : TextAnchor.BOTTOM_LEFT;
            }
        }
        rotationAnchor = anchor;
    }
    
    return new TickAnchorInfo(anchor, rotationAnchor, angle);
}

private boolean shouldAdjustAnchor(NumberTick lastTick, float lastY, float y, 
                                  double currentTickValue, double cycleBound) {
    return (lastTick != null) && (lastY == y) && (currentTickValue != cycleBound);
}

private void adjustPreviousTick(List result, NumberTick lastTick, TextAnchor anchor, double cycleBound) {
    result.remove(result.size() - 1);
    result.add(new CycleBoundTick(
        this.boundMappedToLastCycle, lastTick.getNumber(),
        lastTick.getText(), anchor, anchor,
        lastTick.getAngle())
    );
    this.internalMarkerWhenTicksOverlap = true;
}

private static class TickAnchorInfo {
    final TextAnchor anchor;
    final TextAnchor rotationAnchor;
    final double angle;
    
    TickAnchorInfo(TextAnchor anchor, TextAnchor rotationAnchor, double angle) {
        this.anchor = anchor;
        this.rotationAnchor = rotationAnchor;
        this.angle = angle;
    }
}