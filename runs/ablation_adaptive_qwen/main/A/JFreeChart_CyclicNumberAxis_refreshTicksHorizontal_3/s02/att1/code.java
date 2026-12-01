protected List refreshTicksHorizontal(Graphics2D g2,
                                      Rectangle2D dataArea,
                                      RectangleEdge edge) {

    List result = new java.util.ArrayList();
    prepareGraphicsContext(g2);
    
    if (isAutoTickUnitSelection()) {
        selectAutoTickUnit(g2, dataArea, edge);
    }

    TickCalculationContext context = initializeTickContext(dataArea, edge);
    
    if (context.upperValue == context.cycleBound) {
        handleBoundaryCondition(context);
    }

    processTicks(context, result, edge);
    
    this.boundMappedToLastCycle = context.originalBoundMapping;
    return result;
}

private void prepareGraphicsContext(Graphics2D g2) {
    Font tickLabelFont = getTickLabelFont();
    g2.setFont(tickLabelFont);
}

private TickCalculationContext initializeTickContext(Rectangle2D dataArea, RectangleEdge edge) {
    TickCalculationContext context = new TickCalculationContext();
    context.unit = getTickUnit().getSize();
    context.cycleBound = getCycleBound();
    context.currentTickValue = Math.ceil(context.cycleBound / context.unit) * context.unit;
    context.upperValue = getRange().getUpperBound();
    context.originalBoundMapping = this.boundMappedToLastCycle;
    this.boundMappedToLastCycle = false;
    return context;
}

private void handleBoundaryCondition(TickCalculationContext context) {
    context.currentTickValue = calculateLowestVisibleTickValue();
    context.cycled = true;
    this.boundMappedToLastCycle = true;
}

private void processTicks(TickCalculationContext context, List result, RectangleEdge edge) {
    CycleBoundTick lastTick = null;
    float lastX = 0.0f;

    while (context.currentTickValue <= context.upperValue) {
        boolean cycleNow = shouldCycleNow(context);
        
        double xx = valueToJava2D(context.currentTickValue, context.dataArea, edge);
        String tickLabel = formatTickLabel(context.currentTickValue);
        float x = (float) xx;
        
        TickAnchors anchors = calculateAnchors(edge, lastTick, lastX, x, context.currentTickValue, context.cycleBound);
        
        CycleBoundTick tick = createCycleBoundTick(context, tickLabel, anchors);
        
        if (context.currentTickValue == context.cycleBound) {
            this.internalMarkerCycleBoundTick = tick;
        }
        
        result.add(tick);
        lastTick = tick;
        lastX = x;

        context.currentTickValue += context.unit;

        if (cycleNow) {
            handleCycleTransition(context);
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

private TickAnchors calculateAnchors(RectangleEdge edge, CycleBoundTick lastTick, 
                                   float lastX, float x, double currentValue, double cycleBound) {
    TickAnchors anchors = new TickAnchors();
    anchors.angle = 0.0;
    
    if (isVerticalTickLabels()) {
        calculateVerticalAnchors(edge, anchors, lastTick, lastX, x, currentValue, cycleBound);
    } else {
        calculateHorizontalAnchors(edge, anchors, lastTick, lastX, x, currentValue, cycleBound);
    }
    
    return anchors;
}

private void calculateVerticalAnchors(RectangleEdge edge, TickAnchors anchors,
                                    CycleBoundTick lastTick, float lastX, float x,
                                    double currentValue, double cycleBound) {
    anchors.angle = (edge == RectangleEdge.TOP) ? Math.PI / 2.0 : -Math.PI / 2.0;
    anchors.anchor = TextAnchor.CENTER_RIGHT;
    
    if (shouldAdjustForOverlap(lastTick, lastX, x, currentValue, cycleBound)) {
        adjustAnchorsForOverlap(anchors, TextAnchor.TOP_RIGHT, TextAnchor.BOTTOM_RIGHT);
    }
    
    anchors.rotationAnchor = anchors.anchor;
}

private void calculateHorizontalAnchors(RectangleEdge edge, TickAnchors anchors,
                                      CycleBoundTick lastTick, float lastX, float x,
                                      double currentValue, double cycleBound) {
    if (edge == RectangleEdge.TOP) {
        anchors.anchor = TextAnchor.BOTTOM_CENTER;
        if (shouldAdjustForOverlap(lastTick, lastX, x, currentValue, cycleBound)) {
            adjustAnchorsForOverlap(anchors, TextAnchor.BOTTOM_LEFT, TextAnchor.BOTTOM_RIGHT);
        }
    } else {
        anchors.anchor = TextAnchor.TOP_CENTER;
        if (shouldAdjustForOverlap(lastTick, lastX, x, currentValue, cycleBound)) {
            adjustAnchorsForOverlap(anchors, TextAnchor.TOP_LEFT, TextAnchor.TOP_RIGHT);
        }
    }
    anchors.rotationAnchor = anchors.anchor;
}

private boolean shouldAdjustForOverlap(CycleBoundTick lastTick, float lastX, float x,
                                     double currentValue, double cycleBound) {
    return (lastTick != null) && (lastX == x) && (currentValue != cycleBound);
}

private void adjustAnchorsForOverlap(TickAnchors anchors, TextAnchor leftAnchor, TextAnchor rightAnchor) {
    anchors.anchor = isInverted() ? leftAnchor : rightAnchor;
    this.internalMarkerWhenTicksOverlap = true;
    anchors.rotationAnchor = isInverted() ? rightAnchor : leftAnchor;
}

private CycleBoundTick createCycleBoundTick(TickCalculationContext context, String tickLabel, TickAnchors anchors) {
    return new CycleBoundTick(
        this.boundMappedToLastCycle,
        new Double(context.currentTickValue), 
        tickLabel, 
        anchors.anchor,
        anchors.rotationAnchor, 
        anchors.angle
    );
}

private void handleCycleTransition(TickCalculationContext context) {
    context.currentTickValue = calculateLowestVisibleTickValue();
    context.upperValue = context.cycleBound;
    context.cycled = true;
    this.boundMappedToLastCycle = true;
}

// Helper classes to encapsulate state
private static class TickCalculationContext {
    double unit;
    double cycleBound;
    double currentTickValue;
    double upperValue;
    boolean cycled = false;
    Rectangle2D dataArea;
    boolean originalBoundMapping;
}

private static class TickAnchors {
    TextAnchor anchor;
    TextAnchor rotationAnchor;
    double angle;
}