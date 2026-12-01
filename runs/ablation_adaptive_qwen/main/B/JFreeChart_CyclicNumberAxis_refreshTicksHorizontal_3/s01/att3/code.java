protected List refreshTicksHorizontal(Graphics2D g2,
                                      Rectangle2D dataArea,
                                      RectangleEdge edge)
{
    List result = new java.util.ArrayList();
    
    prepareGraphicsContext(g2);
    
    if (isAutoTickUnitSelection()) {
        selectAutoTickUnit(g2, dataArea, edge);
    }
    
    TickCalculationContext context = createTickCalculationContext();
    
    initializeTickBounds(context);
    
    processTicks(result, context, dataArea, edge);
    
    restoreBoundMapping(context);
    
    return result;
}

private void prepareGraphicsContext(Graphics2D g2) {
    Font tickLabelFont = getTickLabelFont();
    g2.setFont(tickLabelFont);
}

private TickCalculationContext createTickCalculationContext() {
    return new TickCalculationContext(
        getTickUnit().getSize(),
        getCycleBound(),
        getRange().getUpperBound(),
        this.boundMappedToLastCycle
    );
}

private void initializeTickBounds(TickCalculationContext context) {
    context.currentTickValue = Math.ceil(context.cycleBound / context.unit) * context.unit;
    context.cycled = false;
    this.boundMappedToLastCycle = false;
    
    if (context.upperValue == context.cycleBound) {
        context.currentTickValue = calculateLowestVisibleTickValue();
        context.cycled = true;
        this.boundMappedToLastCycle = true;
    }
}

private void processTicks(List result, TickCalculationContext context, 
                          Rectangle2D dataArea, RectangleEdge edge) {
    CycleBoundTick lastTick = null;
    float lastX = 0.0f;
    
    while (context.currentTickValue <= context.upperValue) {
        boolean cycleNow = shouldCycleNow(context);
        
        double xx = valueToJava2D(context.currentTickValue, dataArea, edge);
        String tickLabel = formatTickLabel(context.currentTickValue);
        float x = (float) xx;
        
        TextAnchorInfo textAnchorInfo = calculateTextAnchors(edge, lastTick, lastX, x, context.currentTickValue, context.cycleBound);
        
        CycleBoundTick tick = new CycleBoundTick(
            this.boundMappedToLastCycle,
            new Double(context.currentTickValue), 
            tickLabel, 
            textAnchorInfo.anchor,
            textAnchorInfo.rotationAnchor, 
            textAnchorInfo.angle
        );
        
        handleCycleBoundTick(result, tick, context.currentTickValue, context.cycleBound);
        
        lastTick = tick;
        lastX = x;
        
        result.add(tick);
        
        context.currentTickValue += context.unit;
        
        if (cycleNow) {
            resetForCycle(context);
        }
    }
}

private boolean shouldCycleNow(TickCalculationContext context) {
    return (context.currentTickValue + context.unit > context.upperValue) && !context.cycled;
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
        info.anchor = TextAnchor.CENTER_RIGHT;
    } else {
        if (edge == RectangleEdge.TOP) {
            info.anchor = TextAnchor.BOTTOM_CENTER;
        } else {
            info.anchor = TextAnchor.TOP_CENTER;
        }
        info.angle = 0.0;
    }
    
    info.rotationAnchor = info.anchor;
    
    // Handle overlapping ticks
    if (shouldAdjustForOverlap(lastTick, lastX, x, currentTickValue, cycleBound)) {
        adjustForTickOverlap(info, edge);
        this.internalMarkerWhenTicksOverlap = true;
    }
    
    return info;
}

private boolean shouldAdjustForOverlap(CycleBoundTick lastTick, float lastX, float x, 
                                      double currentTickValue, double cycleBound) {
    return (lastTick != null) && (lastX == x) && (currentTickValue != cycleBound);
}

private void adjustForTickOverlap(TextAnchorInfo info, RectangleEdge edge) {
    boolean isInverted = isInverted();
    
    if (isVerticalTickLabels()) {
        info.anchor = isInverted ? TextAnchor.TOP_RIGHT : TextAnchor.BOTTOM_RIGHT;
        info.rotationAnchor = isInverted ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
    } else {
        if (edge == RectangleEdge.TOP) {
            info.anchor = isInverted ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
            info.rotationAnchor = isInverted ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
        } else {
            info.anchor = isInverted ? TextAnchor.TOP_LEFT : TextAnchor.TOP_RIGHT;
            info.rotationAnchor = isInverted ? TextAnchor.TOP_RIGHT : TextAnchor.TOP_LEFT;
        }
    }
}

private void handleCycleBoundTick(List result, CycleBoundTick tick, 
                                 double currentTickValue, double cycleBound) {
    if (currentTickValue == cycleBound) {
        this.internalMarkerCycleBoundTick = tick;
    }
}

private void resetForCycle(TickCalculationContext context) {
    context.currentTickValue = calculateLowestVisibleTickValue();
    context.upperValue = context.cycleBound;
    context.cycled = true;
    this.boundMappedToLastCycle = true;
}

private void restoreBoundMapping(TickCalculationContext context) {
    this.boundMappedToLastCycle = context.originalBoundMapping;
}

// Helper classes to encapsulate state
private static class TickCalculationContext {
    final double unit;
    final double cycleBound;
    final double upperValue;
    final boolean originalBoundMapping;
    
    double currentTickValue;
    boolean cycled;
    
    TickCalculationContext(double unit, double cycleBound, double upperValue, boolean originalBoundMapping) {
        this.unit = unit;
        this.cycleBound = cycleBound;
        this.upperValue = upperValue;
        this.originalBoundMapping = originalBoundMapping;
    }
}

private static class TextAnchorInfo {
    TextAnchor anchor;
    TextAnchor rotationAnchor;
    double angle;
}