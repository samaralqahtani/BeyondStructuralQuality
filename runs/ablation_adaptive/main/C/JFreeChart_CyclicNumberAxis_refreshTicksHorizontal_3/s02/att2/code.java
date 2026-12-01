import java.util.ArrayList;
import java.util.List;

protected List refreshTicksHorizontal(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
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
    this.boundMappedToLastCycle = false;

    CycleBoundTick lastTick = null;
    float lastX = 0.0f;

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

        double xx = valueToJava2D(currentTickValue, dataArea, edge);
        String tickLabel = getTickLabel(currentTickValue);
        float x = (float) xx;

        TextAnchor anchor = getAnchor(edge, lastTick, lastX, currentTickValue, cycleBound);
        TextAnchor rotationAnchor = anchor;
        double angle = getAngle(edge);

        CycleBoundTick tick = new CycleBoundTick(
                this.boundMappedToLastCycle,
                new Double(currentTickValue), tickLabel, anchor,
                rotationAnchor, angle
        );
        if (currentTickValue == cycleBound) {
            this.internalMarkerCycleBoundTick = tick;
        }
        result.add(tick);
        lastTick = tick;
        lastX = x;

        currentTickValue += unit;

        if (cyclenow) {
            currentTickValue = calculateLowestVisibleTickValue();
            upperValue = cycleBound;
            cycled = true;
            this.boundMappedToLastCycle = true;
        }
    }
    this.boundMappedToLastCycle = boundMapping;
    return result;
}

private String getTickLabel(double currentTickValue) {
    NumberFormat formatter = getNumberFormatOverride();
    if (formatter != null) {
        return formatter.format(currentTickValue);
    } else {
        return getTickUnit().valueToString(currentTickValue);
    }
}

private double getAngle(RectangleEdge edge) {
    if (isVerticalTickLabels()) {
        if (edge == RectangleEdge.TOP) {
            return Math.PI / 2.0;
        } else {
            return -Math.PI / 2.0;
        }
    }
    return 0.0;
}

private TextAnchor getAnchor(RectangleEdge edge, CycleBoundTick lastTick, float lastX, double currentTickValue, double cycleBound) {
    TextAnchor anchor;
    if (isVerticalTickLabels()) {
        anchor = getVerticalAnchor(edge, lastTick, lastX, currentTickValue, cycleBound);
    } else {
        anchor = getHorizontalAnchor(edge, lastTick, lastX, currentTickValue, cycleBound);
    }
    return anchor;
}

private TextAnchor getVerticalAnchor(RectangleEdge edge, CycleBoundTick lastTick, float lastX, double currentTickValue, double cycleBound) {
    TextAnchor anchor = edge == RectangleEdge.TOP ? TextAnchor.CENTER_RIGHT : TextAnchor.CENTER_LEFT;
    if ((lastTick != null) && (lastX == lastX) && (currentTickValue != cycleBound)) {
        anchor = updateLastTickAndReturnNewAnchor(lastTick, anchor);
    }
    return anchor;
}

private TextAnchor getHorizontalAnchor(RectangleEdge edge, CycleBoundTick lastTick, float lastX, double currentTickValue, double cycleBound) {
    TextAnchor anchor = edge == RectangleEdge.TOP ? TextAnchor.BOTTOM_CENTER : TextAnchor.TOP_CENTER;
    if ((lastTick != null) && (lastX == lastX) && (currentTickValue != cycleBound)) {
        anchor = updateLastTickAndReturnNewAnchor(lastTick, anchor);
    }
    return anchor;
}

private TextAnchor updateLastTickAndReturnNewAnchor(CycleBoundTick lastTick, TextAnchor anchor) {
    this.internalMarkerWhenTicksOverlap = true;
    return isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
}