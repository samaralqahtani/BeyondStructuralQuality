protected List refreshVerticalTicks(Graphics2D g2,
                                    Rectangle2D dataArea,
                                    RectangleEdge edge)
{
    List result = new java.util.ArrayList();
    result.clear();

    Font tickLabelFont = getTickLabelFont();
    g2.setFont(tickLabelFont);
    if (isAutoTickUnitSelection()) {
        selectAutoTickUnit(g2, dataArea, edge);
    }

    double unit = getTickUnit().getSize();
    double cycleBound = getCycleBound();
    double currentTickValue = Math.ceil(cycleBound / unit) * unit;
    double upperValue = getRange().getUpperBound();
    boolean cycled = false;

    boolean boundMapping = this.boundMappedToLastCycle;
    this.boundMappedToLastCycle = true;

    NumberTick lastTick = null;
    float lastY = 0.0f;

    if (upperValue == cycleBound) {
        currentTickValue = calculateLowestVisibleTickValue();
        cycled = true;
        this.boundMappedToLastCycle = true;
    }

    while (currentTickValue <= upperValue) {
        boolean cyclenow = shouldCycleNow(currentTickValue, unit, upperValue, cycled);
        double yy = valueToJava2D(currentTickValue, dataArea, edge);
        
        String tickLabel = formatTickLabel(currentTickValue);
        float y = (float) yy;
        
        TickAnchors anchors = calculateTickAnchors(edge, lastTick, lastY, currentTickValue, cycleBound, y);
        
        CycleBoundTick tick = createCycleBoundTick(currentTickValue, tickLabel, anchors, yy);
        
        handleOverlappingTicks(result, lastTick, lastY, currentTickValue, cycleBound, tick, anchors);
        
        if (currentTickValue == cycleBound) {
            this.internalMarkerCycleBoundTick = tick;
        }
        
        result.add(tick);
        lastTick = tick;
        lastY = y;

        currentTickValue += unit;

        if (cyclenow) {
            currentTickValue = calculateLowestVisibleTickValue();
            upperValue = cycleBound;
            cycled = true;
            this.boundMappedToLastCycle = false;
        }
    }
    
    this.boundMappedToLastCycle = boundMapping;
    return result;
}

