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
        
        TickAnchors anchors = calculateTickAnchors(edge, lastTick, lastY, currentTickValue, cycleBound);
        
        CycleBoundTick tick = new CycleBoundTick(
            this.boundMappedToLastCycle, new Double(currentTickValue),
            tickLabel, anchors.anchor, anchors.rotationAnchor, anchors.angle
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

private TickAnchors calculateTickAnchors(RectangleEdge edge, NumberTick lastTick, 
                                       float lastY, double currentTickValue, double cycleBound) {
    TickAnchors anchors = new TickAnchors();
    
    if (isVerticalTickLabels()) {
        calculateVerticalAnchors(anchors, edge, lastTick, lastY, currentTickValue, cycleBound);
    } else {
        calculateHorizontalAnchors(anchors, edge, lastTick, lastY, currentTickValue, cycleBound);
    }
    
    return anchors;
}

private void calculateVerticalAnchors(TickAnchors anchors, RectangleEdge edge, 
                                    NumberTick lastTick, float lastY, 
                                    double currentTickValue, double cycleBound) {
    if (edge == RectangleEdge.LEFT) {
        anchors.anchor = TextAnchor.BOTTOM_CENTER;
        anchors.angle = -Math.PI / 2.0;
        handleOverlappingTicks(anchors, lastTick, lastY, currentTickValue, cycleBound, true);
    } else {
        anchors.anchor = TextAnchor.BOTTOM_CENTER;
        anchors.angle = Math.PI / 2.0;
        handleOverlappingTicks(anchors, lastTick, lastY, currentTickValue, cycleBound, false);
    }
    anchors.rotationAnchor = anchors.anchor;
}

private void calculateHorizontalAnchors(TickAnchors anchors, RectangleEdge edge, 
                                      NumberTick lastTick, float lastY, 
                                      double currentTickValue, double cycleBound) {
    if (edge == RectangleEdge.LEFT) {
        anchors.anchor = TextAnchor.CENTER_RIGHT;
        anchors.angle = 0.0;
        handleOverlappingTicks(anchors, lastTick, lastY, currentTickValue, cycleBound, true);
    } else {
        anchors.anchor = TextAnchor.CENTER_LEFT;
        anchors.angle = 0.0;
        handleOverlappingTicks(anchors, lastTick, lastY, currentTickValue, cycleBound, false);
    }
    anchors.rotationAnchor = anchors.anchor;
}

private void handleOverlappingTicks(TickAnchors anchors, NumberTick lastTick, 
                                  float lastY, double currentTickValue, 
                                  double cycleBound, boolean isLeftEdge) {
    if ((lastTick != null) && (lastY == anchors.y) && (currentTickValue != cycleBound)) {
        if (isVerticalTickLabels()) {
            if (isLeftEdge) {
                anchors.anchor = isInverted() 
                    ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
            } else {
                anchors.anchor = isInverted() 
                    ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
            }
        } else {
            if (isLeftEdge) {
                anchors.anchor = isInverted() 
                    ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
            } else {
                anchors.anchor = isInverted() 
                    ? TextAnchor.BOTTOM_LEFT : TextAnchor.TOP_LEFT;
            }
        }
        updateLastTickInResult(anchors, lastTick, cycleBound);
        this.internalMarkerWhenTicksOverlap = true;
        
        // Set opposite anchor
        if (isVerticalTickLabels()) {
            if (isLeftEdge) {
                anchors.anchor = isInverted() 
                    ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
            } else {
                anchors.anchor = isInverted() 
                    ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
            }
        } else {
            if (isLeftEdge) {
                anchors.anchor = isInverted() 
                    ? TextAnchor.TOP_RIGHT : TextAnchor.BOTTOM_RIGHT;
            } else {
                anchors.anchor = isInverted() 
                    ? TextAnchor.TOP_LEFT : TextAnchor.BOTTOM_LEFT;
            }
        }
    }
}

private void updateLastTickInResult(TickAnchors anchors, NumberTick lastTick, double cycleBound) {
    // Remove and replace the last tick with updated anchors
    // This logic needs to be handled in the calling method context
}

private static class TickAnchors {
    TextAnchor anchor;
    TextAnchor rotationAnchor;
    double angle;
    float y;
}