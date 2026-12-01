protected List refreshTicksHorizontal(Graphics2D g2,
                                      Rectangle2D dataArea,
                                      RectangleEdge edge)
{
    List result = new java.util.ArrayList();
    
    prepareGraphicsContext(g2);
    
    if (isAutoTickUnitSelection()) {
        selectAutoTickUnit(g2, dataArea, edge);
    }
    
    TickCalculationContext context = initializeTickCalculation();
    
    handleBoundaryCase(context);
    
    processTicks(g2, dataArea, edge, result, context);
    
    restoreBoundaryMapping(context);
    
    return result;
}

private void prepareGraphicsContext(Graphics2D g2) {
    g2.setFont(getTickLabelFont());
}

private TickCalculationContext initializeTickCalculation() {
    TickCalculationContext context = new TickCalculationContext();
    context.unit = getTickUnit().getSize();
    context.cycleBound = getCycleBound();
    context.currentTickValue = Math.ceil(context.cycleBound / context.unit) * context.unit;
    context.upperValue = getRange().getUpperBound();
    context.boundMapping = this.boundMappedToLastCycle;
    this.boundMappedToLastCycle = false;
    return context;
}

private void handleBoundaryCase(TickCalculationContext context) {
    if (context.upperValue == context.cycleBound) {
        context.currentTickValue = calculateLowestVisibleTickValue();
        context.cycled = true;
        this.boundMappedToLastCycle = true;
    }
}

private void processTicks(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge, 
                         List result, TickCalculationContext context) {
    CycleBoundTick lastTick = null;
    float lastX = 0.0f;
    
    while (context.currentTickValue <= context.upperValue) {
        boolean cyclenow = shouldCycleNow(context);
        
        double xx = valueToJava2D(context.currentTickValue, dataArea, edge);
        String tickLabel = formatTickLabel(context.currentTickValue);
        float x = (float) xx;
        
        TextAnchorInfo anchorInfo = calculateTextAnchors(edge, lastTick, lastX, x, context.currentTickValue, context.cycleBound);
        
        if (anchorInfo.tickRemoved) {
            result.remove(result.size() - 1);
            result.add(createCycleBoundTick(context, lastTick, anchorInfo.firstAnchor));
            this.internalMarkerWhenTicksOverlap = true;
        }
        
        CycleBoundTick tick = createCycleBoundTick(context, context.currentTickValue, tickLabel, anchorInfo.mainAnchor);
        
        if (context.currentTickValue == context.cycleBound) {
            this.internalMarkerCycleBoundTick = tick;
        }
        
        result.add(tick);
        lastTick = tick;
        lastX = x;
        
        context.currentTickValue += context.unit;
        
        if (cyclenow) {
            handleCycleTransition(context);
        }
    }
}

private boolean shouldCycleNow(TickCalculationContext context) {
    boolean cyclenow = false;
    if ((context.currentTickValue + context.unit > context.upperValue) && !context.cycled) {
        cyclenow = true;
    }
    return cyclenow;
}

private String formatTickLabel(double currentValue) {
    NumberFormat formatter = getNumberFormatOverride();
    if (formatter != null) {
        return formatter.format(currentValue);
    } else {
        return getTickUnit().valueToString(currentValue);
    }
}

private TextAnchorInfo calculateTextAnchors(RectangleEdge edge, CycleBoundTick lastTick, 
                                           float lastX, float x, double currentValue, double cycleBound) {
    TextAnchorInfo info = new TextAnchorInfo();
    
    if (isVerticalTickLabels()) {
        info.mainAnchor = calculateVerticalAnchors(edge, lastTick, lastX, x, currentValue, cycleBound, info);
    } else {
        info.mainAnchor = calculateHorizontalAnchors(edge, lastTick, lastX, x, currentValue, cycleBound, info);
    }
    
    return info;
}

