protected List refreshVerticalTicks(Graphics2D g2,
                                    Rectangle2D dataArea,
                                    RectangleEdge edge) {

    List result = new java.util.ArrayList();
    result.clear();

    prepareTickRendering(g2, dataArea, edge);

    double unit = getTickUnit().getSize();
    double cycleBound = getCycleBound();
    double upperValue = getRange().getUpperBound();
    boolean boundMapping = this.boundMappedToLastCycle;
    
    TickCalculationContext context = initializeTickContext(cycleBound, upperValue);
    
    while (context.currentTickValue <= context.upperValue) {
        context.cyclenow = shouldCycleNow(context.currentTickValue, unit, 
                                         context.upperValue, context.cycled);
        
        processTick(result, g2, dataArea, edge, unit, cycleBound, context);
        
        updateContextForNextTick(context, unit, cycleBound);
    }
    
    this.boundMappedToLastCycle = boundMapping;
    return result;
}

private void prepareTickRendering(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    Font tickLabelFont = getTickLabelFont();
    g2.setFont(tickLabelFont);
    if (isAutoTickUnitSelection()) {
        selectAutoTickUnit(g2, dataArea, edge);
    }
}

private TickCalculationContext initializeTickContext(double cycleBound, double upperValue) {
    TickCalculationContext context = new TickCalculationContext();
    context.currentTickValue = Math.ceil(cycleBound / getTickUnit().getSize()) * getTickUnit().getSize();
    context.upperValue = upperValue;
    context.boundMappedToLastCycleOriginal = this.boundMappedToLastCycle;
    this.boundMappedToLastCycle = true;
    
    if (upperValue == cycleBound) {
        context.currentTickValue = calculateLowestVisibleTickValue();
        context.cycled = true;
        this.boundMappedToLastCycle = true;
    }
    
    return context;
}

private boolean shouldCycleNow(double currentTickValue, double unit, 
                              double upperValue, boolean cycled) {
    return (currentTickValue + unit > upperValue) && !cycled;
}

private void processTick(List result, Graphics2D g2, Rectangle2D dataArea, 
                        RectangleEdge edge, double unit, double cycleBound, 
                        TickCalculationContext context) {
    double yy = valueToJava2D(context.currentTickValue, dataArea, edge);
    String tickLabel = formatTickLabel(context.currentTickValue);
    float y = (float) yy;
    
    TickAnchors anchors = calculateTextAnchors(edge, context.lastTick, 
                                              context.lastY, y, context.currentTickValue, cycleBound);
    
    CycleBoundTick tick = createCycleBoundTick(context.currentTickValue, tickLabel, 
                                               anchors, context.boundMappedToLastCycle);
    
    handleTickOverlap(result, tick, context.lastTick, y, context.currentTickValue, cycleBound, anchors);
    
    if (context.currentTickValue == cycleBound) {
        this.internalMarkerCycleBoundTick = tick;
    }
    
    result.add(tick);
    context.lastTick = tick;
    context.lastY = y;
}

private String formatTickLabel(double value) {
    NumberFormat formatter = getNumberFormatOverride();
    if (formatter != null) {
        return formatter.format(value);
    } else {
        return getTickUnit().valueToString(value);
    }
}

private TickAnchors calculateTextAnchors(RectangleEdge edge, NumberTick lastTick, 
                                       float lastY, float currentY, 
                                       double currentValue, double cycleBound) {
    TickAnchors anchors = new TickAnchors();
    double angle = 0.0;
    
    if (isVerticalTickLabels()) {
        anchors.anchor = TextAnchor.BOTTOM_CENTER;
        angle = (edge == RectangleEdge.LEFT) ? -Math.PI / 2.0 : Math.PI / 2.0;
        
        if (hasTickOverlap(lastTick, lastY, currentY, currentValue, cycleBound)) {
            anchors.anchor = isInverted() 
                ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
            anchors.overlapAnchor = isInverted() 
                ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
        }
    } else {
        anchors.anchor = (edge == RectangleEdge.LEFT) 
            ? TextAnchor.CENTER_RIGHT : TextAnchor.CENTER_LEFT;
            
        if (hasTickOverlap(lastTick, lastY, currentY, currentValue, cycleBound)) {
            anchors.anchor = isInverted() 
                ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
            if (edge != RectangleEdge.LEFT) {
                anchors.anchor = isInverted() 
                    ? TextAnchor.BOTTOM_LEFT : TextAnchor.TOP_LEFT;
            }
            anchors.overlapAnchor = isInverted() 
                ? TextAnchor.TOP_RIGHT : TextAnchor.BOTTOM_RIGHT;
            if (edge != RectangleEdge.LEFT) {
                anchors.overlapAnchor = isInverted() 
                    ? TextAnchor.TOP_LEFT : TextAnchor.BOTTOM_LEFT;
            }
        }
    }
    
    anchors.rotationAnchor = anchors.anchor;
    anchors.angle = angle;
    return anchors;
}

private boolean hasTickOverlap(NumberTick lastTick, float lastY, float currentY, 
                              double currentValue, double cycleBound) {
    return (lastTick != null) && (lastY == currentY) && (currentValue != cycleBound);
}

private CycleBoundTick createCycleBoundTick(double value, String label, 
                                          TickAnchors anchors, boolean boundMapped) {
    return new CycleBoundTick(boundMapped, new Double(value), label, 
                             anchors.anchor, anchors.rotationAnchor, anchors.angle);
}

private void handleTickOverlap(List result, CycleBoundTick currentTick, 
                              NumberTick lastTick, float currentY, 
                              double currentValue, double cycleBound, 
                              TickAnchors anchors) {
    if (hasTickOverlap(lastTick, 0.0f, currentY, currentValue, cycleBound) && anchors.overlapAnchor != null) {
        result.remove(result.size() - 1);
        result.add(new CycleBoundTick(this.boundMappedToLastCycle, lastTick.getNumber(),
                                     lastTick.getText(), anchors.overlapAnchor, 
                                     anchors.overlapAnchor, lastTick.getAngle()));
        this.internalMarkerWhenTicksOverlap = true;
    }
}

private void updateContextForNextTick(TickCalculationContext context, double unit, 
                                     double cycleBound) {
    context.currentTickValue += unit;
    
    if (context.cyclenow) {
        context.currentTickValue = calculateLowestVisibleTickValue();
        context.upperValue = cycleBound;
        context.cycled = true;
        this.boundMappedToLastCycle = false;
    }
}

private static class TickCalculationContext {
    double currentTickValue;
    double upperValue;
    boolean cycled = false;
    boolean cyclenow = false;
    boolean boundMappedToLastCycleOriginal;
    NumberTick lastTick = null;
    float lastY = 0.0f;
    boolean boundMappedToLastCycle = true;
}

private static class TickAnchors {
    TextAnchor anchor;
    TextAnchor rotationAnchor;
    TextAnchor overlapAnchor;
    double angle;
}