protected List refreshTicksHorizontal(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    List result = new ArrayList();
    setupGraphics2D(g2);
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
        boolean cyclenow = ((currentTickValue + unit > upperValue) && !cycled);
        double xx = valueToJava2D(currentTickValue, dataArea, edge);
        String tickLabel = getTickLabel(currentTickValue);
        float x = (float) xx;
        TextAnchor anchor = null;
        TextAnchor rotationAnchor = null;
        double angle = 0.0;
        if (isVerticalTickLabels()) {
            anchor = processVerticalTickLabels(edge, lastTick, x, currentTickValue, result);
            rotationAnchor = anchor;
        } else {
            anchor = processHorizontalTickLabels(edge, lastTick, x, currentTickValue, result);
            rotationAnchor = anchor;
        }

        CycleBoundTick tick = new CycleBoundTick(this.boundMappedToLastCycle, new Double(currentTickValue), tickLabel, anchor, rotationAnchor, angle);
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

private void setupGraphics2D(Graphics2D g2) {
    Font tickLabelFont = getTickLabelFont();
    g2.setFont(tickLabelFont);
    if (isAutoTickUnitSelection()) {
        selectAutoTickUnit(g2, dataArea, edge);
    }
}

private String getTickLabel(double currentTickValue) {
    NumberFormat formatter = getNumberFormatOverride();
    if (formatter != null) {
        return formatter.format(currentTickValue);
    } else {
        return getTickUnit().valueToString(currentTickValue);
    }
}

private TextAnchor processVerticalTickLabels(RectangleEdge edge, CycleBoundTick lastTick, float x, double currentTickValue, List result) {
    TextAnchor anchor;
    if (edge == RectangleEdge.TOP) {
        angle = Math.PI / 2.0;
    } else {
        angle = -Math.PI / 2.0;
    }
    anchor = TextAnchor.CENTER_RIGHT;
    if ((lastTick != null) && (lastX == x) && (currentTickValue != cycleBound)) {
        anchor = updateLastTickForOverlap(lastTick, anchor, result, isInverted() ? TextAnchor.TOP_RIGHT : TextAnchor.BOTTOM_RIGHT, isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT);
    }
    return anchor;
}

private TextAnchor processHorizontalTickLabels(RectangleEdge edge, CycleBoundTick lastTick, float x, double currentTickValue, List result) {
    TextAnchor anchor;
    if (edge == RectangleEdge.TOP) {
        anchor = TextAnchor.BOTTOM_CENTER;
        if ((lastTick != null) && (lastX == x) && (currentTickValue != cycleBound)) {
            anchor = updateLastTickForOverlap(lastTick, anchor, result, isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT, isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.BOTTOM_LEFT);
        }
    } else {
        anchor = TextAnchor.TOP_CENTER;
        if ((lastTick != null) && (lastX == x) && (currentTickValue != cycleBound)) {
            anchor = updateLastTickForOverlap(lastTick, anchor, result, isInverted() ? TextAnchor.TOP_LEFT : TextAnchor.TOP_RIGHT, isInverted() ? TextAnchor.TOP_RIGHT : TextAnchor.TOP_LEFT);
        }
    }
    return anchor;
}

private TextAnchor updateLastTickForOverlap(CycleBoundTick lastTick, TextAnchor anchor, List result, TextAnchor anchorForInverted, TextAnchor anchorForNotInverted) {
    anchor = isInverted() ? anchorForInverted : anchorForNotInverted;
    result.remove(result.size() - 1);
    result.add(new CycleBoundTick(this.boundMappedToLastCycle, lastTick.getNumber(), lastTick.getText(), anchor, anchor, lastTick.getAngle()));
    this.internalMarkerWhenTicksOverlap = true;
    return anchor;
}