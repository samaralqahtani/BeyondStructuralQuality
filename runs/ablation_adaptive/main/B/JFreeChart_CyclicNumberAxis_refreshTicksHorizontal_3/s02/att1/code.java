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

        boolean cyclenow = ((currentTickValue + unit > upperValue) && !cycled);

        double xx = valueToJava2D(currentTickValue, dataArea, edge);
        String tickLabel = getFormattedTickLabel(currentTickValue);
        float x = (float) xx;

        TextAnchor anchor;
        TextAnchor rotationAnchor;
        double angle = 0.0;

        if (isVerticalTickLabels()) {
            angle = (edge == RectangleEdge.TOP) ? Math.PI / 2.0 : -Math.PI / 2.0;
            anchor = TextAnchor.CENTER_RIGHT;
            anchor = updateTickAnchorIfOverlap(currentTickValue, cycleBound, lastTick, lastX, x, anchor, result);
            rotationAnchor = anchor;
        } else {
            anchor = (edge == RectangleEdge.TOP) ? TextAnchor.BOTTOM_CENTER : TextAnchor.TOP_CENTER;
            anchor = updateTickAnchorIfOverlap(currentTickValue, cycleBound, lastTick, lastX, x, anchor, result);
            rotationAnchor = anchor;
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

private String getFormattedTickLabel(double currentTickValue) {
    NumberFormat formatter = getNumberFormatOverride();
    if (formatter != null) {
        return formatter.format(currentTickValue);
    } else {
        return getTickUnit().valueToString(currentTickValue);
    }
}

private TextAnchor updateTickAnchorIfOverlap(double currentTickValue, double cycleBound, CycleBoundTick lastTick, float lastX, float x, TextAnchor anchor, List result) {
    if ((lastTick != null) && (lastX == x)
            && (currentTickValue != cycleBound)) {
        anchor = isInverted()
                ? TextAnchor.TOP_RIGHT : TextAnchor.BOTTOM_RIGHT;
        result.remove(result.size() - 1);
        result.add(new CycleBoundTick(
                this.boundMappedToLastCycle, lastTick.getNumber(),
                lastTick.getText(), anchor, anchor,
                lastTick.getAngle())
        );
        this.internalMarkerWhenTicksOverlap = true;
        anchor = isInverted()
                ? TextAnchor.BOTTOM_RIGHT : TextAnchor.TOP_RIGHT;
    }
    return anchor;
}