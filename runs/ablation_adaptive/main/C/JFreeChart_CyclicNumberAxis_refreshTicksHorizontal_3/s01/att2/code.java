import java.util.ArrayList;
import java.util.List;

protected List refreshTicksHorizontal(Graphics2D g2,
                                      Rectangle2D dataArea,
                                      RectangleEdge edge) {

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

        boolean cycleNow = checkCycle(currentTickValue, unit, upperValue, cycled);
        double xx = valueToJava2D(currentTickValue, dataArea, edge);
        String tickLabel = getTickLabel(currentTickValue);
        float x = (float) xx;

        TextAnchor anchor = null;
        TextAnchor rotationAnchor = null;
        double angle = 0.0;

        if (isVerticalTickLabels()) {
            anchor = getVerticalAnchor(edge);
            rotationAnchor = anchor;
            if (isTickOverlap(lastTick, lastX, x, currentTickValue, cycleBound)) {
                anchor = getVerticalOverlapAnchor();
            }
        } else {
            anchor = getHorizontalAnchor(edge);
            rotationAnchor = anchor;
            if (isTickOverlap(lastTick, lastX, x, currentTickValue, cycleBound)) {
                anchor = getHorizontalOverlapAnchor();
            }
        }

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

        if (cycleNow) {
            currentTickValue = calculateLowestVisibleTickValue();
            upperValue = cycleBound;
            cycled = true;
            this.boundMappedToLastCycle = true;
        }

    }
    this.boundMappedToLastCycle = boundMapping;
    return result;

}

private boolean checkCycle(double currentTickValue, double unit, double upperValue, boolean cycled) {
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

private boolean isTickOverlap(CycleBoundTick lastTick, float lastX, float x, double currentTickValue, double cycleBound) {
    return (lastTick != null) && (lastX == x) && (currentTickValue != cycleBound);
}

private TextAnchor getVerticalAnchor(RectangleEdge edge) {
    if (edge == RectangleEdge.TOP) {
        return TextAnchor.CENTER_RIGHT;
    } else {
        return TextAnchor.CENTER_LEFT;
    }
}

private TextAnchor getHorizontalAnchor(RectangleEdge edge) {
    if (edge == RectangleEdge.TOP) {
        return TextAnchor.BOTTOM_CENTER;
    } else {
        return TextAnchor.TOP_CENTER;
    }
}

private TextAnchor getVerticalOverlapAnchor() {
    if (isInverted()) {
        return TextAnchor.TOP_RIGHT;
    } else {
        return TextAnchor.BOTTOM_RIGHT;
    }
}

private TextAnchor getHorizontalOverlapAnchor() {
    if (isInverted()) {
        return TextAnchor.BOTTOM_RIGHT;
    } else {
        return TextAnchor.BOTTOM_LEFT;
    }
}