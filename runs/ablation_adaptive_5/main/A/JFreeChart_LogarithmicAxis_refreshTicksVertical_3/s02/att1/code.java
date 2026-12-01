protected List refreshTicksVertical(Graphics2D g2,
                                    Rectangle2D dataArea,
                                    RectangleEdge edge) {
    double lowerBound = getRange().getLowerBound();
    if (this.smallLogFlag && lowerBound < SMALL_LOG_VALUE) {
        lowerBound = SMALL_LOG_VALUE;
    }

    double upperBound = getRange().getUpperBound();
    int startExponent = (int) Math.rint(switchedLog10(lowerBound));
    int endExponent = (int) Math.rint(switchedLog10(upperBound));

    if (startExponent == endExponent
            && startExponent > 0
            && Math.pow(10, startExponent) > lowerBound) {
        startExponent--;
    }

    TextAnchor anchor;
    TextAnchor rotationAnchor;
    double angle;

    if (isVerticalTickLabels()) {
        anchor = TextAnchor.BOTTOM_CENTER;
        rotationAnchor = TextAnchor.BOTTOM_CENTER;
        angle = edge == RectangleEdge.LEFT
                ? -Math.PI / 2.0
                : Math.PI / 2.0;
    }
    else {
        anchor = edge == RectangleEdge.LEFT
                ? TextAnchor.CENTER_RIGHT
                : TextAnchor.CENTER_LEFT;
        rotationAnchor = anchor;
        angle = 0.0;
    }

    if (this.smallLogFlag) {
        return createSmallLogTicks(lowerBound, upperBound,
                startExponent, endExponent, anchor, rotationAnchor, angle);
    }

    return createLogTicks(lowerBound, upperBound,
            startExponent, endExponent, anchor, rotationAnchor, angle);
}

private List createSmallLogTicks(double lowerBound,
                                 double upperBound,
                                 int startExponent,
                                 int endExponent,
                                 TextAnchor anchor,
                                 TextAnchor rotationAnchor,
                                 double angle) {
    List ticks = new java.util.ArrayList();

    for (int exponent = startExponent;
         exponent <= endExponent;
         exponent++) {

        double power = Math.pow(10, exponent);
        int tickCount = exponent == endExponent ? 1 : 10;

        for (int index = 0; index < tickCount; index++) {
            double tickValue = power * (index + 1);

            if (tickValue > upperBound) {
                return ticks;
            }

            String label = index == 0
                    ? createSmallLogTickLabel(exponent, tickValue)
                    : "";

            addTickIfVisible(ticks, tickValue, label, lowerBound,
                    anchor, rotationAnchor, angle);
        }
    }

    return ticks;
}

private List createLogTicks(double lowerBound,
                            double upperBound,
                            int startExponent,
                            int endExponent,
                            TextAnchor anchor,
                            TextAnchor rotationAnchor,
                            double angle) {
    List ticks = new java.util.ArrayList();
    boolean zeroTickPending = false;

    for (int exponent = startExponent;
         exponent <= endExponent;
         exponent++) {

        int tickCount = exponent == endExponent ? 1 : 10;

        for (int index = 0; index < tickCount; index++) {
            if (zeroTickPending) {
                index--;
            }

            double tickValue = calculateLogTickValue(exponent, index);
            String label = "";

            if (index == 0) {
                if (zeroTickPending) {
                    zeroTickPending = false;
                }
                else if (shouldInsertZeroTick(
                        exponent, startExponent, endExponent, tickValue)) {
                    tickValue = 0.0;
                    label = "0";
                    zeroTickPending = true;
                }
                else {
                    label = createLogTickLabel(exponent, tickValue);
                }
            }
            else {
                zeroTickPending = false;
            }

            if (tickValue > upperBound) {
                return ticks;
            }

            addTickIfVisible(ticks, tickValue, label, lowerBound,
                    anchor, rotationAnchor, angle);
        }
    }

    return ticks;
}

private double calculateLogTickValue(int exponent, int index) {
    if (exponent >= 0) {
        double power = Math.pow(10, exponent);
        return power * (index + 1);
    }

    double power = Math.pow(10, -exponent);
    double step = Math.pow(10, -exponent - 1);
    return -(power - step * index);
}

private boolean shouldInsertZeroTick(int exponent,
                                     int startExponent,
                                     int endExponent,
                                     double tickValue) {
    return exponent > startExponent
            && exponent < endExponent
            && Math.abs(tickValue - 1.0) < 0.0001;
}

private String createSmallLogTickLabel(int exponent, double tickValue) {
    if (this.log10TickLabelsFlag) {
        return "10^" + exponent;
    }

    if (this.expTickLabelsFlag) {
        return "1e" + exponent;
    }

    if (exponent >= 0) {
        return formatIntegerTick(tickValue);
    }

    this.numberFormatterObj.setMaximumFractionDigits(-exponent);
    return this.numberFormatterObj.format(tickValue);
}

private String createLogTickLabel(int exponent, double tickValue) {
    String sign = exponent < 0 ? "-" : "";
    int absoluteExponent = Math.abs(exponent);

    if (this.log10TickLabelsFlag) {
        return sign + "10^" + absoluteExponent;
    }

    if (this.expTickLabelsFlag) {
        return sign + "1e" + absoluteExponent;
    }

    return formatIntegerTick(tickValue);
}

private String formatIntegerTick(double tickValue) {
    NumberFormat format = getNumberFormatOverride();
    if (format != null) {
        return format.format(tickValue);
    }
    return Long.toString((long) Math.rint(tickValue));
}

private void addTickIfVisible(List ticks,
                              double tickValue,
                              String label,
                              double lowerBound,
                              TextAnchor anchor,
                              TextAnchor rotationAnchor,
                              double angle) {
    if (tickValue >= lowerBound - SMALL_LOG_VALUE) {
        ticks.add(new NumberTick(Double.valueOf(tickValue), label,
                anchor, rotationAnchor, angle));
    }
}