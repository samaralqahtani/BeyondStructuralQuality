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
        boolean cyclenow = false;
        if ((currentTickValue + unit > upperValue) && !cycled) {
            cyclenow = true;
        }

        double yy = valueToJava2D(currentTickValue, dataArea, edge);
        String tickLabel = formatTickValue(currentTickValue);
        
        float y = (float) yy;
        TickAnchorInfo anchorInfo = calculateTextAnchors(edge, lastTick, lastY, y, currentTickValue, cycleBound, result);
        
        CycleBoundTick tick = new CycleBoundTick(
            this.boundMappedToLastCycle, new Double(currentTickValue),
            tickLabel, anchorInfo.anchor, anchorInfo.rotationAnchor, anchorInfo.angle
        );
        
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

private String formatTickValue(double value) {
    NumberFormat formatter = getNumberFormatOverride();
    if (formatter != null) {
        return formatter.format(value);
    } else {
        return getTickUnit().valueToString(value);
    }
}

private TickAnchorInfo calculateTextAnchors(RectangleEdge edge, 
                                          NumberTick lastTick, 
                                          float lastY, 
                                          float y, 
                                          double currentTickValue, 
                                          double cycleBound,
                                          List result) {
    TextAnchor anchor = null;
    TextAnchor rotationAnchor = null;
    double angle = 0.0;
    
    boolean ticksOverlap = (lastTick != null) && (lastY == y) && (currentTickValue != cycleBound);
    
    if (isVerticalTickLabels()) {
        if (edge == RectangleEdge.LEFT) {
            anchor = TextAnchor.BOTTOM_CENTER;
            if (ticksOverlap) {
                anchor = isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
                handleOverlappingTicks(result, lastTick, anchor, anchor, lastTick.getAngle());
                this.internalMarkerWhenTicksOverlap = true;
                anchor = isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
            }
            rotationAnchor = anchor;
            angle = -Math.PI / 2.0;
        } else {
            anchor = TextAnchor.BOTTOM_CENTER;
            if (ticksOverlap) {
                anchor = isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
                handleOverlappingTicks(result, lastTick, anchor, anchor, lastTick.getAngle());
                this.internalMarkerWhenTicksOverlap = true;
                anchor = isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
            }
            rotationAnchor = anchor;
            angle = Math.PI / 2.0;
        }
    } else {
        if (edge == RectangleEdge.LEFT) {
            anchor = TextAnchor.CENTER_RIGHT;
            if (ticksOverlap) {
                anchor = isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
                handleOverlappingTicks(result, lastTick, anchor, anchor, lastTick.getAngle());
                this.internalMarkerWhenTicksOverlap = true;
                anchor = isInverted() ? TextAnchor.TOP_RIGHT : TextAnchor.BOTTOM_RIGHT;
            }
            rotationAnchor = anchor;
        } else {
            anchor = TextAnchor.CENTER_LEFT;
            if (ticksOverlap) {
                anchor = isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.TOP_LEFT;
                handleOverlappingTicks(result, lastTick, anchor, anchor, lastTick.getAngle());
                this.internalMarkerWhenTicksOverlap = true;
                anchor = isInverted() ? TextAnchor.TOP_LEFT : TextAnchor.BOTTOM_LEFT;
            }
            rotationAnchor = anchor;
        }
    }
    
    return new TickAnchorInfo(anchor, rotationAnchor, angle);
}

private void handleOverlappingTicks(List result, NumberTick lastTick, TextAnchor anchor, TextAnchor rotationAnchor, double angle) {
    if (!result.isEmpty()) {
        result.remove(result.size() - 1);
        result.add(new CycleBoundTick(
            this.boundMappedToLastCycle, lastTick.getNumber(),
            lastTick.getText(), anchor, rotationAnchor, angle)
        );
    }
}

private static class TickAnchorInfo {
    final TextAnchor anchor;
    final TextAnchor rotationAnchor;
    final double angle;
    
    TickAnchorInfo(TextAnchor anchor, TextAnchor rotationAnchor, double angle) {
        this.anchor = anchor;
        this.rotationAnchor = rotationAnchor;
        this.angle = angle;
    }
}