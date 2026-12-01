protected List refreshTicksHorizontal(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    List ticks = new java.util.ArrayList();
    Range range = getRange();

    double lowerBoundVal = adjustLowerBound(range.getLowerBound());
    double upperBoundVal = range.getUpperBound();

    int iBegCount = (int) Math.rint(switchedLog10(lowerBoundVal));
    int iEndCount = (int) Math.rint(switchedLog10(upperBoundVal));

    if (shouldDecrementBeginCount(iBegCount, lowerBoundVal)) {
        iBegCount--;
    }

    boolean zeroTickFlag = false;
    for (int i = iBegCount; i <= iEndCount; i++) {
        for (int j = 0; j < 10; j++) {
            double currentTickValue = calculateCurrentTickValue(i, j, zeroTickFlag, lowerBoundVal, upperBoundVal);
            zeroTickFlag = updateZeroTickFlag(zeroTickFlag, currentTickValue, lowerBoundVal, upperBoundVal);

            if (currentTickValue > upperBoundVal) {
                return ticks;
            }

            if (currentTickValue >= lowerBoundVal - SMALL_LOG_VALUE) {
                String tickLabel = generateTickLabel(i, j, currentTickValue, upperBoundVal);
                ticks.add(createTick(currentTickValue, tickLabel, edge));
            }
        }
    }
    return ticks;
}

private double adjustLowerBound(double lowerBoundVal) {
    if (this.smallLogFlag && lowerBoundVal < SMALL_LOG_VALUE) {
        return SMALL_LOG_VALUE;
    }
    return lowerBoundVal;
}

private boolean shouldDecrementBeginCount(int iBegCount, double lowerBoundVal) {
    return iBegCount > 0 && Math.pow(10, iBegCount) > lowerBoundVal;
}

private double calculateCurrentTickValue(int i, int j, boolean zeroTickFlag, double lowerBoundVal, double upperBoundVal) {
    if (this.smallLogFlag) {
        return Math.pow(10, i) + (Math.pow(10, i) * j);
    }
    if (zeroTickFlag) {
        j--;
    }
    double currentTickValue = (i >= 0)
            ? Math.pow(10, i) + (Math.pow(10, i) * j)
            : -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));

    if (!zeroTickFlag && Math.abs(currentTickValue - 1.0) < 0.0001
            && lowerBoundVal <= 0.0 && upperBoundVal >= 0.0) {
        return 0.0;
    }
    return currentTickValue;
}

private boolean updateZeroTickFlag(boolean zeroTickFlag, double currentTickValue, double lowerBoundVal, double upperBoundVal) {
    if (!zeroTickFlag && currentTickValue == 0.0) {
        return true;
    }
    return false;
}

private String generateTickLabel(int i, int j, double currentTickValue, double upperBoundVal) {
    if (this.smallLogFlag) {
        return generateSmallLogTickLabel(i, j, currentTickValue, upperBoundVal);
    }
    return generateStandardTickLabel(i, j, currentTickValue, upperBoundVal);
}

private String generateSmallLogTickLabel(int i, int j, double currentTickValue, double upperBoundVal) {
    if (this.expTickLabelsFlag || (i < 0 && currentTickValue > 0.0 && currentTickValue < 1.0)) {
        if (j == 0 || (i > -4 && j < 2) || currentTickValue >= upperBoundVal) {
            this.numberFormatterObj.setMaximumFractionDigits(-i);
            return makeTickLabel(currentTickValue, true);
        }
        return "";
    }
    return (j < 1 || (i < 1 && j < 5) || (j < 4 - i) || currentTickValue >= upperBoundVal)
            ? makeTickLabel(currentTickValue) : "";
}

private String generateStandardTickLabel(int i, int j, double currentTickValue, double upperBoundVal) {
    return ((this.expTickLabelsFlag && j < 2) || j < 1 || (i < 1 && j < 5) || (j < 4 - i) || currentTickValue >= upperBoundVal)
            ? makeTickLabel(currentTickValue) : "";
}

private Tick createTick(double currentTickValue, String tickLabel, RectangleEdge edge) {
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

    return new NumberTick(currentTickValue, tickLabel, anchor, rotationAnchor, angle);
}