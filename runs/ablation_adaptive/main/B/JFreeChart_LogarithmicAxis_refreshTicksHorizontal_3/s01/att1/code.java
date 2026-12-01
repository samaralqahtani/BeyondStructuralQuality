protected List refreshTicksHorizontal(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    List ticks = new ArrayList();
    Range range = getRange();

    double lowerBoundVal = getLowerBoundValue(range);
    double upperBoundVal = range.getUpperBound();

    int iBegCount = (int) Math.rint(switchedLog10(lowerBoundVal));
    int iEndCount = (int) Math.rint(switchedLog10(upperBoundVal));

    adjustBeginningCount(iBegCount, lowerBoundVal);

    for (int i = iBegCount; i <= iEndCount; i++) {
        addTicksInRange(ticks, i, upperBoundVal);
    }
    return ticks;
}

private double getLowerBoundValue(Range range) {
    double lowerBoundVal = range.getLowerBound();
    if (this.smallLogFlag && lowerBoundVal < SMALL_LOG_VALUE) {
        lowerBoundVal = SMALL_LOG_VALUE;
    }
    return lowerBoundVal;
}

private void adjustBeginningCount(int iBegCount, double lowerBoundVal) {
    if (iBegCount > 0 && Math.pow(10, iBegCount) > lowerBoundVal) {
        --iBegCount;
    }
}

private void addTicksInRange(List ticks, int i, double upperBoundVal) {
    boolean zeroTickFlag = false;
    for (int j = 0; j < 10; ++j) {
        double currentTickValue = getCurrentTickValue(i, j, zeroTickFlag);
        zeroTickFlag = checkZeroTickFlag(currentTickValue, zeroTickFlag);

        if (currentTickValue > upperBoundVal) {
            break;
        }

        if (currentTickValue >= getLowerBoundValue(getRange()) - SMALL_LOG_VALUE) {
            ticks.add(createTick(currentTickValue, edge));
        }
    }
}

private double getCurrentTickValue(int i, int j, boolean zeroTickFlag) {
    if (zeroTickFlag) {
        --j;
    }
    return (i >= 0) ? Math.pow(10, i) + (Math.pow(10, i) * j) : -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
}

private boolean checkZeroTickFlag(double currentTickValue, boolean zeroTickFlag) {
    if (!zeroTickFlag && Math.abs(currentTickValue - 1.0) < 0.0001 && getRange().contains(0.0)) {
        currentTickValue = 0.0;
        zeroTickFlag = true;
    } else if (zeroTickFlag) {
        zeroTickFlag = false;
    }
    return zeroTickFlag;
}

private Tick createTick(double currentTickValue, RectangleEdge edge) {
    TextAnchor anchor = null;
    TextAnchor rotationAnchor = null;
    double angle = 0.0;
    if (isVerticalTickLabels()) {
        anchor = TextAnchor.CENTER_RIGHT;
        rotationAnchor = TextAnchor.CENTER_RIGHT;
        angle = (edge == RectangleEdge.TOP) ? Math.PI / 2.0 : -Math.PI / 2.0;
    } else {
        anchor = (edge == RectangleEdge.TOP) ? TextAnchor.BOTTOM_CENTER : TextAnchor.TOP_CENTER;
        rotationAnchor = anchor;
    }
    return new NumberTick(new Double(currentTickValue), makeTickLabel(currentTickValue), anchor, rotationAnchor, angle);
}