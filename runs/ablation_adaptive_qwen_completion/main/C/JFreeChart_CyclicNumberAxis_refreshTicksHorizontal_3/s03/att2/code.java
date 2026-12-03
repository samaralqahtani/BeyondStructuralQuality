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
        boolean cyclenow = shouldCycleNow(currentTickValue, unit, upperValue, cycled);

        double xx = valueToJava2D(currentTickValue, dataArea, edge);
        String tickLabel = formatTickLabel(currentTickValue);
        float x = (float) xx;
        
        TextAnchor anchor = null;
        TextAnchor rotationAnchor = null;
        double angle = 0.0;
        
        if (isVerticalTickLabels()) {
            angle = getVerticalLabelAngle(edge);
            anchor = TextAnchor.CENTER_RIGHT;
            
            if (shouldUpdateLastTick(lastTick, lastX, x, currentTickValue, cycleBound)) {
                anchor = getOverlappingTickAnchor(true);
                updateLastTick(result, lastTick, anchor);
                this.internalMarkerWhenTicksOverlap = true;
                anchor = getOverlappingTickAnchor(false);
            }
            rotationAnchor = anchor;
        }
        else {
            if (edge == RectangleEdge.TOP) {
                anchor = TextAnchor.BOTTOM_CENTER;
                if (shouldUpdateLastTick(lastTick, lastX, x, currentTickValue, cycleBound)) {
                    anchor = getOverlappingTickAnchor(true);
                    updateLastTick(result, lastTick, anchor);
                    this.internalMarkerWhenTicksOverlap = true;
                    anchor = getOverlappingTickAnchor(false);
                }
                rotationAnchor = anchor;
            }
            else {
                anchor = TextAnchor.TOP_CENTER;
                if (shouldUpdateLastTick(lastTick, lastX, x, currentTickValue, cycleBound)) {
                    anchor = getOverlappingTickAnchor(true);
                    updateLastTick(result, lastTick, anchor);
                    this.internalMarkerWhenTicksOverlap = true;
                    anchor = getOverlappingTickAnchor(false);
                }
                rotationAnchor = anchor;
            }
        }

        CycleBoundTick tick = createCycleBoundTick(currentTickValue, tickLabel, 
                                                   anchor, rotationAnchor, angle);
        handleCycleBoundTick(result, tick, currentTickValue, cycleBound);
        lastTick = tick;
        lastX = x;

        currentTickValue += unit;

        if (cyclenow) {
            updateCycleParameters(currentTickValue, upperValue, cycleBound, cycled);
        }

    }
    this.boundMappedToLastCycle = boundMapping;
    return result;

}

private boolean shouldCycleNow(double currentTickValue, double unit, 
                              double upperValue, boolean cycled) {
    return (currentTickValue + unit > upperValue) && !cycled;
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

private double getVerticalLabelAngle(RectangleEdge edge) {
    return edge == RectangleEdge.TOP ? Math.PI / 2.0 : -Math.PI / 2.0;
}

private boolean shouldUpdateLastTick(CycleBoundTick lastTick, float lastX, 
                                    float x, double currentTickValue, double cycleBound) {
    return (lastTick != null) && (lastX == x) && (currentTickValue != cycleBound);
}

private TextAnchor getOverlappingTickAnchor(boolean isFirst) {
    if (isFirst) {
        return isInverted() ? TextAnchor.TOP_RIGHT : TextAnchor.BOTTOM_RIGHT;
    } else {
        return isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
    }
}

private void updateLastTick(List result, CycleBoundTick lastTick, TextAnchor anchor) {
    result.remove(result.size() - 1);
    result.add(new CycleBoundTick(
        this.boundMappedToLastCycle, lastTick.getNumber(),
        lastTick.getText(), anchor, anchor, lastTick.getAngle())
    );
}

private CycleBoundTick createCycleBoundTick(double currentTickValue, String tickLabel,
                                           TextAnchor anchor, TextAnchor rotationAnchor, 
                                           double angle) {
    return new CycleBoundTick(
        this.boundMappedToLastCycle,
        new Double(currentTickValue), tickLabel, anchor,
        rotationAnchor, angle
    );
}

private void handleCycleBoundTick(List result, CycleBoundTick tick, 
                                 double currentTickValue, double cycleBound) {
    if (currentTickValue == cycleBound) {
        this.internalMarkerCycleBoundTick = tick;
    }
    result.add(tick);
}

private void updateCycleParameters(double currentTickValue, double upperValue, 
                                  double cycleBound, boolean cycled) {
    currentTickValue = calculateLowestVisibleTickValue();
    upperValue = cycleBound;
    cycled = true;
    this.boundMappedToLastCycle = true;
}