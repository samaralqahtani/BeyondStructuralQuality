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
    
    this.boundMappedToLastCycle = context.boundMapping;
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
    context.boundMapping = this.boundMappedToLastCycle;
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
        
        double xx = valueToJava2D(context.currentTickValue, 
                                 getDataAreaFromContext(context), edge);
        String tickLabel = formatTickValue(context.currentTickValue);
        
        TickAnchors anchors = calculateAnchors(edge, context.isVerticalLabels());
        
        if (context.hasOverlappingTicks(lastTick, lastX, xx, context.currentTickValue, context.cycleBound)) {
            handleOverlappingTicks(result, lastTick, lastX, xx, context, anchors, edge);
        }

        CycleBoundTick tick = createTick(context, xx, tickLabel, anchors);
        updateResultWithTick(result, tick, context.currentTickValue, context.cycleBound);
        
        lastTick = tick;
        lastX = (float) xx;
        context.currentTickValue += context.unit;

        if (cycleNow) {
            handleCycleTransition(context);
        }
    }
}

private boolean shouldCycleNow(TickCalculationContext context) {
    return (context.currentTickValue + context.unit > context.upperValue) && !context.cycled;
}

private String formatTickValue(double value) {
    NumberFormat formatter = getNumberFormatOverride();
    if (formatter != null) {
        return formatter.format(value);
    } else {
        return getTickUnit().valueToString(value);
    }
}

private TickAnchors calculateAnchors(RectangleEdge edge, boolean isVertical) {
    TickAnchors anchors = new TickAnchors();
    
    if (isVertical) {
        anchors.angle = edge == RectangleEdge.TOP ? Math.PI / 2.0 : -Math.PI / 2.0;
        anchors.anchor = TextAnchor.CENTER_RIGHT;
        anchors.rotationAnchor = anchors.anchor;
    } else {
        if (edge == RectangleEdge.TOP) {
            anchors.anchor = TextAnchor.BOTTOM_CENTER;
        } else {
            anchors.anchor = TextAnchor.TOP_CENTER;
        }
        anchors.angle = 0.0;
        anchors.rotationAnchor = anchors.anchor;
    }
    
    return anchors;
}

private void handleOverlappingTicks(List result, CycleBoundTick lastTick, 
                                   float lastX, double currentX, 
                                   TickCalculationContext context, 
                                   TickAnchors anchors, RectangleEdge edge) {
    TextAnchor modifiedAnchor = calculateModifiedAnchorForOverlap(edge, context.isInverted());
    TextAnchor previousModifiedAnchor = calculatePreviousTickModifiedAnchor(edge, context.isInverted());
    
    result.remove(result.size() - 1);
    result.add(new CycleBoundTick(
        this.boundMappedToLastCycle, lastTick.getNumber(),
        lastTick.getText(), previousModifiedAnchor, previousModifiedAnchor,
        lastTick.getAngle())
    );
    
    this.internalMarkerWhenTicksOverlap = true;
    anchors.anchor = modifiedAnchor;
    anchors.rotationAnchor = modifiedAnchor;
}

private TextAnchor calculateModifiedAnchorForOverlap(RectangleEdge edge, boolean isInverted) {
    if (isVertical) {
        return isInverted ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
    } else {
        if (edge == RectangleEdge.TOP) {
            return isInverted ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
        } else {
            return isInverted ? TextAnchor.TOP_RIGHT : TextAnchor.TOP_LEFT;
        }
    }
}

private TextAnchor calculatePreviousTickModifiedAnchor(RectangleEdge edge, boolean isInverted) {
    if (isVertical) {
        return isInverted ? TextAnchor.TOP_RIGHT : TextAnchor.BOTTOM_RIGHT;
    } else {
        if (edge == RectangleEdge.TOP) {
            return isInverted ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
        } else {
            return isInverted ? TextAnchor.TOP_LEFT : TextAnchor.TOP_RIGHT;
        }
    }
}

private CycleBoundTick createTick(TickCalculationContext context, double xx, 
                                 String tickLabel, TickAnchors anchors) {
    return new CycleBoundTick(
        this.boundMappedToLastCycle,
        new Double(context.currentTickValue), tickLabel, 
        anchors.anchor, anchors.rotationAnchor, anchors.angle
    );
}

private void updateResultWithTick(List result, CycleBoundTick tick, 
                                 double currentValue, double cycleBound) {
    if (currentValue == cycleBound) {
        this.internalMarkerCycleBoundTick = tick;
    }
    result.add(tick);
}

private void handleCycleTransition(TickCalculationContext context) {
    context.currentTickValue = calculateLowestVisibleTickValue();
    context.upperValue = context.cycleBound;
    context.cycled = true;
    this.boundMappedToLastCycle = true;
}

private Rectangle2D getDataAreaFromContext(TickCalculationContext context) {
    // This would need proper implementation based on actual data area calculation
    return new Rectangle2D.Double(); // Placeholder
}

// Helper classes to encapsulate related data
private static class TickCalculationContext {
    double unit;
    double cycleBound;
    double currentTickValue;
    double upperValue;
    boolean cycled = false;
    boolean boundMapping;
    
    boolean hasOverlappingTicks(CycleBoundTick lastTick, float lastX, 
                               double currentX, double currentValue, double cycleBound) {
        return (lastTick != null) && (lastX == currentX) && (currentValue != cycleBound);
    }
    
    boolean isVerticalLabels() {
        // Assuming there's a method to determine this
        return false; // Placeholder
    }
    
    boolean isInverted() {
        // Assuming there's a method to determine this
        return false; // Placeholder
    }
}

private static class TickAnchors {
    TextAnchor anchor;
    TextAnchor rotationAnchor;
    double angle;
}