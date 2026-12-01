protected List refreshTicksHorizontal(Graphics2D g2,
                                      Rectangle2D dataArea,
                                      RectangleEdge edge) {
    List ticks = new java.util.ArrayList();
    Range range = getRange();
    double lowerBound = getEffectiveLowerBound(range);
    double upperBound = range.getUpperBound();

    int startExponent = (int) Math.rint(switchedLog10(lowerBound));
    int endExponent = (int) Math.rint(switchedLog10(upperBound));
    startExponent = adjustStartExponent(startExponent, endExponent,
            lowerBound);

    boolean zeroTickPending = false;

    for (int exponent = startExponent; exponent <= endExponent; exponent++) {
        double power = Math.pow(10.0, exponent);

        for (int multiplier = 0; multiplier < 10; multiplier++) {
            double tickValue;
            String tickLabel;

            if (this.smallLogFlag) {
                tickValue = power + power * multiplier;
                tickLabel = createSmallLogTickLabel(tickValue, exponent,
                        multiplier, upperBound);
            }
            else {
                if (zeroTickPending) {
                    multiplier--;
                }

                tickValue = createStandardLogTickValue(exponent, multiplier,
                        power);

                if (zeroTickPending) {
                    zeroTickPending = false;
                }
                else if (shouldInsertZeroTick(tickValue, lowerBound,
                        upperBound)) {
                    tickValue = 0.0;
                    zeroTickPending = true;
                }

                tickLabel = createStandardLogTickLabel(tickValue, exponent,
                        multiplier, upperBound);
            }

            if (tickValue > upperBound) {
                return ticks;
            }

            if (tickValue >= lowerBound - SMALL_LOG_VALUE) {
                ticks.add(createHorizontalTick(tickValue, tickLabel, edge));
            }
        }
    }

    return ticks;
}

private double getEffectiveLowerBound(Range range) {
    double lowerBound = range.getLowerBound();

    if (this.smallLogFlag && lowerBound < SMALL_LOG_VALUE) {
        return SMALL_LOG_VALUE;
    }

    return lowerBound;
}

private int adjustStartExponent(int startExponent, int endExponent,
                                double lowerBound) {
    if (startExponent == endExponent
            && startExponent > 0
            && Math.pow(10.0, startExponent) > lowerBound) {
        return startExponent - 1;
    }

    return startExponent;
}

private double createStandardLogTickValue(int exponent, int multiplier,
                                          double power) {
    if (exponent >= 0) {
        return power + power * multiplier;
    }

    double negativePower = Math.pow(10.0, -exponent);
    return -(negativePower - Math.pow(10.0, -exponent - 1) * multiplier);
}

private boolean shouldInsertZeroTick(double tickValue, double lowerBound,
                                     double upperBound) {
    return Math.abs(tickValue - 1.0) < 0.0001
            && lowerBound <= 0.0
            && upperBound >= 0.0;
}

private String createSmallLogTickLabel(double tickValue, int exponent,
                                       int multiplier, double upperBound) {
    boolean useSparseLabels = this.expTickLabelsFlag
            || (exponent < 0 && tickValue > 0.0 && tickValue < 1.0);

    if (useSparseLabels) {
        if (multiplier == 0
                || (exponent > -4 && multiplier < 2)
                || tickValue >= upperBound) {
            this.numberFormatterObj.setMaximumFractionDigits(-exponent);
            return makeTickLabel(tickValue, true);
        }

        return "";
    }

    if (multiplier < 1
            || (exponent < 1 && multiplier < 5)
            || multiplier < 4 - exponent
            || tickValue >= upperBound) {
        return makeTickLabel(tickValue);
    }

    return "";
}

private String createStandardLogTickLabel(double tickValue, int exponent,
                                          int multiplier,
                                          double upperBound) {
    if ((this.expTickLabelsFlag && multiplier < 2)
            || multiplier < 1
            || (exponent < 1 && multiplier < 5)
            || multiplier < 4 - exponent
            || tickValue >= upperBound) {
        return makeTickLabel(tickValue);
    }

    return "";
}

private Tick createHorizontalTick(double tickValue, String tickLabel,
                                  RectangleEdge edge) {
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

    return new NumberTick(new Double(tickValue), tickLabel, anchor,
            rotationAnchor, angle);
}