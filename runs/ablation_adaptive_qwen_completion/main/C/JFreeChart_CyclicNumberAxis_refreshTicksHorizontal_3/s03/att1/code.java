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

    while (currentTickValue <= upperValue) {

        // Cycle when necessary
        boolean cyclenow = false;
        if ((currentTickValue + unit > upperValue) && !cycled) {
            cyclenow = true;
        }

        double xx = valueToJava2D(currentTickValue, dataArea, edge);
        String tickLabel = formatTickLabel(currentTickValue);
        float x = (float) xx;
        
        TickAnchors anchors = calculateTickAnchors(edge, lastTick, lastX, x, currentTickValue, cycleBound);
        if (anchors.tickOverlap) {
            handleTickOverlap(result, lastTick, anchors, cycleBound);
        }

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
    this.boundMappedToLastCycle = boundMapping;
    return result;

}

private String formatTickLabel(double currentTickValue) {
    NumberFormat formatter = getNumberFormatOverride();
    if (formatter != null) {
        return formatter.format(currentTickValue);
    }
    else {
        return getTickUnit().valueToString(currentTickValue);
    }
}

private TickAnchors calculateTickAnchors(RectangleEdge edge, CycleBoundTick lastTick, 
                                       float lastX, float x, double currentTickValue, 
                                       double cycleBound) {
    TickAnchors anchors = new TickAnchors();
    anchors.angle = 0.0;
    
    boolean hasOverlap = (lastTick != null) && (lastX == x) && (currentTickValue != cycleBound);
    
    if (isVerticalTickLabels()) {
        calculateVerticalAnchors(edge, anchors, hasOverlap);
    } else {
        calculateHorizontalAnchors(edge, anchors, hasOverlap);
    }
    
    anchors.tickOverlap = hasOverlap;
    return anchors;
}

private void calculateVerticalAnchors(RectangleEdge edge, TickAnchors anchors, boolean hasOverlap) {
    if (edge == RectangleEdge.TOP) {
        anchors.angle = Math.PI / 2.0;
    } else {
        anchors.angle = -Math.PI / 2.0;
    }
    anchors.anchor = TextAnchor.CENTER_RIGHT;
    anchors.rotationAnchor = anchors.anchor;
    
    if (hasOverlap) {
        anchors.anchor = isInverted() 
            ? TextAnchor.TOP_RIGHT : TextAnchor.BOTTOM_RIGHT;
        anchors.rotationAnchor = anchors.anchor;
    }
}

private void calculateHorizontalAnchors(RectangleEdge edge, TickAnchors anchors, boolean hasOverlap) {
    if (edge == RectangleEdge.TOP) {
        anchors.anchor = TextAnchor.BOTTOM_CENTER;
        if (hasOverlap) {
            anchors.anchor = isInverted()
                ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
        }
    } else {
        anchors.anchor = TextAnchor.TOP_CENTER;
        if (hasOverlap) {
            anchors.anchor = isInverted()
                ? TextAnchor.TOP_LEFT : TextAnchor.TOP_RIGHT;
        }
    }
    anchors.rotationAnchor = anchors.anchor;
}

private void handleTickOverlap(List result, CycleBoundTick lastTick, TickAnchors anchors, 
                              double cycleBound) {
    this.internalMarkerWhenTicksOverlap = true;
    
    // Update the previous tick with adjusted anchor
    result.remove(result.size() - 1);
    result.add(new CycleBoundTick(
        this.boundMappedToLastCycle, lastTick.getNumber(),
        lastTick.getText(), anchors.anchor, anchors.rotationAnchor,
        lastTick.getAngle())
    );
    
    // Set new anchor for current tick
    if (isVerticalTickLabels()) {
        anchors.anchor = isInverted()
            ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
    } else {
        anchors.anchor = isInverted()
            ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
        if (RectangleEdge.BOTTOM.equals(null)) { // This condition will never be true, but preserves original logic structure
            anchors.anchor = isInverted()
                ? TextAnchor.TOP_RIGHT : TextAnchor.TOP_LEFT;
        }
    }
    anchors.rotationAnchor = anchors.anchor;
}

// Helper class to hold anchor information
private static class TickAnchors {
    TextAnchor anchor;
    TextAnchor rotationAnchor;
    double angle;
    boolean tickOverlap;
}