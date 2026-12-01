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
        
        TickAnchors anchors = calculateTextAnchors(edge, lastTick, lastX, x, currentTickValue, cycleBound);
        if (anchors.tickOverlap) {
            handleOverlappingTicks(result, lastTick, anchors);
        }

        CycleBoundTick tick = createCycleBoundTick(currentTickValue, tickLabel, anchors.anchor, anchors.rotationAnchor);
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

private String formatTickLabel(double value) {
    NumberFormat formatter = getNumberFormatOverride();
    if (formatter != null) {
        return formatter.format(value);
    }
    else {
        return getTickUnit().valueToString(value);
    }
}

private TickAnchors calculateTextAnchors(RectangleEdge edge, CycleBoundTick lastTick, 
                                       float lastX, float x, double currentTickValue, double cycleBound) {
    TickAnchors anchors = new TickAnchors();
    
    if (isVerticalTickLabels()) {
        anchors.angle = (edge == RectangleEdge.TOP) ? Math.PI / 2.0 : -Math.PI / 2.0;
        anchors.anchor = TextAnchor.CENTER_RIGHT;
        anchors.rotationAnchor = anchors.anchor;
        
        if (hasTickOverlap(lastTick, lastX, x, currentTickValue, cycleBound)) {
            anchors.tickOverlap = true;
            if (isInverted()) {
                anchors.anchor = TextAnchor.TOP_RIGHT;
                anchors.overlapAnchor = TextAnchor.BOTTOM_RIGHT;
            } else {
                anchors.anchor = TextAnchor.BOTTOM_RIGHT;
                anchors.overlapAnchor = TextAnchor.TOP_RIGHT;
            }
        }
    }
    else {
        if (edge == RectangleEdge.TOP) {
            anchors.anchor = TextAnchor.BOTTOM_CENTER;
            anchors.rotationAnchor = anchors.anchor;
            
            if (hasTickOverlap(lastTick, lastX, x, currentTickValue, cycleBound)) {
                anchors.tickOverlap = true;
                if (isInverted()) {
                    anchors.anchor = TextAnchor.BOTTOM_LEFT;
                    anchors.overlapAnchor = TextAnchor.BOTTOM_RIGHT;
                } else {
                    anchors.anchor = TextAnchor.BOTTOM_RIGHT;
                    anchors.overlapAnchor = TextAnchor.BOTTOM_LEFT;
                }
            }
        }
        else {
            anchors.anchor = TextAnchor.TOP_CENTER;
            anchors.rotationAnchor = anchors.anchor;
            
            if (hasTickOverlap(lastTick, lastX, x, currentTickValue, cycleBound)) {
                anchors.tickOverlap = true;
                if (isInverted()) {
                    anchors.anchor = TextAnchor.TOP_LEFT;
                    anchors.overlapAnchor = TextAnchor.TOP_RIGHT;
                } else {
                    anchors.anchor = TextAnchor.TOP_RIGHT;
                    anchors.overlapAnchor = TextAnchor.TOP_LEFT;
                }
            }
        }
    }
    
    return anchors;
}

private boolean hasTickOverlap(CycleBoundTick lastTick, float lastX, float x, 
                              double currentTickValue, double cycleBound) {
    return (lastTick != null) && (lastX == x) && (currentTickValue != cycleBound);
}

private void handleOverlappingTicks(List result, CycleBoundTick lastTick, TickAnchors anchors) {
    result.remove(result.size() - 1);
    result.add(new CycleBoundTick(
        this.boundMappedToLastCycle, lastTick.getNumber(),
        lastTick.getText(), anchors.overlapAnchor, anchors.overlapAnchor,
        lastTick.getAngle())
    );
    this.internalMarkerWhenTicksOverlap = true;
}

private CycleBoundTick createCycleBoundTick(double value, String label, 
                                           TextAnchor anchor, TextAnchor rotationAnchor) {
    return new CycleBoundTick(
        this.boundMappedToLastCycle,
        new Double(value), label, anchor,
        rotationAnchor, 0.0
    );
}

// Helper class to encapsulate anchor information
private static class TickAnchors {
    TextAnchor anchor;
    TextAnchor rotationAnchor;
    TextAnchor overlapAnchor;
    double angle;
    boolean tickOverlap = false;
}