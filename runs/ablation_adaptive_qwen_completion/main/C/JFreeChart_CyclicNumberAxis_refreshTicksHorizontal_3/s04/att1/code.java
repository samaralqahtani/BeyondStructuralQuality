protected List refreshTicksHorizontal(Graphics2D g2,
                                      Rectangle2D dataArea,
                                      RectangleEdge edge)
{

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

    boolean boundMapping = this.boundMappedToLastCycle;
    this.boundMappedToLastCycle = false;

    CycleBoundTick lastTick = null;
    float lastX = 0.0f;

    if (upperValue == cycleBound) {
        currentTickValue = calculateLowestVisibleTickValue();
        cycled = true;
        this.boundMappedToLastCycle = true;
    }

    processTickLoop(result, dataArea, edge, unit, cycleBound, 
                   currentTickValue, upperValue, cycled, boundMapping, 
                   lastTick, lastX);

    this.boundMappedToLastCycle = boundMapping;
    return result;

}

private void processTickLoop(List result, Rectangle2D dataArea, 
                           RectangleEdge edge, double unit, double cycleBound,
                           double currentTickValue, double upperValue, 
                           boolean cycled, boolean boundMapping,
                           CycleBoundTick lastTick, float lastX) {
    
    while (currentTickValue <= upperValue) {

        boolean cyclenow = shouldCycleNow(currentTickValue, unit, upperValue, cycled);
        double xx = valueToJava2D(currentTickValue, dataArea, edge);
        
        String tickLabel = formatTickValue(currentTickValue);
        float x = (float) xx;
        
        TickAnchors anchors = calculateTickAnchors(edge, lastTick, lastX, x, currentTickValue, cycleBound, result);
        
        CycleBoundTick tick = new CycleBoundTick(
            this.boundMappedToLastCycle,
            new Double(currentTickValue), tickLabel, anchors.anchor,
            anchors.rotationAnchor, anchors.angle
        );
        
        if (currentTickValue == cycleBound) {
            this.internalMarkerCycleBoundTick = tick;
        }
        result.add(tick);
        lastTick = tick;
        lastX = x;

        currentTickValue += unit;

        if (cyclenow) {
            currentTickValue = calculateLowestVisibleTickValue();
            upperValue = cycleBound;
            cycled = true;
            this.boundMappedToLastCycle = true;
        }
    }
}

private boolean shouldCycleNow(double currentTickValue, double unit, 
                              double upperValue, boolean cycled) {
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

private TickAnchors calculateTickAnchors(RectangleEdge edge, CycleBoundTick lastTick, 
                                       float lastX, float x, double currentTickValue, 
                                       double cycleBound, List result) {
    
    double angle = 0.0;
    TextAnchor anchor = null;
    TextAnchor rotationAnchor = null;
    
    if (isVerticalTickLabels()) {
        angle = (edge == RectangleEdge.TOP) ? Math.PI / 2.0 : -Math.PI / 2.0;
        anchor = TextAnchor.CENTER_RIGHT;
        rotationAnchor = anchor;
        
        if (shouldAdjustForOverlap(lastTick, lastX, x, currentTickValue, cycleBound)) {
            anchor = isInverted() ? TextAnchor.TOP_RIGHT : TextAnchor.BOTTOM_RIGHT;
            updatePreviousTick(result, lastTick, anchor);
            this.internalMarkerWhenTicksOverlap = true;
            anchor = isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
            rotationAnchor = anchor;
        }
    } else {
        if (edge == RectangleEdge.TOP) {
            anchor = TextAnchor.BOTTOM_CENTER;
            rotationAnchor = anchor;
            
            if (shouldAdjustForOverlap(lastTick, lastX, x, currentTickValue, cycleBound)) {
                anchor = isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
                updatePreviousTick(result, lastTick, anchor);
                this.internalMarkerWhenTicksOverlap = true;
                anchor = isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
                rotationAnchor = anchor;
            }
        } else {
            anchor = TextAnchor.TOP_CENTER;
            rotationAnchor = anchor;
            
            if (shouldAdjustForOverlap(lastTick, lastX, x, currentTickValue, cycleBound)) {
                anchor = isInverted() ? TextAnchor.TOP_LEFT : TextAnchor.TOP_RIGHT;
                updatePreviousTick(result, lastTick, anchor);
                this.internalMarkerWhenTicksOverlap = true;
                anchor = isInverted() ? TextAnchor.TOP_RIGHT : TextAnchor.TOP_LEFT;
                rotationAnchor = anchor;
            }
        }
    }
    
    return new TickAnchors(anchor, rotationAnchor, angle);
}

private boolean shouldAdjustForOverlap(CycleBoundTick lastTick, float lastX, 
                                      float x, double currentTickValue, double cycleBound) {
    return (lastTick != null) && (lastX == x) && (currentTickValue != cycleBound);
}

private void updatePreviousTick(List result, CycleBoundTick lastTick, TextAnchor anchor) {
    result.remove(result.size() - 1);
    result.add(new CycleBoundTick(
        this.boundMappedToLastCycle, lastTick.getNumber(),
        lastTick.getText(), anchor, anchor,
        lastTick.getAngle())
    );
}