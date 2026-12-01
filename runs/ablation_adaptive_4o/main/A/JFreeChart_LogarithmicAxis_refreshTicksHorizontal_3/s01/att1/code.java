protected List<NumberTick> refreshTicksHorizontal(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    List<NumberTick> ticks = new ArrayList<>();
    Range range = getRange();
    double lowerBoundVal = adjustLowerBound(range.getLowerBound());
    double upperBoundVal = range.getUpperBound();

    int iBegCount = calculateLog10Bound(lowerBoundVal);
    int iEndCount = calculateLog10Bound(upperBoundVal);
    iBegCount = adjustSingleTickRange(iBegCount, iEndCount, lowerBoundVal);

    boolean zeroTickFlag = false;
    for (int i = iBegCount; i <= iEndCount; i++) {
        for (int j = 0; j < 10; j++) {
            double currentTickValue = calculateTickValue(i, j, zeroTickFlag, lowerBoundVal, upperBoundVal);
            if (currentTickValue == 0.0) zeroTickFlag = !zeroTickFlag;

            if (currentTickValue > upperBoundVal) return ticks;
            if (currentTickValue >= lowerBoundVal - SMALL_LOG_VALUE) {
                String tickLabel = generateTickLabel(i, j, currentTickValue, upperBoundVal);
                if (!tickLabel.isEmpty()) {
                    ticks.add(createTick(currentTickValue, tickLabel, edge));
                }
            }
        }
    }
    return ticks;
}

private double adjustLowerBound(double lowerBoundVal) {
    return (this.smallLogFlag && lowerBoundVal < SMALL_LOG_VALUE) ? SMALL_LOG_VALUE : lowerBoundVal;
}

private int calculateLog10Bound(double value) {
    return (int) Math.rint(switchedLog10(value));
}

private int adjustSingleTickRange(int iBegCount, int iEndCount, double lowerBoundVal) {
    if (iBegCount == iEndCount && iBegCount > 0 && Math.pow(10, iBegCount) > lowerBoundVal) {
        iBegCount--;
    }
    return iBegCount;
}

private double calculateTickValue(int i, int j, boolean zeroTickFlag, double lowerBoundVal, double upperBoundVal) {
    if (this.smallLogFlag) {
        return Math.pow(10, i) + (Math.pow(10, i) * j);
    } else {
        if (zeroTickFlag) j--;
        double tickValue = (i >= 0) ? Math.pow(10, i) + (Math.pow(10, i) * j)
                : -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
        if (!zeroTickFlag && Math.abs(tickValue - 1.0) < 0.0001 && lowerBoundVal <= 0.0 && upperBoundVal >= 0.0) {
            return 0.0;
        }
        return tickValue;
    }
}

private String generateTickLabel(int i, int j, double currentTickValue, double upperBoundVal) {
    if (this.smallLogFlag) {
        if (this.expTickLabelsFlag || (i < 0 && currentTickValue > 0.0 && currentTickValue < 1.0)) {
            if (j == 0 || (i > -4 && j < 2) || currentTickValue >= upperBoundVal) {
                this.numberFormatterObj.setMaximumFractionDigits(-i);
                return makeTickLabel(currentTickValue, true);
            }
        } else {
            if (j < 1 || (i < 1 && j < 5) || (j < 4 - i) || currentTickValue >= upperBoundVal) {
                return makeTickLabel(currentTickValue);
            }
        }
    } else {
        if ((this.expTickLabelsFlag && j < 2) || j < 1 || (i < 1 && j < 5) || (j < 4 - i) || currentTickValue >= upperBoundVal) {
            return makeTickLabel(currentTickValue);
        }
    }
    return "";
}

private NumberTick createTick(double value, String label, RectangleEdge edge) {
    TextAnchor anchor = isVerticalTickLabels() ? TextAnchor.CENTER_RIGHT : (edge == RectangleEdge.TOP ? TextAnchor.BOTTOM_CENTER : TextAnchor.TOP_CENTER);
    TextAnchor rotationAnchor = anchor;
    double angle = isVerticalTickLabels() ? (edge == RectangleEdge.TOP ? Math.PI / 2.0 : -Math.PI / 2.0) : 0.0;
    return new NumberTick(value, label, anchor, rotationAnchor, angle);
}