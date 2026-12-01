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
    
    initializeTickLoop(context);
    
    processTickLoop(g2, dataArea, edge, result, context);
    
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

private void initializeTickLoop(TickCalculationContext context) {
    context.currentTickValue = Math.ceil(context.cycleBound / context.unit) * context.unit;
    
    if (context.upperValue == context.cycleBound) {
        context.currentTickValue = calculateLowestVisibleTickValue();
        context.cycled = true;
        this.boundMappedToLastCycle = true;
    }
}

private void processTickLoop(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge, 
                           List result, TickCalculationContext context) {
    CycleBoundTick lastTick = null;
    float lastX = 0.0f;
    
    while (context.currentTickValue <= context.upperValue) {
        boolean cycleNow = shouldCycleNow(context);
        
        double xx = valueToJava2D(context.currentTickValue, dataArea, edge);
        String tickLabel = formatTickLabel(context.currentTickValue);
        float x = (float) xx;
        
        TextAnchorInfo anchorInfo = calculateTextAnchors(g2, edge, lastTick, lastX, 
                                                         context.currentTickValue, context.cycleBound);
        
        CycleBoundTick tick = createCycleBoundTick(context, anchorInfo, xx, tickLabel);
        
        handleSpecialTicks(result, context, tick, context.currentTickValue);
        
        updateLastTickInfo(tick, x, lastTick, lastX);
        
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

private TextAnchorInfo calculateTextAnchors(Graphics2D g2, RectangleEdge edge, 
                                          CycleBoundTick lastTick, float lastX,
                                          double currentTickValue, double cycleBound) {
    TextAnchor anchor = null;
    TextAnchor rotationAnchor = null;
    double angle = 0.0;
    
    boolean ticksOverlap = (lastTick != null) && (lastX == (float)valueToJava2D(currentTickValue, 
                                                     new Rectangle2D.Double(), edge)) 
                            && (currentTickValue != cycleBound);
    
    if (isVerticalTickLabels()) {
        angle = edge == RectangleEdge.TOP ? Math.PI / 2.0 : -Math.PI / 2.0;
        anchor = calculateVerticalAnchor(edge, ticksOverlap);
        rotationAnchor = anchor;
    } else {
        anchor = calculateHorizontalAnchor(edge, ticksOverlap);
        rotationAnchor = anchor;
    }
    
    return new TextAnchorInfo(anchor, rotationAnchor, angle);
}

private TextAnchor calculateVerticalAnchor(RectangleEdge edge, boolean ticksOverlap) {
    if (ticksOverlap) {
        return isInverted() ? TextAnchor.TOP_RIGHT : TextAnchor.BOTTOM_RIGHT;
    }
    return TextAnchor.CENTER_RIGHT;
}

private TextAnchor calculateHorizontalAnchor(RectangleEdge edge, boolean ticksOverlap) {
    if (edge == RectangleEdge.TOP) {
        if (ticksOverlap) {
            return isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
        }
        return TextAnchor.BOTTOM_CENTER;
    } else {
        if (ticksOverlap) {
            return isInverted() ? TextAnchor.TOP_LEFT : TextAnchor.TOP_RIGHT;
        }
        return TextAnchor.TOP_CENTER;
    }
}

private CycleBoundTick createCycleBoundTick(TickCalculationContext context, 
                                          TextAnchorInfo anchorInfo, double xx, String tickLabel) {
    return new CycleBoundTick(
        this.boundMappedToLastCycle,
        new Double(context.currentTickValue), 
        tickLabel, 
        anchorInfo.anchor,
        anchorInfo.rotationAnchor, 
        anchorInfo.angle
    );
}

private void handleSpecialTicks(List result, TickCalculationContext context, 
                              CycleBoundTick tick, double currentTickValue) {
    if (currentTickValue == context.cycleBound) {
        this.internalMarkerCycleBoundTick = tick;
    }
    result.add(tick);
}

private void updateLastTickInfo(CycleBoundTick currentTick, float currentX, 
                              CycleBoundTick lastTick, float lastX) {
    boolean ticksOverlap = (lastTick != null) && (lastX == currentX);
    
    if (ticksOverlap) {
        this.internalMarkerWhenTicksOverlap = true;
    }
}

private void handleCycleTransition(TickCalculationContext context) {
    context.currentTickValue = calculateLowestVisibleTickValue();
    context.upperValue = context.cycleBound;
    context.cycled = true;
    this.boundMappedToLastCycle = true;
}

private void restoreBoundMapping(TickCalculationContext context) {
    this.boundMappedToLastCycle = context.originalBoundMapping;
}

private static class TickCalculationContext {
    final double unit;
    final double cycleBound;
    final double upperValue;
    final boolean originalBoundMapping;
    double currentTickValue;
    boolean cycled = false;
    
    TickCalculationContext(double unit, double cycleBound, double upperValue, boolean originalBoundMapping) {
        this.unit = unit;
        this.cycleBound = cycleBound;
        this.upperValue = upperValue;
        this.originalBoundMapping = originalBoundMapping;
    }
}

private static class TextAnchorInfo {
    final TextAnchor anchor;
    final TextAnchor rotationAnchor;
    final double angle;
    
    TextAnchorInfo(TextAnchor anchor, TextAnchor rotationAnchor, double angle) {
        this.anchor = anchor;
        this.rotationAnchor = rotationAnchor;
        this.angle = angle;
    }
}