private boolean shouldCycleNow(double currentTickValue, double unit, double upperValue, boolean cycled) {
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

private TickAnchors calculateTickAnchors(RectangleEdge edge, NumberTick lastTick, float lastY, 
                                       double currentTickValue, double cycleBound, float y) {
    TextAnchor anchor = null;
    TextAnchor rotationAnchor = null;
    double angle = 0.0;
    
    if (isVerticalTickLabels()) {
        if (edge == RectangleEdge.LEFT) {
            anchor = calculateLeftEdgeVerticalAnchor(lastTick, lastY, currentTickValue, cycleBound);
            angle = -Math.PI / 2.0;
        } else {
            anchor = calculateRightEdgeVerticalAnchor(lastTick, lastY, currentTickValue, cycleBound);
            angle = Math.PI / 2.0;
        }
        rotationAnchor = anchor;
    } else {
        if (edge == RectangleEdge.LEFT) {
            anchor = calculateLeftEdgeHorizontalAnchor(lastTick, lastY, currentTickValue, cycleBound);
        } else {
            anchor = calculateRightEdgeHorizontalAnchor(lastTick, lastY, currentTickValue, cycleBound);
        }
        rotationAnchor = anchor;
    }
    
    return new TickAnchors(anchor, rotationAnchor, angle);
}

private TextAnchor calculateLeftEdgeVerticalAnchor(NumberTick lastTick, float lastY, 
                                                   double currentTickValue, double cycleBound) {
    TextAnchor anchor = TextAnchor.BOTTOM_CENTER;
    if ((lastTick != null) && (lastY == (float)valueToJava2D(currentTickValue, 
         new Rectangle2D.Double(), RectangleEdge.LEFT)) && (currentTickValue != cycleBound)) {
        anchor = isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
    }
    return anchor;
}

private TextAnchor calculateRightEdgeVerticalAnchor(NumberTick lastTick, float lastY, 
                                                    double currentTickValue, double cycleBound) {
    TextAnchor anchor = TextAnchor.BOTTOM_CENTER;
    if ((lastTick != null) && (lastY == (float)valueToJava2D(currentTickValue, 
         new Rectangle2D.Double(), RectangleEdge.RIGHT)) && (currentTickValue != cycleBound)) {
        anchor = isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
    }
    return anchor;
}

private TextAnchor calculateLeftEdgeHorizontalAnchor(NumberTick lastTick, float lastY, 
                                                     double currentTickValue, double cycleBound) {
    TextAnchor anchor = TextAnchor.CENTER_RIGHT;
    if ((lastTick != null) && (lastY == (float)valueToJava2D(currentTickValue, 
         new Rectangle2D.Double(), RectangleEdge.LEFT)) && (currentTickValue != cycleBound)) {
        anchor = isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
    }
    return anchor;
}

private TextAnchor calculateRightEdgeHorizontalAnchor(NumberTick lastTick, float lastY, 
                                                      double currentTickValue, double cycleBound) {
    TextAnchor anchor = TextAnchor.CENTER_LEFT;
    if ((lastTick != null) && (lastY == (float)valueToJava2D(currentTickValue, 
         new Rectangle2D.Double(), RectangleEdge.RIGHT)) && (currentTickValue != cycleBound)) {
        anchor = isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.TOP_LEFT;
    }
    return anchor;
}

private CycleBoundTick createCycleBoundTick(double currentTickValue, String tickLabel, 
                                           TickAnchors anchors, double yy) {
    return new CycleBoundTick(
        this.boundMappedToLastCycle, 
        new Double(currentTickValue),
        tickLabel, 
        anchors.anchor, 
        anchors.rotationAnchor, 
        anchors.angle
    );
}

private void handleOverlappingTicks(List result, NumberTick lastTick, float lastY, 
                                   double currentTickValue, double cycleBound, 
                                   CycleBoundTick tick, TickAnchors anchors) {
    if ((lastTick != null) && (lastY == (float)valueToJava2D(currentTickValue, 
         new Rectangle2D.Double(), RectangleEdge.LEFT)) && (currentTickValue != cycleBound)) {
        
        TextAnchor adjustedAnchor = adjustAnchorForOverlap(anchors.anchor);
        
        result.remove(result.size() - 1);
        result.add(new CycleBoundTick(
            this.boundMappedToLastCycle, 
            lastTick.getNumber(),
            lastTick.getText(), 
            adjustedAnchor, 
            adjustedAnchor,
            lastTick.getAngle())
        );
        
        this.internalMarkerWhenTicksOverlap = true;
    }
}

private TextAnchor adjustAnchorForOverlap(TextAnchor originalAnchor) {
    if (isVerticalTickLabels()) {
        if (isInverted()) {
            return originalAnchor == TextAnchor.BOTTOM_LEFT ? 
                   TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
        } else {
            return originalAnchor == TextAnchor.BOTTOM_RIGHT ? 
                   TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
        }
    } else {
        if (isInverted()) {
            return originalAnchor == TextAnchor.BOTTOM_RIGHT ? 
                   TextAnchor.TOP_RIGHT : TextAnchor.BOTTOM_LEFT;
        } else {
            return originalAnchor == TextAnchor.TOP_RIGHT ? 
                   TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_LEFT;
        }
    }
}

private static class TickAnchors {
    final TextAnchor anchor;
    final TextAnchor rotationAnchor;
    final double angle;
    
    TickAnchors(TextAnchor anchor, TextAnchor rotationAnchor, double angle) {
        this.anchor = anchor;
        this.rotationAnchor = rotationAnchor;
        this.angle = angle;
    }
}