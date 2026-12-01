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
        TextAnchor anchor = null;
        TextAnchor rotationAnchor = null;
        double angle = 0.0;
        
        if (isVerticalTickLabels()) {
            angle = (edge == RectangleEdge.TOP) ? Math.PI / 2.0 : -Math.PI / 2.0;
            anchor = TextAnchor.CENTER_RIGHT;
            
            // Handle tick overlap when cycling
            if ((lastTick != null) && (lastX == x) && (currentTickValue != cycleBound)) {
                handleTickOverlap(result, lastTick, anchor, isInverted(), true);
                anchor = isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
                this.internalMarkerWhenTicksOverlap = true;
            }
            rotationAnchor = anchor;
        }
        else {
            boolean isTopEdge = (edge == RectangleEdge.TOP);
            anchor = isTopEdge ? TextAnchor.BOTTOM_CENTER : TextAnchor.TOP_CENTER;
            
            // Handle tick overlap for horizontal labels
            if ((lastTick != null) && (lastX == x) && (currentTickValue != cycleBound)) {
                handleTickOverlap(result, lastTick, anchor, isInverted(), false);
                anchor = getHorizontalOverlapAnchor(isInverted(), isTopEdge);
                this.internalMarkerWhenTicksOverlap = true;
            }
            rotationAnchor = anchor;
        }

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

private void handleTickOverlap(List result, CycleBoundTick lastTick, 
                              TextAnchor baseAnchor, boolean isInverted, 
                              boolean isVertical) {
    TextAnchor newAnchor = getOverlapAdjustedAnchor(baseAnchor, isInverted, isVertical);
    result.remove(result.size() - 1);
    result.add(new CycleBoundTick(
        this.boundMappedToLastCycle, lastTick.getNumber(),
        lastTick.getText(), newAnchor, newAnchor,
        lastTick.getAngle())
    );
}

private TextAnchor getOverlapAdjustedAnchor(TextAnchor baseAnchor, 
                                           boolean isInverted, boolean isVertical) {
    if (isVertical) {
        return isInverted ? TextAnchor.TOP_RIGHT : TextAnchor.BOTTOM_RIGHT;
    } else {
        boolean isBottom = (baseAnchor == TextAnchor.BOTTOM_CENTER);
        if (isBottom) {
            return isInverted ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
        } else {
            return isInverted ? TextAnchor.TOP_LEFT : TextAnchor.TOP_RIGHT;
        }
    }
}

private TextAnchor getHorizontalOverlapAnchor(boolean isInverted, boolean isTopEdge) {
    if (isTopEdge) {
        return isInverted ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
    } else {
        return isInverted ? TextAnchor.TOP_RIGHT : TextAnchor.TOP_LEFT;
    }
}