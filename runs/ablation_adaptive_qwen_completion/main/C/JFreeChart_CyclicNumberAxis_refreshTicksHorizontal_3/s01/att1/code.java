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
    
    if (context.upperValue == context.cycleBound) {
        handleBoundaryCase(context);
    }
    
    processTicks(result, dataArea, edge, context);
    
    restoreBoundMapping(context);
    return result;
}

private void prepareGraphicsContext(Graphics2D g2) {
    g2.setFont(getTickLabelFont());
}

private TickCalculationContext createTickCalculationContext() {
    TickCalculationContext context = new TickCalculationContext();
    context.unit = getTickUnit().getSize();
    context.cycleBound = getCycleBound();
    context.currentTickValue = Math.ceil(context.cycleBound / context.unit) * context.unit;
    context.upperValue = getRange().getUpperBound();
    context.originalBoundMapping = this.boundMappedToLastCycle;
    this.boundMappedToLastCycle = false;
    return context;
}

private void handleBoundaryCase(TickCalculationContext context) {
    context.currentTickValue = calculateLowestVisibleTickValue();
    context.cycled = true;
    this.boundMappedToLastCycle = true;
}

private void processTicks(List result, Rectangle2D dataArea, 
                         RectangleEdge edge, TickCalculationContext context) {
    CycleBoundTick lastTick = null;
    float lastX = 0.0f;
    
    while (context.currentTickValue <= context.upperValue) {
        boolean cycleNow = shouldCycleNow(context);
        
        TickInfo tickInfo = createTickInfo(context.currentTickValue, dataArea, edge);
        
        if (ticksOverlap(lastTick, tickInfo.x, context.currentTickValue, context.cycleBound)) {
            handleOverlappingTicks(result, lastTick, tickInfo, edge);
        }
        
        CycleBoundTick tick = createCycleBoundTick(context, tickInfo);
        updateInternalMarkers(context, tick, context.currentTickValue, context.cycleBound);
        result.add(tick);
        
        lastTick = tick;
        lastX = tickInfo.x;
        
        context.currentTickValue += context.unit;
        
        if (cycleNow) {
            handleCycleTransition(context);
        }
    }
}

private boolean shouldCycleNow(TickCalculationContext context) {
    return (context.currentTickValue + context.unit > context.upperValue) && !context.cycled;
}

private TickInfo createTickInfo(double currentValue, Rectangle2D dataArea, RectangleEdge edge) {
    TickInfo info = new TickInfo();
    info.xx = valueToJava2D(currentValue, dataArea, edge);
    info.tickLabel = formatTickLabel(currentValue);
    info.x = (float) info.xx;
    setupTextAnchors(info, edge);
    return info;
}

private String formatTickLabel(double value) {
    NumberFormat formatter = getNumberFormatOverride();
    if (formatter != null) {
        return formatter.format(value);
    } else {
        return getTickUnit().valueToString(value);
    }
}

private void setupTextAnchors(TickInfo info, RectangleEdge edge) {
    if (isVerticalTickLabels()) {
        info.angle = (edge == RectangleEdge.TOP) ? Math.PI / 2.0 : -Math.PI / 2.0;
        info.anchor = TextAnchor.CENTER_RIGHT;
        info.rotationAnchor = info.anchor;
    } else {
        if (edge == RectangleEdge.TOP) {
            info.anchor = TextAnchor.BOTTOM_CENTER;
        } else {
            info.anchor = TextAnchor.TOP_CENTER;
        }
        info.rotationAnchor = info.anchor;
    }
}

private boolean ticksOverlap(CycleBoundTick lastTick, float x, 
                           double currentValue, double cycleBound) {
    return (lastTick != null) && (x == x) && (currentValue != cycleBound);
}

private void handleOverlappingTicks(List result, CycleBoundTick lastTick, 
                                  TickInfo tickInfo, RectangleEdge edge) {
    TextAnchor modifiedAnchor = calculateModifiedAnchorForOverlap(edge);
    TextAnchor originalAnchor = calculateOriginalAnchorForOverlap(edge);
    
    result.remove(result.size() - 1);
    result.add(new CycleBoundTick(
        this.boundMappedToLastCycle, lastTick.getNumber(),
        lastTick.getText(), modifiedAnchor, modifiedAnchor,
        lastTick.getAngle())
    );
    
    this.internalMarkerWhenTicksOverlap = true;
    tickInfo.anchor = originalAnchor;
    tickInfo.rotationAnchor = originalAnchor;
}

private TextAnchor calculateModifiedAnchorForOverlap(RectangleEdge edge) {
    if (isVerticalTickLabels()) {
        return isInverted() ? TextAnchor.TOP_RIGHT : TextAnchor.BOTTOM_RIGHT;
    } else {
        if (edge == RectangleEdge.TOP) {
            return isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
        } else {
            return isInverted() ? TextAnchor.TOP_LEFT : TextAnchor.TOP_RIGHT;
        }
    }
}

private TextAnchor calculateOriginalAnchorForOverlap(RectangleEdge edge) {
    if (isVerticalTickLabels()) {
        return isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
    } else {
        if (edge == RectangleEdge.TOP) {
            return isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
        } else {
            return isInverted() ? TextAnchor.TOP_RIGHT : TextAnchor.TOP_LEFT;
        }
    }
}

private CycleBoundTick createCycleBoundTick(TickCalculationContext context, TickInfo tickInfo) {
    return new CycleBoundTick(
        this.boundMappedToLastCycle,
        new Double(context.currentTickValue), 
        tickInfo.tickLabel, 
        tickInfo.anchor,
        tickInfo.rotationAnchor, 
        tickInfo.angle
    );
}

private void updateInternalMarkers(TickCalculationContext context, CycleBoundTick tick, 
                                 double currentValue, double cycleBound) {
    if (currentValue == cycleBound) {
        this.internalMarkerCycleBoundTick = tick;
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

// Helper classes for encapsulating state
private static class TickCalculationContext {
    double unit;
    double cycleBound;
    double currentTickValue;
    double upperValue;
    boolean cycled = false;
    boolean originalBoundMapping;
}

private static class TickInfo {
    double xx;
    String tickLabel;
    float x;
    TextAnchor anchor;
    TextAnchor rotationAnchor;
    double angle;
}