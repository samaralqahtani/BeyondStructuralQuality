protected List refreshTicksHorizontal(Graphics2D g2,
                                      Rectangle2D dataArea,
                                      RectangleEdge edge) {
    List ticks = new java.util.ArrayList();
    Range range = getRange();

    double lowerBound = adjustedLowerBound(range.getLowerBound());
    double upperBound = range.getUpperBound();
    int startExponent = calculateStartExponent(lowerBound, upperBound);
    int endExponent = (int) Math.rint(switchedLog10(upperBound));

    if (this.smallLogFlag) {
        addSmallLogTicks(ticks, lowerBound, upperBound,
                startExponent, endExponent, edge);
    } else {
        addStandardLogTicks(ticks, lowerBound, upperBound,
                startExponent, endExponent, edge);
    }

    return ticks;
}

private double adjustedLowerBound(double lowerBound) {
    if (this.smallLogFlag && lowerBound < SMALL_LOG_VALUE) {
        return SMALL_LOG_VALUE;
    }
    return lowerBound;
}

private int calculateStartExponent(double lowerBound, double upperBound) {
    int startExponent = (int) Math.rint(switchedLog10(lowerBound));
    int endExponent = (int) Math.rint(switchedLog10(upperBound));

    if (startExponent == endExponent
            && startExponent > 0
            && Math.pow(10, startExponent) > lowerBound) {
        startExponent--;
    }

    return startExponent;
}

private void addSmallLogTicks(List ticks,
                              double lowerBound,
                              double upperBound,
                              int startExponent,
                              int endExponent,
                              RectangleEdge edge) {
    for (int exponent = startExponent; exponent <= endExponent; exponent++) {
        double baseValue = Math.pow(10, exponent);

        for (int index = 0; index < 10; index++) {
            double tickValue = baseValue * (index + 1);

            if (tickValue > upperBound) {
                return;
            }

            String label = createSmallLogTickLabel(
                    tickValue, exponent, index, upperBound);
            addTickIfVisible(
                    ticks, tickValue, label, lowerBound, edge);
        }
    }
}

private String createSmallLogTickLabel(double tickValue,
                                       int exponent,
                                       int index,
                                       double upperBound) {
    boolean requiresSparseLabeling = this.expTickLabelsFlag
            || (exponent < 0 && tickValue > 0.0 && tickValue < 1.0);

    if (requiresSparseLabeling) {
        boolean showLabel = index == 0
                || (exponent > -4 && index < 2)
                || tickValue >= upperBound;

        if (!showLabel) {
            return "";
        }

        this.numberFormatterObj.setMaximumFractionDigits(-exponent);
        return makeTickLabel(tickValue, true);
    }

    boolean showLabel = index < 1
            || (exponent < 1 && index < 5)
            || index < 4 - exponent
            || tickValue >= upperBound;

    return showLabel ? makeTickLabel(tickValue) : "";
}

private void addStandardLogTicks(List ticks,
                                 double lowerBound,
                                 double upperBound,
                                 int startExponent,
                                 int endExponent,
                                 RectangleEdge edge) {
    boolean zeroTickPending = false;

    for (int exponent = startExponent; exponent <= endExponent; exponent++) {
        for (int index = 0; index < 10; index++) {
            if (zeroTickPending) {
                index--;
            }

            double tickValue = calculateStandardTickValue(exponent, index);

            if (zeroTickPending) {
                zeroTickPending = false;
            } else if (isZeroTickRequired(
                    tickValue, lowerBound, upperBound)) {
                tickValue = 0.0;
                zeroTickPending = true;
            }

            if (tickValue > upperBound) {
                return;
            }

            String label = createStandardTickLabel(
                    tickValue, exponent, index, upperBound);
            addTickIfVisible(
                    ticks, tickValue, label, lowerBound, edge);
        }
    }
}

private double calculateStandardTickValue(int exponent, int index) {
    if (exponent >= 0) {
        return Math.pow(10, exponent) * (index + 1);
    }

    double baseValue = Math.pow(10, -exponent);
    double increment = Math.pow(10, -exponent - 1);
    return -(baseValue - increment * index);
}

private boolean isZeroTickRequired(double tickValue,
                                   double lowerBound,
                                   double upperBound) {
    return Math.abs(tickValue - 1.0) < 0.0001
            && lowerBound <= 0.0
            && upperBound >= 0.0;
}

private String createStandardTickLabel(double tickValue,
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

private void addTickIfVisible(List ticks,
                              double tickValue,
                              String label,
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
                ? Math.PI / 2.0
                : -Math.PI / 2.0;
    } else {
        anchor = edge == RectangleEdge.TOP
                ? TextAnchor.BOTTOM_CENTER
                : TextAnchor.TOP_CENTER;
        rotationAnchor = anchor;
    }

    ticks.add(new NumberTick(
            Double.valueOf(tickValue),
            label,
            anchor,
            rotationAnchor,
            angle));
}