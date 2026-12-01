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
    
    processTicks(g2, dataArea, edge, unit, cycleBound, upperValue, context, result);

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
    context.boundMappedToLastCycle = this.boundMappedToLastCycle;
    this.boundMappedToLastCycle = true;
    
    if (upperValue == cycleBound) {
        context.currentTickValue = calculateLowestVisibleTickValue();
        context.cycled = true;
        this.boundMappedToLastCycle = true;
    }
    
    context.originalBoundMapping = context.boundMappedToLastCycle;
    return context;
}

private void processTicks(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge, 
                         double unit, double cycleBound, double upperValue, 
                         TickCalculationContext context, List result) {
    
    NumberTick lastTick = null;
    float lastY = 0.0f;

    while (context.currentTickValue <= upperValue) {
        boolean cycleNow = shouldCycleNow(context.currentTickValue, unit, upperValue, context.cycled);
        
        double yy = valueToJava2D(context.currentTickValue, dataArea, edge);
        String tickLabel = formatTickLabel(context.currentTickValue);
        
        TickProperties tickProps = createTickProperties(edge, yy, lastTick, lastY, cycleBound, context.currentTickValue, result);
        
        CycleBoundTick tick = new CycleBoundTick(
            this.boundMappedToLastCycle, 
            new Double(context.currentTickValue),
            tickLabel, 
            tickProps.anchor, 
            tickProps.rotationAnchor, 
            tickProps.angle
        );
        
        if (context.currentTickValue == cycleBound) {
            this.internalMarkerCycleBoundTick = tick;
        }
        
        result.add(tick);
        lastTick = tick;
        lastY = (float) yy;

        context.currentTickValue += unit;

        if (cycleNow) {
            handleCycleTransition(context, cycleBound);
        }
    }
}

private boolean shouldCycleNow(double currentTickValue, double unit, double upperValue, boolean cycled) {
    return (currentTickValue + unit > upperValue) && !cycled;
}

private String formatTickLabel(double value) {
    NumberFormat formatter = getNumberFormatOverride();
    if (formatter != null) {
        return formatter.format(value);
    } else {
        return getTickUnit().valueToString(value);
    }
}

private TickProperties createTickProperties(RectangleEdge edge, double yy, 
                                          NumberTick lastTick, float lastY, 
                                          double cycleBound, double currentValue, List result) {
    
    TickProperties props = new TickProperties();
    
    if (isVerticalTickLabels()) {
        setupVerticalTickProperties(props, edge, lastTick, lastY, currentValue, cycleBound, result);
    } else {
        setupHorizontalTickProperties(props, edge, lastTick, lastY, currentValue, cycleBound, result);
    }
    
    return props;
}

private void setupVerticalTickProperties(TickProperties props, RectangleEdge edge,
                                       NumberTick lastTick, float lastY, 
                                       double currentValue, double cycleBound, List result) {
    
    if (edge == RectangleEdge.LEFT) {
        props.anchor = TextAnchor.BOTTOM_CENTER;
        handleOverlappingTicks(props, lastTick, lastY, currentValue, cycleBound, result, true);
        props.angle = -Math.PI / 2.0;
    } else {
        props.anchor = TextAnchor.BOTTOM_CENTER;
        handleOverlappingTicks(props, lastTick, lastY, currentValue, cycleBound, result, false);
        props.angle = Math.PI / 2.0;
    }
    props.rotationAnchor = props.anchor;
}

private void setupHorizontalTickProperties(TickProperties props, RectangleEdge edge,
                                         NumberTick lastTick, float lastY,
                                         double currentValue, double cycleBound, List result) {
    
    if (edge == RectangleEdge.LEFT) {
        props.anchor = TextAnchor.CENTER_RIGHT;
        handleOverlappingTicks(props, lastTick, lastY, currentValue, cycleBound, result, true);
    } else {
        props.anchor = TextAnchor.CENTER_LEFT;
        handleOverlappingTicks(props, lastTick, lastY, currentValue, cycleBound, result, false);
    }
    props.rotationAnchor = props.anchor;
}

private void handleOverlappingTicks(TickProperties props, NumberTick lastTick, float lastY,
                                  double currentValue, double cycleBound, List result, boolean isLeftEdge) {
    
    if ((lastTick != null) && (lastY == (float)valueToJava2D(currentValue, null, null)) 
        && (currentValue != cycleBound)) {
        
        props.anchor = determineOverlapAnchor(isLeftEdge);
        result.remove(result.size() - 1);
        result.add(new CycleBoundTick(
            this.boundMappedToLastCycle, lastTick.getNumber(),
            lastTick.getText(), props.anchor, props.anchor,
            lastTick.getAngle())
        );
        this.internalMarkerWhenTicksOverlap = true;
        props.anchor = determineSecondOverlapAnchor(isLeftEdge);
    }
}

private TextAnchor determineOverlapAnchor(boolean isLeftEdge) {
    return isInverted() ? 
        (isLeftEdge ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT) :
        (isLeftEdge ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT);
}

private TextAnchor determineSecondOverlapAnchor(boolean isLeftEdge) {
    return isInverted() ? 
        (isLeftEdge ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT) :
        (isLeftEdge ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT);
}

private void handleCycleTransition(TickCalculationContext context, double cycleBound) {
    context.currentTickValue = calculateLowestVisibleTickValue();
    context.upperValue = cycleBound;
    context.cycled = true;
    this.boundMappedToLastCycle = false;
}

// Helper classes to encapsulate related data
private static class TickCalculationContext {
    double currentTickValue;
    double upperValue;
    boolean cycled = false;
    boolean boundMappedToLastCycle;
    boolean originalBoundMapping;
}

private static class TickProperties {
    TextAnchor anchor;
    TextAnchor rotationAnchor;
    double angle;
}