protected List<NumberTick> refreshTicksHorizontal(Graphics2D g2,
                                          Rectangle2D dataArea,
                                          RectangleEdge edge) {
    List<NumberTick> ticks = new ArrayList<>();
    Range range = getRange();

    double lowerBoundVal = adjustLowerBound(range.getLowerBound());
    double upperBoundVal = range.getUpperBound();

    int iBegCount = (int) Math.rint(switchedLog10(lowerBoundVal));
    int iEndCount = (int) Math.rint(switchedLog10(upperBoundVal));

    adjustBeginCount(iBegCount, lowerBoundVal);

    boolean zeroTickFlag = false;
    for (int i = iBegCount; i <= iEndCount; i++) {
        for (int j = 0; j < 10; ++j) {
            double currentTickValue = calculateCurrentTickValue(i, j);
            String tickLabel = generateTickLabel(i, j, currentTickValue, upperBoundVal);

            if (currentTickValue > upperBoundVal) {
                return ticks;
            }

            if (currentTickValue >= lowerBoundVal - SMALL_LOG_VALUE) {
                ticks.add(createTick(currentTickValue, tickLabel, edge));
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

private void adjustBeginCount(int iBegCount, double lowerBoundVal) {
    if (iBegCount > 0 && Math.pow(10, iBegCount) > lowerBoundVal) {
        --iBegCount;
    }
}

private double calculateCurrentTickValue(int i, int j) {
    return this.smallLogFlag ? calculateSmallLogTickValue(i, j) : calculateRegularTickValue(i, j);
}

private double calculateSmallLogTickValue(int i, int j) {
    return Math.pow(10, i) + (Math.pow(10, i) * j);
}

private double calculateRegularTickValue(int i, int j) {
    return (i >= 0) ? Math.pow(10, i) + (Math.pow(10, i) * j) : -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
}

private String generateTickLabel(int i, int j, double currentTickValue, double upperBoundVal) {
    return this.smallLogFlag ? generateSmallLogTickLabel(i, j, currentTickValue, upperBoundVal) : generateRegularTickLabel(i, j, currentTickValue, upperBoundVal);
}

private String generateSmallLogTickLabel(int i, int j, double currentTickValue, double upperBoundVal) {
    if (this.expTickLabelsFlag || (i < 0 && currentTickValue > 0.0 && currentTickValue < 1.0)) {
        return generateExpTickLabel(i, j, currentTickValue, upperBoundVal);
    } else {
        return generateRegularTickLabel(i, j, currentTickValue, upperBoundVal);
    }
}

private String generateExpTickLabel(int i, int j, double currentTickValue, double upperBoundVal) {
    if (j == 0 || (i > -4 && j < 2) || currentTickValue >= upperBoundVal) {
        this.numberFormatterObj.setMaximumFractionDigits(-i);
        return makeTickLabel(currentTickValue, true);
    } else {
        return "";
    }
}

private String generateRegularTickLabel(int i, int j, double currentTickValue, double upperBoundVal) {
    return ((this.expTickLabelsFlag && j < 2) || j < 1 || (i < 1 && j < 5) || (j < 4 - i) || currentTickValue >= upperBoundVal) ? makeTickLabel(currentTickValue) : "";
}

private NumberTick createTick(double currentTickValue, String tickLabel, RectangleEdge edge) {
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