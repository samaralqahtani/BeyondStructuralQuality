protected List refreshTicksHorizontal(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    List ticks = new ArrayList();
    Range range = getRange();

    double lowerBoundVal = adjustLowerBound(range.getLowerBound());
    double upperBoundVal = range.getUpperBound();

    int iBegCount = (int) Math.rint(switchedLog10(lowerBoundVal));
    int iEndCount = (int) Math.rint(switchedLog10(upperBoundVal));

    iBegCount = adjustBeginCount(iBegCount, iEndCount, lowerBoundVal);

    boolean zeroTickFlag = false;
    for (int i = iBegCount; i <= iEndCount; i++) {
        for (int j = 0; j < 10; ++j) {
            double currentTickValue = calculateCurrentTickValue(i, j, zeroTickFlag);
            String tickLabel = generateTickLabel(i, j, currentTickValue, upperBoundVal);

            zeroTickFlag = adjustZeroTickFlag(zeroTickFlag, currentTickValue, lowerBoundVal, upperBoundVal);

            if (currentTickValue > upperBoundVal) {
                return ticks;
            }

            if (currentTickValue >= lowerBoundVal - SMALL_LOG_VALUE) {
                ticks.add(generateTick(currentTickValue, tickLabel, edge));
            }
        }
    }
    return ticks;
}

private double adjustLowerBound(double lowerBoundVal) {
    if (this.smallLogFlag && lowerBoundVal < SMALL_LOG_VALUE) {
        lowerBoundVal = SMALL_LOG_VALUE;
    }
    return lowerBoundVal;
}

private int adjustBeginCount(int iBegCount, int iEndCount, double lowerBoundVal) {
    if (iBegCount == iEndCount && iBegCount > 0 && Math.pow(10, iBegCount) > lowerBoundVal) {
        --iBegCount;
    }
    return iBegCount;
}

private double calculateCurrentTickValue(int i, int j, boolean zeroTickFlag) {
    double currentTickValue;
    if (this.smallLogFlag) {
        currentTickValue = Math.pow(10, i) + (Math.pow(10, i) * j);
    } else {
        if (zeroTickFlag) {
            --j;
        }
        currentTickValue = (i >= 0) ? Math.pow(10, i) + (Math.pow(10, i) * j)
                : -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
    }
    return currentTickValue;
}

private String generateTickLabel(int i, int j, double currentTickValue, double upperBoundVal) {
    String tickLabel;
    if (this.smallLogFlag) {
        tickLabel = generateSmallLogTickLabel(i, j, currentTickValue, upperBoundVal);
    } else {
        tickLabel = generateRegularTickLabel(i, j, currentTickValue, upperBoundVal);
    }
    return tickLabel;
}

private String generateSmallLogTickLabel(int i, int j, double currentTickValue, double upperBoundVal) {
    String tickLabel;
    if (this.expTickLabelsFlag || (i < 0 && currentTickValue > 0.0 && currentTickValue < 1.0)) {
        tickLabel = (j == 0 || (i > -4 && j < 2) || currentTickValue >= upperBoundVal)
                ? makeTickLabel(currentTickValue, true) : "";
    } else {
        tickLabel = (j < 1 || (i < 1 && j < 5) || (j < 4 - i) || currentTickValue >= upperBoundVal)
                ? makeTickLabel(currentTickValue) : "";
    }
    return tickLabel;
}

private String generateRegularTickLabel(int i, int j, double currentTickValue, double upperBoundVal) {
    return ((this.expTickLabelsFlag && j < 2) || j < 1 || (i < 1 && j < 5) || (j < 4 - i)
            || currentTickValue >= upperBoundVal) ? makeTickLabel(currentTickValue) : "";
}

private boolean adjustZeroTickFlag(boolean zeroTickFlag, double currentTickValue, double lowerBoundVal, double upperBoundVal) {
    if (!this.smallLogFlag) {
        if (!zeroTickFlag) {
            if (Math.abs(currentTickValue - 1.0) < 0.0001 && lowerBoundVal <= 0.0 && upperBoundVal >= 0.0) {
                currentTickValue = 0.0;
                zeroTickFlag = true;
            }
        } else {
            zeroTickFlag = false;
        }
    }
    return zeroTickFlag;
}

private Tick generateTick(double currentTickValue, String tickLabel, RectangleEdge edge) {
    TextAnchor anchor;
    TextAnchor rotationAnchor;
    double angle = 0.0;

    if (isVerticalTickLabels()) {
        anchor = TextAnchor.CENTER_RIGHT;
        rotationAnchor = TextAnchor.CENTER_RIGHT;
        angle = (edge == RectangleEdge.TOP) ? Math.PI / 2.0 : -Math.PI / 2.0;
    } else {
        anchor = (edge == RectangleEdge.TOP) ? TextAnchor.BOTTOM_CENTER : TextAnchor.TOP_CENTER;
        rotationAnchor = anchor;
    }

    return new NumberTick(new Double(currentTickValue), tickLabel, anchor, rotationAnchor, angle);
}