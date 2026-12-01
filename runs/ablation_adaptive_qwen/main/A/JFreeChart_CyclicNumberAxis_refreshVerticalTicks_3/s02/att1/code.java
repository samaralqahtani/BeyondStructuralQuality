protected List refreshVerticalTicks(Graphics2D g2,
                                    Rectangle2D dataArea,
                                    RectangleEdge edge) {

    List result = new java.util.ArrayList();
    result.clear();

    prepareTickRendering(g2, dataArea, edge);

    TickCalculationContext context = initializeTickCalculation();
    
    processTicks(g2, dataArea, edge, result, context);

    finalizeTickCalculation(context);
    
    return result;
}

private void prepareTickRendering(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    Font tickLabelFont = getTickLabelFont();
    g2.setFont(tickLabelFont);
    if (isAutoTickUnitSelection()) {
        selectAutoTickUnit(g2, dataArea, edge);
    }
}

private TickCalculationContext initializeTickCalculation() {
    TickCalculationContext context = new TickCalculationContext();
    context.unit = getTickUnit().getSize();
    context.cycleBound = getCycleBound();
    context.currentTickValue = Math.ceil(context.cycleBound / context.unit) * context.unit;
    context.upperValue = getRange().getUpperBound();
    context.boundMapping = this.boundMappedToLastCycle;
    this.boundMappedToLastCycle = true;
    
    if (context.upperValue == context.cycleBound) {
        context.currentTickValue = calculateLowestVisibleTickValue();
        context.cycled = true;
        this.boundMappedToLastCycle = true;
    }
    
    return context;
}

private void processTicks(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge, 
                         List result, TickCalculationContext context) {
    
    NumberTick lastTick = null;
    float lastY = 0.0f;

    while (context.currentTickValue <= context.upperValue) {
        boolean cyclenow = shouldCycleNow(context);
        
        double yy = valueToJava2D(context.currentTickValue, dataArea, edge);
        String tickLabel = formatTickLabel(context.currentTickValue);
        
        float y = (float) yy;
        
        TickAnchors anchors = calculateAnchors(edge, lastTick, lastY, 
                                             context.currentTickValue, context.cycleBound);
        
        CycleBoundTick tick = createTick(context.currentTickValue, tickLabel, 
                                       anchors.anchor, anchors.rotationAnchor, 
                                       anchors.angle, context.boundMappedToLastCycle);
        
        handleCycleBoundTick(result, tick, context.currentTickValue, context.cycleBound);
        
        result.add(tick);
        lastTick = tick;
        lastY = y;

        context.currentTickValue += context.unit;

        if (cyclenow) {
            updateContextForCycle(context);
        }
    }
}

private boolean shouldCycleNow(TickCalculationContext context) {
    return (context.currentTickValue + context.unit > context.upperValue) && !context.cycled;
}

private String formatTickLabel(double currentValue) {
    NumberFormat formatter = getNumberFormatOverride();
    if (formatter != null) {
        return formatter.format(currentValue);
    } else {
        return getTickUnit().valueToString(currentValue);
    }
}

private TickAnchors calculateAnchors(RectangleEdge edge, NumberTick lastTick, 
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
        handleOverlappingTicks(anchors, lastTick, lastY, currentTickValue, cycleBound, true);
    } else {
        anchors.anchor = TextAnchor.CENTER_LEFT;
        handleOverlappingTicks(anchors, lastTick, lastY, currentTickValue, cycleBound, false);
    }
    anchors.rotationAnchor = anchors.anchor;
}

private void handleOverlappingTicks(TickAnchors anchors, NumberTick lastTick, float lastY, 
                                  double currentTickValue, double cycleBound, boolean isLeftEdge) {
    
    if ((lastTick != null) && (lastY == lastY) && (currentTickValue != cycleBound)) {
        if (isLeftEdge) {
            anchors.anchor = isInverted() 
                ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
        } else {
            anchors.anchor = isInverted() 
                ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
        }
    }
}

private CycleBoundTick createTick(double value, String label, TextAnchor anchor, 
                                TextAnchor rotationAnchor, double angle, boolean boundMapped) {
    return new CycleBoundTick(boundMapped, new Double(value), label, 
                            anchor, rotationAnchor, angle);
}

private void handleCycleBoundTick(List result, CycleBoundTick tick, 
                                double currentValue, double cycleBound) {
    if (currentValue == cycleBound) {
        this.internalMarkerCycleBoundTick = tick;
        // Handle overlapping tick removal and replacement if needed
        if (!result.isEmpty()) {
            NumberTick lastTick = (NumberTick) result.get(result.size() - 1);
            // Additional logic can be added here if needed
        }
    }
}

private void updateContextForCycle(TickCalculationContext context) {
    context.currentTickValue = calculateLowestVisibleTickValue();
    context.upperValue = context.cycleBound;
    context.cycled = true;
    this.boundMappedToLastCycle = false;
}

private void finalizeTickCalculation(TickCalculationContext context) {
    this.boundMappedToLastCycle = context.boundMapping;
}

private static class TickCalculationContext {
    double unit;
    double cycleBound;
    double currentTickValue;
    double upperValue;
    boolean cycled = false;
    boolean boundMapping;
}

private static class TickAnchors {
    TextAnchor anchor;
    TextAnchor rotationAnchor;
    double angle;
}