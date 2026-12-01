import java.util.ArrayList;
import java.util.List;

protected List refreshVerticalTicks(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    List result = new ArrayList();

    g2.setFont(getTickLabelFont());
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
        boolean cycleNow = checkCycleNow(currentTickValue, unit, upperValue, cycled);
        double yy = valueToJava2D(currentTickValue, dataArea, edge);
        String tickLabel = getTickLabel(currentTickValue);

        float y = (float) yy;
        TextAnchor[] anchors = getAnchors(edge, lastTick, y, currentTickValue, cycleBound);
        TextAnchor anchor = anchors[0];
        TextAnchor rotationAnchor = anchors[1];
        double angle = getAngle(edge);

        CycleBoundTick tick = new CycleBoundTick(this.boundMappedToLastCycle, new Double(currentTickValue), tickLabel, anchor, rotationAnchor, angle);
        if (currentTickValue == cycleBound) {
            this.internalMarkerCycleBoundTick = tick;
        }
        result.add(tick);
        lastTick = tick;
        lastY = y;

        currentTickValue += unit;

        if (cycleNow) {
            currentTickValue = calculateLowestVisibleTickValue();
            upperValue = cycleBound;
            cycled = true;
            this.boundMappedToLastCycle = false;
        }
    }
    this.boundMappedToLastCycle = boundMapping;
    return result;
}

private boolean checkCycleNow(double currentTickValue, double unit, double upperValue, boolean cycled) {
    return (currentTickValue + unit > upperValue) && !cycled;
}

private String getTickLabel(double currentTickValue) {
    NumberFormat formatter = getNumberFormatOverride();
    if (formatter != null) {
        return formatter.format(currentTickValue);
    } else {
        return getTickUnit().valueToString(currentTickValue);
    }
}

private TextAnchor[] getAnchors(RectangleEdge edge, NumberTick lastTick, float y, double currentTickValue, double cycleBound) {
    TextAnchor anchor;
    TextAnchor rotationAnchor;
    if (isVerticalTickLabels()) {
        anchor = getVerticalAnchor(edge, lastTick, y, currentTickValue, cycleBound);
        rotationAnchor = anchor;
    } else {
        anchor = getHorizontalAnchor(edge, lastTick, y, currentTickValue, cycleBound);
        rotationAnchor = anchor;
    }
    return new TextAnchor[]{anchor, rotationAnchor};
}

private TextAnchor getVerticalAnchor(RectangleEdge edge, NumberTick lastTick, float y, double currentTickValue, double cycleBound) {
    TextAnchor anchor;
    if (edge == RectangleEdge.LEFT) {
        anchor = TextAnchor.BOTTOM_CENTER;
        if (lastTick != null && lastY == y && currentTickValue != cycleBound) {
            anchor = isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
            updateLastTick(anchor, lastTick);
            anchor = isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
        }
    } else {
        anchor = TextAnchor.BOTTOM_CENTER;
        if (lastTick != null && lastY == y && currentTickValue != cycleBound) {
            anchor = isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT;
            updateLastTick(anchor, lastTick);
            anchor = isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
        }
    }
    return anchor;
}

private TextAnchor getHorizontalAnchor(RectangleEdge edge, NumberTick lastTick, float y, double currentTickValue, double cycleBound) {
    TextAnchor anchor;
    if (edge == RectangleEdge.LEFT) {
        anchor = TextAnchor.CENTER_RIGHT;
        if (lastTick != null && lastY == y && currentTickValue != cycleBound) {
            anchor = isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
            updateLastTick(anchor, lastTick);
            anchor = isInverted() ? TextAnchor.TOP_RIGHT : TextAnchor.BOTTOM_RIGHT;
        }
    } else {
        anchor = TextAnchor.CENTER_LEFT;
        if (lastTick != null && lastY == y && currentTickValue != cycleBound) {
            anchor = isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.TOP_LEFT;
            updateLastTick(anchor, lastTick);
            anchor = isInverted() ? TextAnchor.TOP_LEFT : TextAnchor.BOTTOM_LEFT;
        }
    }
    return anchor;
}

private void updateLastTick(TextAnchor anchor, NumberTick lastTick) {
    result.remove(result.size() - 1);
    result.add(new CycleBoundTick(this.boundMappedToLastCycle, lastTick.getNumber(), lastTick.getText(), anchor, anchor, lastTick.getAngle()));
    this.internalMarkerWhenTicksOverlap = true;
}

private double getAngle(RectangleEdge edge) {
    if (isVerticalTickLabels()) {
        return edge == RectangleEdge.LEFT ? -Math.PI / 2.0 : Math.PI / 2.0;
    } else {
        return 0.0;
    }
}