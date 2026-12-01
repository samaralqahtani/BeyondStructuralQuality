protected List refreshTicksHorizontal(Graphics2D g2,
                                      Rectangle2D dataArea,
                                      RectangleEdge edge)
{
    List result = new java.util.ArrayList();
    
    prepareGraphicsContext(g2);
    
    if (isAutoTickUnitSelection()) {
        selectAutoTickUnit(g2, dataArea, edge);
    }
    
    TickGenerationContext context = createTickGenerationContext();
    double upperValue = getRange().getUpperBound();
    
    boolean cycled = initializeCycleBounds(context, upperValue);
    boolean boundMapping = this.boundMappedToLastCycle;
    
    CycleBoundTick lastTick = null;
    float lastX = 0.0f;
    
    while (context.currentTickValue <= upperValue) {
        boolean cycleNow = shouldCycleNow(context, upperValue, cycled);
        
        TickInfo tickInfo = createTickInfo(context, dataArea, edge, lastTick, lastX);
        
        if (tickInfo.tickOverlap) {
            handleOverlappingTicks(result, tickInfo, lastTick);
        }
        
        CycleBoundTick tick = createCycleBoundTick(context, tickInfo);
        updateInternalMarkers(context, tick);
        result.add(tick);
        
        lastTick = tick;
        lastX = tickInfo.x;
        
        context.currentTickValue += context.unit;
        
        if (cycleNow) {
            updateCycleForNextIteration(context);
            cycled = true;
            upperValue = context.cycleBound;
        }
    }
    
    this.boundMappedToLastCycle = boundMapping;
    return result;
}

private void prepareGraphicsContext(Graphics2D g2) {
    g2.setFont(getTickLabelFont());
}

private TickGenerationContext createTickGenerationContext() {
    TickGenerationContext context = new TickGenerationContext();
    context.unit = getTickUnit().getSize();
    context.cycleBound = getCycleBound();
    context.currentTickValue = Math.ceil(context.cycleBound / context.unit) * context.unit;
    return context;
}

private boolean initializeCycleBounds(TickGenerationContext context, double upperValue) {
    boolean cycled = false;
    this.boundMappedToLastCycle = false;
    
    if (upperValue == context.cycleBound) {
        context.currentTickValue = calculateLowestVisibleTickValue();
        cycled = true;
        this.boundMappedToLastCycle = true;
    }
    return cycled;
}

private boolean shouldCycleNow(TickGenerationContext context, double upperValue, boolean cycled) {
    return (context.currentTickValue + context.unit > upperValue) && !cycled;
}

private TickInfo createTickInfo(TickGenerationContext context, Rectangle2D dataArea, 
                               RectangleEdge edge, CycleBoundTick lastTick, float lastX) {
    TickInfo info = new TickInfo();
    info.xx = valueToJava2D(context.currentTickValue, dataArea, edge);
    info.tickLabel = formatTickValue(context.currentTickValue);
    info.x = (float) info.xx;
    setupTextAnchors(info, edge, lastTick, lastX, context.currentTickValue);
    return info;
}

private String formatTickValue(double value) {
    NumberFormat formatter = getNumberFormatOverride();
    if (formatter != null) {
        return formatter.format(value);
    } else {
        return getTickUnit().valueToString(value);
    }
}

private void setupTextAnchors(TickInfo info, RectangleEdge edge, 
                            CycleBoundTick lastTick, float lastX, double currentValue) {
    boolean isVertical = isVerticalTickLabels();
    boolean hasOverlap = (lastTick != null) && (lastX == info.x) && (currentValue != getCycleBound());
    
    if (isVertical) {
        info.angle = (edge == RectangleEdge.TOP) ? Math.PI / 2.0 : -Math.PI / 2.0;
        info.anchor = TextAnchor.CENTER_RIGHT;
        if (hasOverlap) {
            info.anchor = isInverted() ? TextAnchor.TOP_RIGHT : TextAnchor.BOTTOM_RIGHT;
            info.rotationAnchor = info.anchor;
            info.tickOverlap = true;
            info.overlapAnchor = isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
        } else {
            info.rotationAnchor = info.anchor;
        }
    } else {
        if (edge == RectangleEdge.TOP) {
            info.anchor = TextAnchor.BOTTOM_CENTER;
            if (hasOverlap) {
                info.anchor = isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
                info.rotationAnchor = info.anchor;
                info.tickOverlap = true;
                info.overlapAnchor = isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
            } else {
                info.rotationAnchor = info.anchor;
            }
        } else {
            info.anchor = TextAnchor.TOP_CENTER;
            if (hasOverlap) {
                info.anchor = isInverted() ? TextAnchor.TOP_LEFT : TextAnchor.TOP_RIGHT;
                info.rotationAnchor = info.anchor;
                info.tickOverlap = true;
                info.overlapAnchor = isInverted() ? TextAnchor.TOP_RIGHT : TextAnchor.TOP_LEFT;
            } else {
                info.rotationAnchor = info.anchor;
            }
        }
    }
}

private CycleBoundTick createCycleBoundTick(TickGenerationContext context, TickInfo info) {
    return new CycleBoundTick(
        this.boundMappedToLastCycle,
        new Double(context.currentTickValue), 
        info.tickLabel, 
        info.anchor,
        info.rotationAnchor, 
        info.angle
    );
}

private void updateInternalMarkers(TickGenerationContext context, CycleBoundTick tick) {
    if (context.currentTickValue == context.cycleBound) {
        this.internalMarkerCycleBoundTick = tick;
    }
}

private void handleOverlappingTicks(List result, TickInfo info, CycleBoundTick lastTick) {
    result.remove(result.size() - 1);
    result.add(new CycleBoundTick(
        this.boundMappedToLastCycle, 
        lastTick.getNumber(),
        lastTick.getText(), 
        info.anchor, 
        info.anchor,
        lastTick.getAngle())
    );
    this.internalMarkerWhenTicksOverlap = true;
}

private void updateCycleForNextIteration(TickGenerationContext context) {
    context.currentTickValue = calculateLowestVisibleTickValue();
    this.boundMappedToLastCycle = true;
}

private static class TickGenerationContext {
    double unit;
    double cycleBound;
    double currentTickValue;
}

private static class TickInfo {
    double xx;
    String tickLabel;
    float x;
    TextAnchor anchor;
    TextAnchor rotationAnchor;
    double angle;
    boolean tickOverlap = false;
    TextAnchor overlapAnchor;
}