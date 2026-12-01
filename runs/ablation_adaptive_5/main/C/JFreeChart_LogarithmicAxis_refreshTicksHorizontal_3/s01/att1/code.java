protected List refreshTicksHorizontal(Graphics2D g2,
                                      Rectangle2D dataArea,
                                      RectangleEdge edge) {
    List ticks = new java.util.ArrayList();
    Range range = getRange();

    double lowerBound = range.getLowerBound();
    if (this.smallLogFlag && lowerBound < SMALL_LOG_VALUE) {
        lowerBound = SMALL_LOG_VALUE;
    }

    double upperBound = range.getUpperBound();
    int startExponent = (int) Math.rint(switchedLog10(lowerBound));
    int endExponent = (int) Math.rint(switchedLog10(upperBound));

    if (startExponent == endExponent
            && startExponent > 0
            && Math.pow(10, startExponent) > lowerBound) {
        startExponent--;
    }

    if (this.smallLogFlag) {
        return createSmallLogTicks(ticks, lowerBound, upperBound,
                startExponent, endExponent, edge);
    }

    return createStandardLogTicks(ticks, lowerBound, upperBound,
            startExponent, endExponent, edge);
}

private List createSmallLogTicks(List ticks,
                                 double lowerBound,
                                 double upperBound,
                                 int startExponent,
                                 int endExponent,
                                 RectangleEdge edge) {
    for (int exponent = startExponent;
         exponent <= endExponent;
         exponent++) {
        double power = Math.pow(10, exponent);

        for (int index = 0; index < 10; index++) {
            double tickValue = power + power * index;
            String tickLabel = createSmallLogTickLabel(
                    tickValue, exponent, index, upperBound);

            if (tickValue > upperBound) {
                return ticks;
            }

            addHorizontalTick(ticks, tickValue, tickLabel,
                    lowerBound, edge);
        }
    }
    return ticks;
}

private String createSmallLogTickLabel(double tickValue,
                                       int exponent,
                                       int index,
                                       double upperBound) {
    boolean fractionalTick = exponent < 0
            && tickValue > 0.0
            && tickValue < 1.0;

    if (this.expTickLabelsFlag || fractionalTick) {
        boolean visible = index == 0
                || (exponent > -4 && index < 2)
                || tickValue >= upperBound;

        if (!visible) {
            return "";
        }

        this.numberFormatterObj.setMaximumFractionDigits(-exponent);
        return makeTickLabel(tickValue, true);
    }

    boolean visible = index < 1
            || (exponent < 1 && index < 5)
            || index < 4 - exponent
            || tickValue >= upperBound;

    return visible ? makeTickLabel(tickValue) : "";
}

private List createStandardLogTicks(List ticks,
                                    double lowerBound,
                                    double upperBound,
                                    int startExponent,
                                    int endExponent,
                                    RectangleEdge edge) {
    boolean zeroTick = false;

    for (int exponent = startExponent;
         exponent <= endExponent;
         exponent++) {
        for (int index = 0; index < 10; index++) {
            if (zeroTick) {
                index--;
            }

            double tickValue = calculateStandardLogTickValue(
                    exponent, index);

            if (!zeroTick && isZeroTickRequired(
                    tickValue, lowerBound, upperBound)) {
                tickValue = 0.0;
                zeroTick = true;
            }
            else if (zeroTick) {
                zeroTick = false;
            }

            String tickLabel = createStandardLogTickLabel(
                    tickValue, exponent, index, upperBound);

            if (tickValue > upperBound) {
                return ticks;
            }

            addHorizontalTick(ticks, tickValue, tickLabel,
                    lowerBound, edge);
        }
    }
    return ticks;
}

private double calculateStandardLogTickValue(int exponent, int index) {
    if (exponent >= 0) {
        double power = Math.pow(10, exponent);
        return power + power * index;
    }

    double power = Math.pow(10, -exponent);
    double step = Math.pow(10, -exponent - 1);
    return -(power - step * index);
}

private boolean isZeroTickRequired(double tickValue,
                                   double lowerBound,
                                   double upperBound) {
    return Math.abs(tickValue - 1.0) < 0.0001
            && lowerBound <= 0.0
            && upperBound >= 0.0;
}

private String createStandardLogTickLabel(double tickValue,
                                          int exponent,
                                          int index,
                                          double upperBound) {
    boolean visible = (this.expTickLabelsFlag && index < 2)
            || index < 1
            || (exponent < 1 && index < 5)
            || index < 4 - exponent
            || tickValue >= upperBound;

    return visible ? makeTickLabel(tickValue) : "";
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
                ? Math.PI / 2.0
                : -Math.PI / 2.0;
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