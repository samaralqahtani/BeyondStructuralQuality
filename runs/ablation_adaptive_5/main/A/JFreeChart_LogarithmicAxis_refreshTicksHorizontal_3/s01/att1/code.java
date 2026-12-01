protected List refreshTicksHorizontal(Graphics2D g2,
                                      Rectangle2D dataArea,
                                      RectangleEdge edge) {
    Range range = getRange();
    double lowerBound = normalizeLowerBound(range.getLowerBound());
    double upperBound = range.getUpperBound();

    int startExponent = (int) Math.rint(switchedLog10(lowerBound));
    int endExponent = (int) Math.rint(switchedLog10(upperBound));
    startExponent = adjustStartExponent(
            startExponent, endExponent, lowerBound);

    TickPlacement placement = createHorizontalTickPlacement(edge);

    if (this.smallLogFlag) {
        return createSmallLogTicks(
                lowerBound, upperBound, startExponent, endExponent, placement);
    }

    return createStandardLogTicks(
            lowerBound, upperBound, startExponent, endExponent, placement);
}

private double normalizeLowerBound(double lowerBound) {
    if (this.smallLogFlag && lowerBound < SMALL_LOG_VALUE) {
        return SMALL_LOG_VALUE;
    }
    return lowerBound;
}

private int adjustStartExponent(int startExponent,
                                int endExponent,
                                double lowerBound) {
    boolean singlePositiveExponent = startExponent == endExponent
            && startExponent > 0;
    if (singlePositiveExponent
            && Math.pow(10.0, startExponent) > lowerBound) {
        return startExponent - 1;
    }
    return startExponent;
}

private List createSmallLogTicks(double lowerBound,
                                 double upperBound,
                                 int startExponent,
                                 int endExponent,
                                 TickPlacement placement) {
    List ticks = new java.util.ArrayList();

    for (int exponent = startExponent;
         exponent <= endExponent;
         exponent++) {
        double powerOfTen = Math.pow(10.0, exponent);

        for (int index = 0; index < 10; index++) {
            double tickValue = powerOfTen * (index + 1);

            if (tickValue > upperBound) {
                return ticks;
            }

            if (tickValue >= lowerBound - SMALL_LOG_VALUE) {
                String label = createSmallLogTickLabel(
                        tickValue, exponent, index, upperBound);
                ticks.add(createTick(tickValue, label, placement));
            }
        }
    }

    return ticks;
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

private List createStandardLogTicks(double lowerBound,
                                    double upperBound,
                                    int startExponent,
                                    int endExponent,
                                    TickPlacement placement) {
    List ticks = new java.util.ArrayList();
    boolean repeatOneAfterZero = false;

    for (int exponent = startExponent;
         exponent <= endExponent;
         exponent++) {
        for (int index = 0; index < 10; index++) {
            if (repeatOneAfterZero) {
                index--;
            }

            double tickValue = calculateStandardTickValue(exponent, index);

            if (!repeatOneAfterZero
                    && isOne(tickValue)
                    && rangeContainsZero(lowerBound, upperBound)) {
                tickValue = 0.0;
                repeatOneAfterZero = true;
            } else if (repeatOneAfterZero) {
                repeatOneAfterZero = false;
            }

            if (tickValue > upperBound) {
                return ticks;
            }

            if (tickValue >= lowerBound - SMALL_LOG_VALUE) {
                String label = createStandardLogTickLabel(
                        tickValue, exponent, index, upperBound);
                ticks.add(createTick(tickValue, label, placement));
            }
        }
    }

    return ticks;
}

private double calculateStandardTickValue(int exponent, int index) {
    if (exponent >= 0) {
        double powerOfTen = Math.pow(10.0, exponent);
        return powerOfTen * (index + 1);
    }

    double powerOfTen = Math.pow(10.0, -exponent);
    double previousPowerOfTen = Math.pow(10.0, -exponent - 1);
    return -(powerOfTen - previousPowerOfTen * index);
}

private boolean isOne(double value) {
    return Math.abs(value - 1.0) < 0.0001;
}

private boolean rangeContainsZero(double lowerBound, double upperBound) {
    return lowerBound <= 0.0 && upperBound >= 0.0;
}

private String createStandardLogTickLabel(double tickValue,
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

private Tick createTick(double value,
                        String label,
                        TickPlacement placement) {
    return new NumberTick(
            Double.valueOf(value),
            label,
            placement.anchor,
            placement.rotationAnchor,
            placement.angle);
}

private TickPlacement createHorizontalTickPlacement(RectangleEdge edge) {
    if (isVerticalTickLabels()) {
        double angle = edge == RectangleEdge.TOP
                ? Math.PI / 2.0
                : -Math.PI / 2.0;
        return new TickPlacement(
                TextAnchor.CENTER_RIGHT,
                TextAnchor.CENTER_RIGHT,
                angle);
    }

    TextAnchor anchor = edge == RectangleEdge.TOP
            ? TextAnchor.BOTTOM_CENTER
            : TextAnchor.TOP_CENTER;
    return new TickPlacement(anchor, anchor, 0.0);
}

private static final class TickPlacement {
    private final TextAnchor anchor;
    private final TextAnchor rotationAnchor;
    private final double angle;

    private TickPlacement(TextAnchor anchor,
                          TextAnchor rotationAnchor,
                          double angle) {
        this.anchor = anchor;
        this.rotationAnchor = rotationAnchor;
        this.angle = angle;
    }
}