protected List<CycleBoundTick> refreshTicksHorizontal(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    List<CycleBoundTick> result = new ArrayList<>();
    g2.setFont(getTickLabelFont());

    if (isAutoTickUnitSelection()) {
        selectAutoTickUnit(g2, dataArea, edge);
    }

    double unit = getTickUnit().getSize();
    double cycleBound = getCycleBound();
    double currentTickValue = Math.ceil(cycleBound / unit) * unit;
    double upperValue = getRange().getUpperBound();
    boolean cycled = false;

    boolean originalBoundMapping = this.boundMappedToLastCycle;
    this.boundMappedToLastCycle = false;

    if (upperValue == cycleBound) {
        currentTickValue = calculateLowestVisibleTickValue();
        cycled = true;
        this.boundMappedToLastCycle = true;
    }

    CycleBoundTick lastTick = null;
    float lastX = 0.0f;

    while (currentTickValue <= upperValue) {
        boolean cycleNow = shouldCycle(currentTickValue, unit, upperValue, cycled);

        double xx = valueToJava2D(currentTickValue, dataArea, edge);
        String tickLabel = formatTickLabel(currentTickValue);
        float x = (float) xx;

        TickLabelInfo labelInfo = determineTickLabelInfo(edge, x, lastX, currentTickValue, cycleBound, lastTick);
        CycleBoundTick tick = createCycleBoundTick(currentTickValue, tickLabel, labelInfo);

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

    this.boundMappedToLastCycle = originalBoundMapping;
    return result;
}

private boolean shouldCycle(double currentTickValue, double unit, double upperValue, boolean cycled) {
    return (currentTickValue + unit > upperValue) && !cycled;
}

private String formatTickLabel(double currentTickValue) {
    NumberFormat formatter = getNumberFormatOverride();
    return (formatter != null) ? formatter.format(currentTickValue) : getTickUnit().valueToString(currentTickValue);
}

private TickLabelInfo determineTickLabelInfo(RectangleEdge edge, float x, float lastX, double currentTickValue, double cycleBound, CycleBoundTick lastTick) {
    TextAnchor anchor = null;
    TextAnchor rotationAnchor = null;
    double angle = 0.0;

    if (isVerticalTickLabels()) {
        angle = (edge == RectangleEdge.TOP) ? Math.PI / 2.0 : -Math.PI / 2.0;
        anchor = TextAnchor.CENTER_RIGHT;
        anchor = handleTickOverlap(x, lastX, currentTickValue, cycleBound, lastTick, anchor);
        rotationAnchor = anchor;
    } else {
        if (edge == RectangleEdge.TOP) {
            anchor = TextAnchor.BOTTOM_CENTER;
        } else {
            anchor = TextAnchor.TOP_CENTER;
        }
        anchor = handleTickOverlap(x, lastX, currentTickValue, cycleBound, lastTick, anchor);
        rotationAnchor = anchor;
    }

    return new TickLabelInfo(anchor, rotationAnchor, angle);
}

private TextAnchor handleTickOverlap(float x, float lastX, double currentTickValue, double cycleBound, CycleBoundTick lastTick, TextAnchor anchor) {
    if (lastTick != null && lastX == x && currentTickValue != cycleBound) {
        anchor = isInverted() ? TextAnchor.BOTTOM_LEFT : TextAnchor.BOTTOM_RIGHT;
        this.internalMarkerWhenTicksOverlap = true;
    }
    return anchor;
}

private CycleBoundTick createCycleBoundTick(double currentTickValue, String tickLabel, TickLabelInfo labelInfo) {
    return new CycleBoundTick(
        this.boundMappedToLastCycle,
        currentTickValue,
        tickLabel,
        labelInfo.getAnchor(),
        labelInfo.getRotationAnchor(),
        labelInfo.getAngle()
    );
}

private static class TickLabelInfo {
    private final TextAnchor anchor;
    private final TextAnchor rotationAnchor;
    private final double angle;

    public TickLabelInfo(TextAnchor anchor, TextAnchor rotationAnchor, double angle) {
        this.anchor = anchor;
        this.rotationAnchor = rotationAnchor;
        this.angle = angle;
    }

    public TextAnchor getAnchor() {
        return anchor;
    }

    public TextAnchor getRotationAnchor() {
        return rotationAnchor;
    }

    public double getAngle() {
        return angle;
    }
}