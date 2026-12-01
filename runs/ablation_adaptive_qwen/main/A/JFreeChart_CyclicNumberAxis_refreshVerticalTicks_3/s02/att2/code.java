protected List refreshVerticalTicks(Graphics2D g2,
                                    Rectangle2D dataArea,
                                    RectangleEdge edge) {

    List result = new java.util.ArrayList();
    result.clear();

    prepareTickRendering(g2, dataArea, edge);

    TickCalculationContext context = initializeTickCalculation();
    
    while (context.currentTickValue <= context.upperValue) {
        processTick(context, result, dataArea, edge);
        
        if (context.cyclenow) {
            handleCycle(context);
        }
        
        context.currentTickValue += context.unit;
    }
    
    this.boundMappedToLastCycle = context.boundMapping;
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

private void processTick(TickCalculationContext context, List result, 
                        Rectangle2D dataArea, RectangleEdge edge) {
    checkCycleNow(context);
    
    double yy = valueToJava2D(context.currentTickValue, dataArea, edge);
    String tickLabel = formatTickLabel(context.currentTickValue);
    
    float y = (float) yy;
    TickAnchors anchors = calculateAnchors(context, edge, result, y);
    
    CycleBoundTick tick = createTick(context, tickLabel, anchors, y);
    result.add(tick);
    
    updateContextForNextTick(context, tick, y);
}

private void checkCycleNow(TickCalculationContext context) {
    context.cyclenow = false;
    if ((context.currentTickValue + context.unit > context.upperValue) && !context.cycled) {
        context.cyclenow = true;
    }
}

private String formatTickLabel(double currentValue) {
    NumberFormat formatter = getNumberFormatOverride();
    if (formatter != null) {
        return formatter.format(currentValue);
    } else {
        return getTickUnit().valueToString(currentValue);
    }
}

private TickAnchors calculateAnchors(TickCalculationContext context, RectangleEdge edge, 
                                   List result, float y) {
    TickAnchors anchors = new TickAnchors();
    CycleBoundTick lastTick = context.lastTick;
    float lastY = context.lastY;
    
    if (isVerticalTickLabels()) {
        calculateVerticalAnchors(anchors, context, edge, result, lastTick, lastY, y);
    } else {
        calculateHorizontalAnchors(anchors, context, edge, result, lastTick, lastY, y);
    }
    
    return anchors;
}

private void calculateVerticalAnchors(TickAnchors anchors, TickCalculationContext context,
                                     RectangleEdge edge, List result, 
                                     CycleBoundTick lastTick, float lastY, float y) {
    if (edge == RectangleEdge.LEFT) {
        anchors.anchor = TextAnchor.BOTTOM_CENTER;
        handleOverlappingTicks(anchors, context, edge, result, lastTick, lastY, y);
        anchors.rotationAnchor = anchors.anchor;
        anchors.angle = -Math.PI / 2.0;
    } else {
        anchors.anchor = TextAnchor.BOTTOM_CENTER;
        handleOverlappingTicks(anchors, context, edge, result, lastTick, lastY, y);
        anchors.rotationAnchor = anchors.anchor;
        anchors.angle = Math.PI / 2.0;
    }
}

private void calculateHorizontalAnchors(TickAnchors anchors, TickCalculationContext context,
                                        RectangleEdge edge, List result,
                                        CycleBoundTick lastTick, float lastY, float y) {
    if (edge == RectangleEdge.LEFT) {
        anchors.anchor = TextAnchor.CENTER_RIGHT;
        handleOverlappingTicks(anchors, context, edge, result, lastTick, lastY, y);
        anchors.rotationAnchor = anchors.anchor;
    } else {
        anchors.anchor = TextAnchor.CENTER_LEFT;
        handleOverlappingTicks(anchors, context, edge, result, lastTick, lastY, y);
        anchors.rotationAnchor = anchors.anchor;
    }
}

private void handleOverlappingTicks(TickAnchors anchors, TickCalculationContext context,
                                   RectangleEdge edge, List result,
                                   CycleBoundTick lastTick, float lastY, float y) {
    if ((lastTick != null) && (lastY == y) && (context.currentTickValue != context.cycleBound)) {
        adjustForOverlap(anchors, context, edge, result, lastTick);
    }
}

private void adjustForOverlap(TickAnchors anchors, TickCalculationContext context,
                             RectangleEdge edge, List result, CycleBoundTick lastTick) {
    if (edge == RectangleEdge.LEFT) {
        anchors.anchor = isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
    } else {
        anchors.anchor = isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
    }
    
    result.remove(result.size() - 1);
    result.add(new CycleBoundTick(
        this.boundMappedToLastCycle, lastTick.getNumber(),
        lastTick.getText(), anchors.anchor, anchors.anchor,
        lastTick.getAngle())
    );
    
    this.internalMarkerWhenTicksOverlap = true;
    
    if (edge == RectangleEdge.LEFT) {
        anchors.anchor = isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
    } else {
        anchors.anchor = isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
    }
}

private CycleBoundTick createTick(TickCalculationContext context, String tickLabel, 
                                  TickAnchors anchors, float y) {
    CycleBoundTick tick = new CycleBoundTick(
        this.boundMappedToLastCycle, new Double(context.currentTickValue),
        tickLabel, anchors.anchor, anchors.rotationAnchor, anchors.angle
    );
    
    if (context.currentTickValue == context.cycleBound) {
        this.internalMarkerCycleBoundTick = tick;
    }
    
    return tick;
}

private void updateContextForNextTick(TickCalculationContext context, 
                                     CycleBoundTick tick, float y) {
    context.lastTick = tick;
    context.lastY = y;
    
    if (context.currentTickValue == context.cycleBound) {
        this.internalMarkerCycleBoundTick = tick;
    }
}

private void handleCycle(TickCalculationContext context) {
    context.currentTickValue = calculateLowestVisibleTickValue();
    context.upperValue = context.cycleBound;
    context.cycled = true;
    this.boundMappedToLastCycle = false;
}

private static class TickCalculationContext {
    double unit;
    double cycleBound;
    double currentTickValue;
    double upperValue;
    boolean cycled = false;
    boolean cyclenow = false;
    boolean boundMapping;
    CycleBoundTick lastTick = null;
    float lastY = 0.0f;
}

private static class TickAnchors {
    TextAnchor anchor;
    TextAnchor rotationAnchor;
    double angle = 0.0;
}