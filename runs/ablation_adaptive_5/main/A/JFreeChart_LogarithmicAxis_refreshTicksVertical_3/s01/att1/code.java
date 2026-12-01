protected List refreshTicksVertical(Graphics2D g2,
                                    Rectangle2D dataArea,
                                    RectangleEdge edge) {
    List ticks = new java.util.ArrayList();
    double lowerBound = getAdjustedLowerBound();
    double upperBound = getRange().getUpperBound();

    int startExponent = (int) Math.rint(switchedLog10(lowerBound));
    int endExponent = (int) Math.rint(switchedLog10(upperBound));
    startExponent = adjustStartExponent(
            startExponent, endExponent, lowerBound);

    TickPosition position = createVerticalTickPosition(edge);

    if (this.smallLogFlag) {
        addSmallLogTicks(ticks, lowerBound, upperBound,
                startExponent, endExponent, position);
    }
    else {
        addStandardLogTicks(ticks, lowerBound, upperBound,
                startExponent, endExponent, position);
    }

    return ticks;
}

private double getAdjustedLowerBound() {
    double lowerBound = getRange().getLowerBound();
    if (this.smallLogFlag && lowerBound < SMALL_LOG_VALUE) {
        return SMALL_LOG_VALUE;
    }
    return lowerBound;
}

private int adjustStartExponent(int startExponent,
                                int endExponent,
                                double lowerBound) {
    if (startExponent == endExponent
            && startExponent > 0
            && Math.pow(10, startExponent) > lowerBound) {
        return startExponent - 1;
    }
    return startExponent;
}

private void addSmallLogTicks(List ticks,
                              double lowerBound,
                              double upperBound,
                              int startExponent,
                              int endExponent,
                              TickPosition position) {
    for (int exponent = startExponent;
         exponent <= endExponent;
         exponent++) {

        int tickCount = exponent == endExponent ? 1 : 10;
        double power = Math.pow(10, exponent);

        for (int index = 0; index < tickCount; index++) {
            double tickValue = power * (index + 1);

            if (tickValue > upperBound) {
                return;
            }

            String tickLabel = index == 0
                    ? createSmallLogTickLabel(exponent, tickValue)
                    : "";

            addTickIfVisible(
                    ticks, tickValue, tickLabel, lowerBound, position);
        }
    }
}

private void addStandardLogTicks(List ticks,
                                 double lowerBound,
                                 double upperBound,
                                 int startExponent,
                                 int endExponent,
                                 TickPosition position) {
    boolean zeroTickPending = false;

    for (int exponent = startExponent;
         exponent <= endExponent;
         exponent++) {

        int tickCount = exponent == endExponent ? 1 : 10;

        for (int index = 0; index < tickCount; index++) {
            if (zeroTickPending) {
                index--;
            }

            double tickValue = calculateStandardTickValue(exponent, index);
            String tickLabel = "";

            if (index == 0) {
                if (zeroTickPending) {
                    zeroTickPending = false;
                }
                else if (shouldInsertZeroTick(
                        exponent, startExponent, endExponent, tickValue)) {
                    tickValue = 0.0;
                    tickLabel = "0";
                    zeroTickPending = true;
                }
                else {
                    tickLabel = createStandardLogTickLabel(
                            exponent, tickValue);
                }
            }
            else {
                zeroTickPending = false;
            }

            if (tickValue > upperBound) {
                return;
            }

            addTickIfVisible(
                    ticks, tickValue, tickLabel, lowerBound, position);
        }
    }
}

private double calculateStandardTickValue(int exponent, int index) {
    if (exponent >= 0) {
        double power = Math.pow(10, exponent);
        return power + power * index;
    }

    double power = Math.pow(10, -exponent);
    return -(power - Math.pow(10, -exponent - 1) * index);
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

    NumberFormat format = getNumberFormatOverride();
    if (format != null) {
        return format.format(tickValue);
    }

    if (exponent >= 0) {
        return Long.toString((long) Math.rint(tickValue));
    }

    this.numberFormatterObj.setMaximumFractionDigits(-exponent);
    return this.numberFormatterObj.format(tickValue);
}

private String createStandardLogTickLabel(int exponent, double tickValue) {
    String sign = exponent < 0 ? "-" : "";
    int absoluteExponent = Math.abs(exponent);

    if (this.log10TickLabelsFlag) {
        return sign + "10^" + absoluteExponent;
    }
    if (this.expTickLabelsFlag) {
        return sign + "1e" + absoluteExponent;
    }

    NumberFormat format = getNumberFormatOverride();
    if (format != null) {
        return format.format(tickValue);
    }
    return Long.toString((long) Math.rint(tickValue));
}

private void addTickIfVisible(List ticks,
                              double tickValue,
                              String tickLabel,
                              double lowerBound,
                              TickPosition position) {
    if (tickValue < lowerBound - SMALL_LOG_VALUE) {
        return;
    }

    ticks.add(new NumberTick(
            Double.valueOf(tickValue),
            tickLabel,
            position.anchor,
            position.rotationAnchor,
            position.angle));
}

private TickPosition createVerticalTickPosition(RectangleEdge edge) {
    if (isVerticalTickLabels()) {
        double angle = edge == RectangleEdge.LEFT
                ? -Math.PI / 2.0
                : Math.PI / 2.0;
        return new TickPosition(
                TextAnchor.BOTTOM_CENTER,
                TextAnchor.BOTTOM_CENTER,
                angle);
    }

    TextAnchor anchor = edge == RectangleEdge.LEFT
            ? TextAnchor.CENTER_RIGHT
            : TextAnchor.CENTER_LEFT;
    return new TickPosition(anchor, anchor, 0.0);
}

private static final class TickPosition {
    private final TextAnchor anchor;
    private final TextAnchor rotationAnchor;
    private final double angle;

    private TickPosition(TextAnchor anchor,
                         TextAnchor rotationAnchor,
                         double angle) {
        this.anchor = anchor;
        this.rotationAnchor = rotationAnchor;
        this.angle = angle;
    }
}