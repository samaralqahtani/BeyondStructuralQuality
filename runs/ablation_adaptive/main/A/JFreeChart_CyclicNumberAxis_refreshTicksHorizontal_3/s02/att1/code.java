protected List refreshTicksHorizontal(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    List result = new ArrayList();
    setupGraphicsContext(g2);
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
            anchor = getVerticalTickLabelAnchor(edge, lastTick, x, currentTickValue, cycleBound, result);
            rotationAnchor = anchor;
        } else {
            anchor = getHorizontalTickLabelAnchor(edge, lastTick, x, currentTickValue, cycleBound, result);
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

private void setupGraphicsContext(Graphics2D g2) {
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

private TextAnchor getVerticalTickLabelAnchor(RectangleEdge edge, CycleBoundTick lastTick, float x, double currentTickValue, double cycleBound, List result) {
    TextAnchor anchor;
    if (edge == RectangleEdge.TOP) {
        anchor = Math.PI / 2.0;
    } else {
        anchor = -Math.PI / 2.0;
    }
    anchor = TextAnchor.CENTER_RIGHT;
    if ((lastTick != null) && (lastX == x) && (currentTickValue != cycleBound)) {
        anchor = updateLastTickIfOverlap(lastTick, anchor, result);
    }
    return anchor;
}

private TextAnchor getHorizontalTickLabelAnchor(RectangleEdge edge, CycleBoundTick lastTick, float x, double currentTickValue, double cycleBound, List result) {
    TextAnchor anchor;
    if (edge == RectangleEdge.TOP) {
        anchor = TextAnchor.BOTTOM_CENTER;
        if ((lastTick != null) && (lastX == x) && (currentTickValue != cycleBound)) {
            anchor = updateLastTickIfOverlap(lastTick, anchor, result);
        }
    } else {
        anchor = TextAnchor.TOP_CENTER;
        if ((lastTick != null) && (lastX == x) && (currentTickValue != cycleBound)) {
            anchor = updateLastTickIfOverlap(lastTick, anchor, result);
        }
    }
    return anchor;
}

private TextAnchor updateLastTickIfOverlap(CycleBoundTick lastTick, TextAnchor anchor, List result) {
    anchor = isInverted() ? TextAnchor.TOP_RIGHT : TextAnchor.BOTTOM_RIGHT;
    result.remove(result.size() - 1);
    result.add(new CycleBoundTick(this.boundMappedToLastCycle, lastTick.getNumber(), lastTick.getText(), anchor, anchor, lastTick.getAngle()));
    this.internalMarkerWhenTicksOverlap = true;
    return isInverted() ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
}