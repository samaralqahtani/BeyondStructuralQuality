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
        handleCycleIfNeeded(context);

        double yy = valueToJava2D(context.currentTickValue, dataArea, edge);
        String tickLabel = formatTickValue(context.currentTickValue);

        TickProperties properties = createTickProperties(edge, yy, lastTick, lastY, 
                                                         context.currentTickValue, context.cycleBound);
        
        CycleBoundTick tick = new CycleBoundTick(
            this.boundMappedToLastCycle, 
            new Double(context.currentTickValue),
            tickLabel, 
            properties.anchor, 
            properties.rotationAnchor, 
            properties.angle
        );

        handleSpecialTickCases(result, context, tick, lastTick, lastY, yy);
        
        result.add(tick);
        lastTick = tick;
        lastY = (float) yy;
        
        context.currentTickValue += context.unit;

        if (context.cyclenow) {
            context.currentTickValue = calculateLowestVisibleTickValue();
            context.upperValue = context.cycleBound;
            context.cycled = true;
            this.boundMappedToLastCycle = false;
        }
    }
}

private void handleCycleIfNeeded(TickCalculationContext context) {
    context.cyclenow = false;
    if ((context.currentTickValue + context.unit > context.upperValue) && !context.cycled) {
        context.cyclenow = true;
    }
}

private String formatTickValue(double value) {
    NumberFormat formatter = getNumberFormatOverride();
    if (formatter != null) {
        return formatter.format(value);
    } else {
        return getTickUnit().valueToString(value);
    }
}

private TickProperties createTickProperties(RectangleEdge edge, double yy, 
                                           NumberTick lastTick, float lastY,
                                           double currentTickValue, double cycleBound) {
    TickProperties props = new TickProperties();
    
    if (isVerticalTickLabels()) {
        createVerticalTickProperties(props, edge, lastTick, lastY, currentTickValue, cycleBound, yy);
    } else {
        createHorizontalTickProperties(props, edge, lastTick, lastY, currentTickValue, cycleBound);
    }
    
    return props;
}

private void createVerticalTickProperties(TickProperties props, RectangleEdge edge,
                                         NumberTick lastTick, float lastY,
                                         double currentTickValue, double cycleBound, double yy) {
    if (edge == RectangleEdge.LEFT) {
        props.anchor = TextAnchor.BOTTOM_CENTER;
        handleOverlappingTicks(props, lastTick, lastY, currentTickValue, cycleBound, true);
        props.angle = -Math.PI / 2.0;
    } else {
        props.anchor = TextAnchor.BOTTOM_CENTER;
        handleOverlappingTicks(props, lastTick, lastY, currentTickValue, cycleBound, false);
        props.angle = Math.PI / 2.0;
    }
    props.rotationAnchor = props.anchor;
}

private void createHorizontalTickProperties(TickProperties props, RectangleEdge edge,
                                           NumberTick lastTick, float lastY,
                                           double currentTickValue, double cycleBound) {
    if (edge == RectangleEdge.LEFT) {
        props.anchor = TextAnchor.CENTER_RIGHT;
        handleOverlappingTicks(props, lastTick, lastY, currentTickValue, cycleBound, true);
    } else {
        props.anchor = TextAnchor.CENTER_LEFT;
        handleOverlappingTicks(props, lastTick, lastY, currentTickValue, cycleBound, false);
    }
    props.rotationAnchor = props.anchor;
}

private void handleOverlappingTicks(TickProperties props, NumberTick lastTick, float lastY,
                                   double currentTickValue, double cycleBound, boolean isLeftEdge) {
    if ((lastTick != null) && (lastY == (float)valueToJava2D(currentTickValue, null, null))
            && (currentTickValue != cycleBound)) {
        props.anchor = isInverted() 
            ? (isLeftEdge ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT)
            : (isLeftEdge ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT);
    }
}

private void handleSpecialTickCases(List result, TickCalculationContext context, 
                                   CycleBoundTick tick, NumberTick lastTick, 
                                   float lastY, double yy) {
    if (context.currentTickValue == context.cycleBound) {
        this.internalMarkerCycleBoundTick = tick;
    }
    
    handleOverlappingTickRemoval(result, context, tick, lastTick, lastY, yy);
}

private void handleOverlappingTickRemoval(List result, TickCalculationContext context,
                                         CycleBoundTick tick, NumberTick lastTick, 
                                         float lastY, double yy) {
    float y = (float) yy;
    if ((lastTick != null) && (lastY == y) && (context.currentTickValue != context.cycleBound)) {
        TextAnchor anchor = determineOverlapAnchor(context.currentTickValue, context.cycleBound);
        result.remove(result.size() - 1);
        result.add(new CycleBoundTick(
            this.boundMappedToLastCycle, lastTick.getNumber(),
            lastTick.getText(), anchor, anchor, lastTick.getAngle())
        );
        this.internalMarkerWhenTicksOverlap = true;
    }
}

private TextAnchor determineOverlapAnchor(double currentTickValue, double cycleBound) {
    return isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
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
    boolean cyclenow = false;
    boolean boundMapping;
}

private static class TickProperties {
    TextAnchor anchor;
    TextAnchor rotationAnchor;
    double angle;
}