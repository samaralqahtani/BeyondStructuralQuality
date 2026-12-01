protected List refreshTicksHorizontal(Graphics2D g2,
                                      Rectangle2D dataArea,
                                      RectangleEdge edge) {
    List ticks = new java.util.ArrayList();
    Range range = getRange();
    double lowerBound = getLogarithmicLowerBound(range);
    double upperBound = range.getUpperBound();

    int startExponent = (int) Math.rint(switchedLog10(lowerBound));
    int endExponent = (int) Math.rint(switchedLog10(upperBound));

    if (shouldIncludePreviousExponent(startExponent, endExponent,
            lowerBound)) {
        startExponent--;
    }

    for (int exponent = startExponent;
            exponent <= endExponent; exponent++) {
        boolean upperBoundExceeded;
        if (this.smallLogFlag) {
            upperBoundExceeded = addSmallLogTicks(ticks, exponent,
                    lowerBound, upperBound, edge);
        }
        else {
            upperBoundExceeded = addAdjustedLogTicks(ticks, exponent,
                    lowerBound, upperBound, edge);
        }

        if (upperBoundExceeded) {
            break;
        }
    }

    return ticks;
}

private double getLogarithmicLowerBound(Range range) {
    double lowerBound = range.getLowerBound();
    if (this.smallLogFlag && lowerBound < SMALL_LOG_VALUE) {
        return SMALL_LOG_VALUE;
    }
    return lowerBound;
}

private boolean shouldIncludePreviousExponent(int startExponent,
                                              int endExponent,
                                              double lowerBound) {
    return startExponent == endExponent
            && startExponent > 0
            && Math.pow(10, startExponent) > lowerBound;
}

private boolean addSmallLogTicks(List ticks,
                                 int exponent,
                                 double lowerBound,
                                 double upperBound,
                                 RectangleEdge edge) {
    double power = Math.pow(10, exponent);

    for (int index = 0; index < 10; index++) {
        double tickValue = power + power * index;
        String tickLabel = createSmallLogTickLabel(
                tickValue, exponent, index, upperBound);

        if (tickValue > upperBound) {
            return true;
        }

        addHorizontalTick(ticks, tickValue, tickLabel, lowerBound, edge);
    }

    return false;
}

private String createSmallLogTickLabel(double tickValue,
                                       int exponent,
                                       int index,
                                       double upperBound) {
    boolean fractionalValue = exponent < 0
            && tickValue > 0.0
            && tickValue < 1.0;

    if (this.expTickLabelsFlag || fractionalValue) {
        boolean showLabel = index == 0
                || (exponent > -4 && index < 2)
                || tickValue >= upperBound;

        if (showLabel) {
            this.numberFormatterObj.setMaximumFractionDigits(-exponent);
            return makeTickLabel(tickValue, true);
        }
        return "";
    }

    boolean showLabel = index < 1
            || (exponent < 1 && index < 5)
            || index < 4 - exponent
            || tickValue >= upperBound;

    return showLabel ? makeTickLabel(tickValue) : "";
}

private boolean addAdjustedLogTicks(List ticks,
                                    int exponent,
                                    double lowerBound,
                                    double upperBound,
                                    RectangleEdge edge) {
    boolean zeroTickPending = false;

    for (int index = 0; index < 10; index++) {
        if (zeroTickPending) {
            index--;
        }

        double tickValue = calculateAdjustedTickValue(exponent, index);

        if (!zeroTickPending && shouldInsertZeroTick(
                tickValue, lowerBound, upperBound)) {
            tickValue = 0.0;
            zeroTickPending = true;
        }
        else if (zeroTickPending) {
            zeroTickPending = false;
        }

        String tickLabel = createAdjustedLogTickLabel(
                tickValue, exponent, index, upperBound);

        if (tickValue > upperBound) {
            return true;
        }

        addHorizontalTick(ticks, tickValue, tickLabel, lowerBound, edge);
    }

    return false;
}

private double calculateAdjustedTickValue(int exponent, int index) {
    if (exponent >= 0) {
        double power = Math.pow(10, exponent);
        return power + power * index;
    }

    double power = Math.pow(10, -exponent);
    double increment = Math.pow(10, -exponent - 1);
    return -(power - increment * index);
}

private boolean shouldInsertZeroTick(double tickValue,
                                     double lowerBound,
                                     double upperBound) {
    return Math.abs(tickValue - 1.0) < 0.0001
            && lowerBound <= 0.0
            && upperBound >= 0.0;
}

private String createAdjustedLogTickLabel(double tickValue,
                                          int exponent,
                                          int index,
                                          double upperBound) {
    boolean showLabel = (this.expTickLabelsFlag && index < 2)
            || index < 1
            || (exponent < 1 && index < 5)
            || index < 4 - exponent
            || tickValue >= upperBound;

    return showLabel ? makeTickLabel(tickValue) : "";
}

private void addHorizontalTick(List ticks,
                               double tickValue,
                               String tickLabel,
                               double lowerBound,
                               RectangleEdge edge) {
    if (tickValue < lowerBound - SMALL_LOG_VALUE) {
        return;
    }

    TextAnchor anchor;
    TextAnchor rotationAnchor;
    double angle = 0.0;

    if (isVerticalTickLabels()) {
        anchor = TextAnchor.CENTER_RIGHT;
        rotationAnchor = TextAnchor.CENTER_RIGHT;
        angle = edge == RectangleEdge.TOP
                ? Math.PI / 2.0 : -Math.PI / 2.0;
    }
    else if (edge == RectangleEdge.TOP) {
        anchor = TextAnchor.BOTTOM_CENTER;
        rotationAnchor = TextAnchor.BOTTOM_CENTER;
    }
    else {
        anchor = TextAnchor.TOP_CENTER;
        rotationAnchor = TextAnchor.TOP_CENTER;
    }

    ticks.add(new NumberTick(new Double(tickValue), tickLabel,
            anchor, rotationAnchor, angle));
}