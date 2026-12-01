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

    processTickValues(result, unit, cycleBound, currentTickValue, upperValue, cycled, boundMapping, lastTick, lastX, edge, dataArea);

    this.boundMappedToLastCycle = boundMapping;
    return result;

}

private void processTickValues(List result, double unit, double cycleBound, 
                              double currentTickValue, double upperValue, boolean cycled,
                              boolean boundMapping, CycleBoundTick lastTick, float lastX, 
                              RectangleEdge edge, Rectangle2D dataArea) {
    
    while (currentTickValue <= upperValue) {

        boolean cyclenow = shouldCycleNow(currentTickValue, unit, upperValue, cycled);
        double xx = valueToJava2D(currentTickValue, dataArea, edge);
        
        String tickLabel = formatTickLabel(currentTickValue);
        float x = (float) xx;
        
        TextAnchorInfo textInfo = calculateTextAnchors(edge, lastTick, lastX, x, currentTickValue, cycleBound);
        
        CycleBoundTick tick = new CycleBoundTick(
            this.boundMappedToLastCycle,
            new Double(currentTickValue), tickLabel, 
            textInfo.anchor, textInfo.rotationAnchor, textInfo.angle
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

private boolean shouldCycleNow(double currentTickValue, double unit, double upperValue, boolean cycled) {
    return (currentTickValue + unit > upperValue) && !cycled;
}

private String formatTickLabel(double value) {
    NumberFormat formatter = getNumberFormatOverride();
    if (formatter != null) {
        return formatter.format(value);
    } else {
        return getTickUnit().valueToString(value);
    }
}

private TextAnchorInfo calculateTextAnchors(RectangleEdge edge, CycleBoundTick lastTick, 
                                           float lastX, float x, double currentTickValue, 
                                           double cycleBound) {
    TextAnchorInfo info = new TextAnchorInfo();
    
    if (isVerticalTickLabels()) {
        info.angle = (edge == RectangleEdge.TOP) ? Math.PI / 2.0 : -Math.PI / 2.0;
        calculateVerticalAnchors(info, edge, lastTick, lastX, x, currentTickValue, cycleBound);
    } else {
        calculateHorizontalAnchors(info, edge, lastTick, lastX, x, currentTickValue, cycleBound);
    }
    
    return info;
}

private void calculateVerticalAnchors(TextAnchorInfo info, RectangleEdge edge, 
                                     CycleBoundTick lastTick, float lastX, float x,
                                     double currentTickValue, double cycleBound) {
    info.anchor = TextAnchor.CENTER_RIGHT;
    
    if (shouldAdjustForOverlap(lastTick, lastX, x, currentTickValue, cycleBound)) {
        info.anchor = isInverted() ? TextAnchor.TOP_RIGHT : TextAnchor.BOTTOM_RIGHT;
        updateLastTickAnchor(info, lastTick);
        info.anchor = isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
    }
    
    info.rotationAnchor = info.anchor;
}

private void calculateHorizontalAnchors(TextAnchorInfo info, RectangleEdge edge, 
                                       CycleBoundTick lastTick, float lastX, float x,
                                       double currentTickValue, double cycleBound) {
    if (edge == RectangleEdge.TOP) {
        info.anchor = TextAnchor.BOTTOM_CENTER;
        if (shouldAdjustForOverlap(lastTick, lastX, x, currentTickValue, cycleBound)) {
            info.anchor = isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
            updateLastTickAnchor(info, lastTick);
            info.anchor = isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
        }
    } else {
        info.anchor = TextAnchor.TOP_CENTER;
        if (shouldAdjustForOverlap(lastTick, lastX, x, currentTickValue, cycleBound)) {
            info.anchor = isInverted() ? TextAnchor.TOP_LEFT : TextAnchor.TOP_RIGHT;
            updateLastTickAnchor(info, lastTick);
            info.anchor = isInverted() ? TextAnchor.TOP_RIGHT : TextAnchor.TOP_LEFT;
        }
    }
    
    info.rotationAnchor = info.anchor;
}

private boolean shouldAdjustForOverlap(CycleBoundTick lastTick, float lastX, float x, 
                                      double currentTickValue, double cycleBound) {
    return (lastTick != null) && (lastX == x) && (currentTickValue != cycleBound);
}

private void updateLastTickAnchor(TextAnchorInfo info, CycleBoundTick lastTick) {
    // Remove and replace the last tick with updated anchor
    if (!result.isEmpty()) {
        result.remove(result.size() - 1);
        result.add(new CycleBoundTick(
            this.boundMappedToLastCycle, lastTick.getNumber(),
            lastTick.getText(), info.anchor, info.anchor,
            lastTick.getAngle())
        );
        this.internalMarkerWhenTicksOverlap = true;
    }
}

// Helper class to encapsulate text anchor information
private static class TextAnchorInfo {
    TextAnchor anchor;
    TextAnchor rotationAnchor;
    double angle;
}