private TextAnchor calculateVerticalAnchors(RectangleEdge edge, CycleBoundTick lastTick, 
                                            float lastX, float x, double currentValue, double cycleBound, 
                                            TextAnchorInfo info) {
    TextAnchor anchor;
    
    if (edge == RectangleEdge.TOP) {
        info.angle = Math.PI / 2.0;
    } else {
        info.angle = -Math.PI / 2.0;
    }
    anchor = TextAnchor.CENTER_RIGHT;
    
    checkAndHandleOverlap(info, lastTick, lastX, x, currentValue, cycleBound, anchor, 
                          TextAnchor.TOP_RIGHT, TextAnchor.BOTTOM_RIGHT, 
                          TextAnchor.BOTTOM_RIGHT, TextAnchor.TOP_RIGHT);
    
    info.rotationAnchor = anchor;
    return anchor;
}

private TextAnchor calculateHorizontalAnchors(RectangleEdge edge, CycleBoundTick lastTick, 
                                             float lastX, float x, double currentValue, double cycleBound, 
                                             TextAnchorInfo info) {
    TextAnchor anchor;
    
    if (edge == RectangleEdge.TOP) {
        anchor = TextAnchor.BOTTOM_CENTER;
        checkAndHandleOverlap(info, lastTick, lastX, x, currentValue, cycleBound, anchor, 
                              TextAnchor.BOTTOM_LEFT, TextAnchor.BOTTOM_RIGHT, 
                              TextAnchor.BOTTOM_RIGHT, TextAnchor.BOTTOM_LEFT);
    } else {
        anchor = TextAnchor.TOP_CENTER;
        checkAndHandleOverlap(info, lastTick, lastX, x, currentValue, cycleBound, anchor, 
                              TextAnchor.TOP_LEFT, TextAnchor.TOP_RIGHT, 
                              TextAnchor.TOP_RIGHT, TextAnchor.TOP_LEFT);
    }
    
    info.rotationAnchor = anchor;
    return anchor;
}

private void checkAndHandleOverlap(TextAnchorInfo info, CycleBoundTick lastTick, 
                                  float lastX, float x, double currentValue, double cycleBound, 
                                  TextAnchor defaultAnchor, TextAnchor firstOverlapAnchor, 
                                  TextAnchor secondOverlapAnchor, TextAnchor thirdOverlapAnchor, 
                                  TextAnchor fourthOverlapAnchor) {
    if ((lastTick != null) && (lastX == x) && (currentValue != cycleBound)) {
        info.tickRemoved = true;
        info.firstAnchor = isInverted() ? firstOverlapAnchor : secondOverlapAnchor;
        info.mainAnchor = isInverted() ? thirdOverlapAnchor : fourthOverlapAnchor;
    } else {
        info.mainAnchor = defaultAnchor;
    }
}

private CycleBoundTick createCycleBoundTick(TickCalculationContext context, double currentValue, 
                                           String label, TextAnchor anchor) {
    return new CycleBoundTick(
        this.boundMappedToLastCycle,
        new Double(currentValue), label, anchor,
        anchor, context.angle
    );
}

private CycleBoundTick createCycleBoundTick(TickCalculationContext context, CycleBoundTick lastTick, 
                                           TextAnchor anchor) {
    return new CycleBoundTick(
        this.boundMappedToLastCycle, lastTick.getNumber(),
        lastTick.getText(), anchor, anchor,
        lastTick.getAngle()
    );
}

private void handleCycleTransition(TickCalculationContext context) {
    context.currentTickValue = calculateLowestVisibleTickValue();
    context.upperValue = context.cycleBound;
    context.cycled = true;
    this.boundMappedToLastCycle = true;
}

private void restoreBoundaryMapping(TickCalculationContext context) {
    this.boundMappedToLastCycle = context.boundMapping;
}

private static class TickCalculationContext {
    double unit;
    double cycleBound;
    double currentTickValue;
    double upperValue;
    boolean cycled = false;
    boolean boundMapping;
    double angle = 0.0;
}

private static class TextAnchorInfo {
    TextAnchor mainAnchor;
    TextAnchor firstAnchor;
    TextAnchor rotationAnchor;
    double angle;
    boolean tickRemoved = false;
}