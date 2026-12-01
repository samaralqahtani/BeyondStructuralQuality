protected List refreshTicksHorizontal(Graphics2D g2,
                                      Rectangle2D dataArea,
                                      RectangleEdge edge) {
    Range range = getRange();
    double lowerBound = range.getLowerBound();
    double upperBound = range.getUpperBound();

    if (this.smallLogFlag && lowerBound < SMALL_LOG_VALUE) {
        lowerBound = SMALL_LOG_VALUE;
    }

    int beginExponent = (int) Math.rint(switchedLog10(lowerBound));
    int endExponent = (int) Math.rint(switchedLog10(upperBound));

    if (beginExponent == endExponent
            && beginExponent > 0
            && Math.pow(10.0, beginExponent) > lowerBound) {
        beginExponent--;
    }

    if (this.smallLogFlag) {
        return createSmallLogTicks(lowerBound, upperBound, beginExponent,
                endExponent, edge);
    }

    return createSignedLogTicks(lowerBound, upperBound, beginExponent,
            endExponent, edge);
}

private List createSmallLogTicks(double lowerBound,
                                 double upperBound,
                                 int beginExponent,
                                 int endExponent,
                                 RectangleEdge edge) {
    List ticks = new java.util.ArrayList();

    for (int i = beginExponent; i <= endExponent; i++) {
        double base = Math.pow(10.0, i);

        for (int j = 0; j < 10; j++) {
            double tickValue = base + base * j;

            if (tickValue > upperBound) {
                return ticks;
            }

            String tickLabel = createSmallLogTickLabel(
                    tickValue, upperBound, i, j);
            addHorizontalTick(ticks, tickValue, tickLabel, lowerBound, edge);
        }
    }

    return ticks;
}

private String createSmallLogTickLabel(double tickValue,
                                       double upperBound,
                                       int exponent,
                                       int tickIndex) {
    boolean useFormattedLabel = this.expTickLabelsFlag
            || (exponent < 0 && tickValue > 0.0 && tickValue < 1.0);

    if (useFormattedLabel) {
        boolean showLabel = tickIndex == 0
                || (exponent > -4 && tickIndex < 2)
                || tickValue >= upperBound;

        if (!showLabel) {
            return "";
        }

        this.numberFormatterObj.setMaximumFractionDigits(-exponent);
        return makeTickLabel(tickValue, true);
    }

    boolean showLabel = tickIndex < 1
            || (exponent < 1 && tickIndex < 5)
            || tickIndex < 4 - exponent
            || tickValue >= upperBound;

    return showLabel ? makeTickLabel(tickValue) : "";
}

private List createSignedLogTicks(double lowerBound,
                                  double upperBound,
                                  int beginExponent,
                                  int endExponent,
                                  RectangleEdge edge) {
    List ticks = new java.util.ArrayList();
    boolean zeroTickPending = false;

    for (int i = beginExponent; i <= endExponent; i++) {
        for (int j = 0; j < 10; j++) {
            if (zeroTickPending) {
                j--;
            }

            double tickValue = calculateSignedTickValue(i, j);

            if (!zeroTickPending && shouldInsertZeroTick(
                    tickValue, lowerBound, upperBound)) {
                tickValue = 0.0;
                zeroTickPending = true;
            }
            else if (zeroTickPending) {
                zeroTickPending = false;
            }

            if (tickValue > upperBound) {
                return ticks;
            }

            String tickLabel = createSignedLogTickLabel(
                    tickValue, upperBound, i, j);
            addHorizontalTick(ticks, tickValue, tickLabel, lowerBound, edge);
        }
    }

    return ticks;
}

private double calculateSignedTickValue(int exponent, int tickIndex) {
    if (exponent >= 0) {
        double base = Math.pow(10.0, exponent);
        return base + base * tickIndex;
    }

    double base = Math.pow(10.0, -exponent);
    return -(base - Math.pow(10.0, -exponent - 1) * tickIndex);
}

private boolean shouldInsertZeroTick(double tickValue,
                                     double lowerBound,
                                     double upperBound) {
    return Math.abs(tickValue - 1.0) < 0.0001
            && lowerBound <= 0.0
            && upperBound >= 0.0;
}

private String createSignedLogTickLabel(double tickValue,
                                        double upperBound,
                                        int exponent,
                                        int tickIndex) {
    boolean showLabel = (this.expTickLabelsFlag && tickIndex < 2)
            || tickIndex < 1
            || (exponent < 1 && tickIndex < 5)
            || tickIndex < 4 - exponent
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

    boolean topEdge = edge == RectangleEdge.TOP;
    TextAnchor anchor;
    TextAnchor rotationAnchor;
    double angle = 0.0;

    if (isVerticalTickLabels()) {
        anchor = TextAnchor.CENTER_RIGHT;
        rotationAnchor = TextAnchor.CENTER_RIGHT;
        angle = topEdge ? Math.PI / 2.0 : -Math.PI / 2.0;
    }
    else {
        anchor = topEdge
                ? TextAnchor.BOTTOM_CENTER
                : TextAnchor.TOP_CENTER;
        rotationAnchor = anchor;
    }

    Tick tick = new NumberTick(new Double(tickValue), tickLabel,
            anchor, rotationAnchor, angle);
    ticks.add(tick);
}