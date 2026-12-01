protected List refreshVerticalTicks(Graphics2D g2,
                                    Rectangle2D dataArea,
                                    RectangleEdge edge) {

    List result = new java.util.ArrayList();
    result.clear();

    prepareTickRendering(g2, dataArea, edge);
    
    double unit = getTickUnit().getSize();
    double cycleBound = getCycleBound();
    double upperValue = getRange().getUpperBound();
    
    TickCalculationContext context = initializeTickContext(cycleBound, upperValue);
    
    processTicks(g2, dataArea, edge, unit, cycleBound, upperValue, result, context);
    
    this.boundMappedToLastCycle = context.originalBoundMapping;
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
    context.cycled = false;
    context.originalBoundMapping = this.boundMappedToLastCycle;
    this.boundMappedToLastCycle = true;
    
    if (upperValue == cycleBound) {
        context.currentTickValue = calculateLowestVisibleTickValue();
        context.cycled = true;
        this.boundMappedToLastCycle = true;
    }
    
    return context;
}

private void processTicks(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge, 
                         double unit, double cycleBound, double upperValue, 
                         List result, TickCalculationContext context) {
    
    NumberTick lastTick = null;
    float lastY = 0.0f;

    while (context.currentTickValue <= upperValue) {
        boolean cyclenow = shouldCycle(context.currentTickValue, unit, upperValue, context.cycled);
        
        double yy = valueToJava2D(context.currentTickValue, dataArea, edge);
        String tickLabel = formatTickLabel(context.currentTickValue);
        
        TickRenderingInfo renderingInfo = createTickRenderingInfo(edge, yy, lastTick, lastY, 
                                                                 context.currentTickValue, cycleBound, result);
        
        CycleBoundTick tick = new CycleBoundTick(
            this.boundMappedToLastCycle, 
            new Double(context.currentTickValue),
            tickLabel, 
            renderingInfo.anchor, 
            renderingInfo.rotationAnchor, 
            renderingInfo.angle
        );
        
        handleCycleBoundTick(context.currentTickValue, cycleBound, tick);
        result.add(tick);
        
        lastTick = tick;
        lastY = (float) yy;
        
        updateContextForNextTick(context, unit, cycleBound, upperValue, cyclenow);
    }
}

private boolean shouldCycle(double currentTickValue, double unit, double upperValue, boolean cycled) {
    return (currentTickValue + unit > upperValue) && !cycled;
}

private String formatTickLabel(double currentTickValue) {
    NumberFormat formatter = getNumberFormatOverride();
    if (formatter != null) {
        return formatter.format(currentTickValue);
    } else {
        return getTickUnit().valueToString(currentTickValue);
    }
}

private TickRenderingInfo createTickRenderingInfo(RectangleEdge edge, double yy, 
                                                 NumberTick lastTick, float lastY,
                                                 double currentTickValue, double cycleBound, List result) {
    
    TickRenderingInfo info = new TickRenderingInfo();
    info.y = (float) yy;
    
    if (isVerticalTickLabels()) {
        setupVerticalTickAnchors(info, edge, lastTick, lastY, currentTickValue, cycleBound, result);
    } else {
        setupHorizontalTickAnchors(info, edge, lastTick, lastY, currentTickValue, cycleBound, result);
    }
    
    return info;
}

private void setupVerticalTickAnchors(TickRenderingInfo info, RectangleEdge edge,
                                     NumberTick lastTick, float lastY,
                                     double currentTickValue, double cycleBound, List result) {
    
    if (edge == RectangleEdge.LEFT) {
        info.anchor = TextAnchor.BOTTOM_CENTER;
        info.angle = -Math.PI / 2.0;
        handleOverlappingTicks(lastTick, lastY, currentTickValue, cycleBound, 
                              info, result, TextAnchor.BOTTOM_LEFT, TextAnchor.BOTTOM_RIGHT);
    } else {
        info.anchor = TextAnchor.BOTTOM_CENTER;
        info.angle = Math.PI / 2.0;
        handleOverlappingTicks(lastTick, lastY, currentTickValue, cycleBound, 
                              info, result, TextAnchor.BOTTOM_RIGHT, TextAnchor.BOTTOM_LEFT);
    }
    info.rotationAnchor = info.anchor;
}

private void setupHorizontalTickAnchors(TickRenderingInfo info, RectangleEdge edge,
                                       NumberTick lastTick, float lastY,
                                       double currentTickValue, double cycleBound, List result) {
    
    if (edge == RectangleEdge.LEFT) {
        info.anchor = TextAnchor.CENTER_RIGHT;
        info.angle = 0.0;
        handleOverlappingTicks(lastTick, lastY, currentTickValue, cycleBound, 
                              info, result, TextAnchor.BOTTOM_RIGHT, TextAnchor.TOP_RIGHT);
    } else {
        info.anchor = TextAnchor.CENTER_LEFT;
        info.angle = 0.0;
        handleOverlappingTicks(lastTick, lastY, currentTickValue, cycleBound, 
                              info, result, TextAnchor.BOTTOM_LEFT, TextAnchor.TOP_LEFT);
    }
    info.rotationAnchor = info.anchor;
}

private void handleOverlappingTicks(NumberTick lastTick, float lastY, 
                                   double currentTickValue, double cycleBound,
                                   TickRenderingInfo info, List result, 
                                   TextAnchor firstAnchor, TextAnchor secondAnchor) {
    
    if ((lastTick != null) && (lastY == info.y) && (currentTickValue != cycleBound)) {
        info.anchor = isInverted() ? firstAnchor : secondAnchor;
        result.remove(result.size() - 1);
        result.add(new CycleBoundTick(
            this.boundMappedToLastCycle, lastTick.getNumber(),
            lastTick.getText(), info.anchor, info.anchor,
            lastTick.getAngle())
        );
        this.internalMarkerWhenTicksOverlap = true;
        info.anchor = isInverted() ? secondAnchor : firstAnchor;
    }
}

private void handleCycleBoundTick(double currentTickValue, double cycleBound, CycleBoundTick tick) {
    if (currentTickValue == cycleBound) {
        this.internalMarkerCycleBoundTick = tick;
    }
}

private void updateContextForNextTick(TickCalculationContext context, double unit, 
                                     double cycleBound, double upperValue, boolean cyclenow) {
    
    context.currentTickValue += unit;
    
    if (cyclenow) {
        context.currentTickValue = calculateLowestVisibleTickValue();
        context.upperValue = cycleBound;
        context.cycled = true;
        this.boundMappedToLastCycle = false;
    }
}

// Helper classes to encapsulate related data
private static class TickCalculationContext {
    double currentTickValue;
    double upperValue;
    boolean cycled;
    boolean originalBoundMapping;
}

private static class TickRenderingInfo {
    float y;
    TextAnchor anchor;
    TextAnchor rotationAnchor;
    double angle;
}