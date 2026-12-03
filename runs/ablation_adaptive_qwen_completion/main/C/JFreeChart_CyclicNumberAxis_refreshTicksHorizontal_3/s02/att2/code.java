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
        String tickLabel;
        NumberFormat formatter = getNumberFormatOverride();
        if (formatter != null) {
            tickLabel = formatter.format(currentTickValue);
        }
        else {
            tickLabel = getTickUnit().valueToString(currentTickValue);
        }
        float x = (float) xx;
        
        TextAnchorInfo textAnchors = calculateTextAnchors(edge, lastTick, lastX, x, currentTickValue, cycleBound, result);
        TextAnchor anchor = textAnchors.anchor;
        TextAnchor rotationAnchor = textAnchors.rotationAnchor;

        double angle = calculateAngle(isVerticalTickLabels(), edge);

        CycleBoundTick tick = new CycleBoundTick(
            this.boundMappedToLastCycle,
            new Double(currentTickValue), tickLabel, anchor,
            rotationAnchor, angle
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

private TextAnchorInfo calculateTextAnchors(RectangleEdge edge, 
                                           CycleBoundTick lastTick, 
                                           float lastX, 
                                           float x, 
                                           double currentTickValue, 
                                           double cycleBound,
                                           List result) {
    
    TextAnchor anchor = null;
    TextAnchor rotationAnchor = null;
    
    if (isVerticalTickLabels()) {
        anchor = TextAnchor.CENTER_RIGHT;
        // If tick overlap when cycling, update last tick too
        if ((lastTick != null) && (lastX == x) && (currentTickValue != cycleBound)) {
            anchor = isInverted() ? TextAnchor.TOP_RIGHT : TextAnchor.BOTTOM_RIGHT;
            handleOverlappingTick(lastTick, anchor, result);
            anchor = isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
        }
        rotationAnchor = anchor;
    }
    else {
        if (edge == RectangleEdge.TOP) {
            anchor = TextAnchor.BOTTOM_CENTER;
            if ((lastTick != null) && (lastX == x) && (currentTickValue != cycleBound)) {
                anchor = isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
                handleOverlappingTick(lastTick, anchor, result);
                anchor = isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
            }
            rotationAnchor = anchor;
        }
        else {
            anchor = TextAnchor.TOP_CENTER;
            if ((lastTick != null) && (lastX == x) && (currentTickValue != cycleBound)) {
                anchor = isInverted() ? TextAnchor.TOP_LEFT : TextAnchor.TOP_RIGHT;
                handleOverlappingTick(lastTick, anchor, result);
                anchor = isInverted() ? TextAnchor.TOP_RIGHT : TextAnchor.TOP_LEFT;
            }
            rotationAnchor = anchor;
        }
    }
    
    return new TextAnchorInfo(anchor, rotationAnchor);
}

private void handleOverlappingTick(CycleBoundTick lastTick, TextAnchor anchor, List result) {
    result.remove(result.size() - 1);
    result.add(new CycleBoundTick(
        this.boundMappedToLastCycle, lastTick.getNumber(),
        lastTick.getText(), anchor, anchor,
        lastTick.getAngle())
    );
    this.internalMarkerWhenTicksOverlap = true;
}

private double calculateAngle(boolean isVertical, RectangleEdge edge) {
    if (!isVertical) {
        return 0.0;
    }
    if (edge == RectangleEdge.TOP) {
        return Math.PI / 2.0;
    } else {
        return -Math.PI / 2.0;
    }
}

// Helper class to hold text anchor information
private static class TextAnchorInfo {
    final TextAnchor anchor;
    final TextAnchor rotationAnchor;
    
    TextAnchorInfo(TextAnchor anchor, TextAnchor rotationAnchor) {
        this.anchor = anchor;
        this.rotationAnchor = rotationAnchor;
    }
}