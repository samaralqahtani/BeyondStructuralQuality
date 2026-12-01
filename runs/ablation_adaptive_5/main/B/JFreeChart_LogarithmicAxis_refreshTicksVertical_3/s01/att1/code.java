protected List refreshTicksVertical(Graphics2D g2,
                                    Rectangle2D dataArea,
                                    RectangleEdge edge) {
    List ticks = new java.util.ArrayList();
    double lowerBound = getVerticalTickLowerBound();
    double upperBound = getRange().getUpperBound();

    int startExponent = (int) Math.rint(switchedLog10(lowerBound));
    int endExponent = (int) Math.rint(switchedLog10(upperBound));
    startExponent = adjustVerticalStartExponent(
            startExponent, endExponent, lowerBound);

    boolean zeroTick = false;

    for (int exponent = startExponent;
         exponent <= endExponent;
         exponent++) {

        int tickCount = exponent == endExponent ? 1 : 10;

        for (int index = 0; index < tickCount; index++) {
            if (!this.smallLogFlag && zeroTick) {
                index--;
            }

            double tickValue = calculateVerticalTickValue(exponent, index);
            String tickLabel;

            if (this.smallLogFlag) {
                tickLabel = createSmallLogTickLabel(
                        exponent, index, tickValue);
            }
            else {
                TickLabelResult result = createTickLabel(
                        exponent, index, tickValue, zeroTick,
                        startExponent, endExponent);
                tickValue = result.value;
                tickLabel = result.label;
                zeroTick = result.zeroTick;
            }

            if (tickValue > upperBound) {
                return ticks;
            }

            if (tickValue >= lowerBound - SMALL_LOG_VALUE) {
                ticks.add(createVerticalTick(tickValue, tickLabel, edge));
            }
        }
    }

    return ticks;
}

private double getVerticalTickLowerBound() {
    double lowerBound = getRange().getLowerBound();
    if (this.smallLogFlag && lowerBound < SMALL_LOG_VALUE) {
        return SMALL_LOG_VALUE;
    }
    return lowerBound;
}

private int adjustVerticalStartExponent(int startExponent,
                                        int endExponent,
                                        double lowerBound) {
    if (startExponent == endExponent
            && startExponent > 0
            && Math.pow(10.0, startExponent) > lowerBound) {
        return startExponent - 1;
    }
    return startExponent;
}

private double calculateVerticalTickValue(int exponent, int index) {
    if (this.smallLogFlag || exponent >= 0) {
        double power = Math.pow(10.0, exponent);
        return power + power * index;
    }

    double power = Math.pow(10.0, -exponent);
    return -(power - Math.pow(10.0, -exponent - 1) * index);
}

private String createSmallLogTickLabel(int exponent,
                                       int index,
                                       double tickValue) {
    if (index != 0) {
        return "";
    }
    if (this.log10TickLabelsFlag) {
        return "10^" + exponent;
    }
    if (this.expTickLabelsFlag) {
        return "1e" + exponent;
    }
    if (exponent >= 0) {
        return formatIntegerTickValue(tickValue);
    }

    this.numberFormatterObj.setMaximumFractionDigits(-exponent);
    return this.numberFormatterObj.format(tickValue);
}

private TickLabelResult createTickLabel(int exponent,
                                        int index,
                                        double tickValue,
                                        boolean zeroTick,
                                        int startExponent,
                                        int endExponent) {
    if (index != 0) {
        return new TickLabelResult(tickValue, "", false);
    }

    if (zeroTick) {
        return new TickLabelResult(tickValue, "", false);
    }

    if (isZeroTick(exponent, tickValue, startExponent, endExponent)) {
        return new TickLabelResult(0.0, "0", true);
    }

    return new TickLabelResult(
            tickValue, createSignedLogTickLabel(exponent, tickValue), false);
}

private boolean isZeroTick(int exponent,
                           double tickValue,
                           int startExponent,
                           int endExponent) {
    return exponent > startExponent
            && exponent < endExponent
            && Math.abs(tickValue - 1.0) < 0.0001;
}

private String createSignedLogTickLabel(int exponent, double tickValue) {
    String sign = exponent < 0 ? "-" : "";
    int absoluteExponent = Math.abs(exponent);

    if (this.log10TickLabelsFlag) {
        return sign + "10^" + absoluteExponent;
    }
    if (this.expTickLabelsFlag) {
        return sign + "1e" + absoluteExponent;
    }
    return formatIntegerTickValue(tickValue);
}

private String formatIntegerTickValue(double tickValue) {
    NumberFormat format = getNumberFormatOverride();
    if (format != null) {
        return format.format(tickValue);
    }
    return Long.toString((long) Math.rint(tickValue));
}

private NumberTick createVerticalTick(double tickValue,
                                      String tickLabel,
                                      RectangleEdge edge) {
    TextAnchor anchor;
    double angle = 0.0;

    if (isVerticalTickLabels()) {
        anchor = TextAnchor.BOTTOM_CENTER;
        angle = edge == RectangleEdge.LEFT
                ? -Math.PI / 2.0
                : Math.PI / 2.0;
    }
    else {
        anchor = edge == RectangleEdge.LEFT
                ? TextAnchor.CENTER_RIGHT
                : TextAnchor.CENTER_LEFT;
    }

    return new NumberTick(new Double(tickValue), tickLabel,
            anchor, anchor, angle);
}

private static final class TickLabelResult {

    private final double value;
    private final String label;
    private final boolean zeroTick;

    private TickLabelResult(double value,
                            String label,
                            boolean zeroTick) {
        this.value = value;
        this.label = label;
        this.zeroTick = zeroTick;
    }
}