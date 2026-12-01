protected List refreshTicksVertical(Graphics2D g2,
                                    Rectangle2D dataArea,
                                    RectangleEdge edge) {

    List ticks = new java.util.ArrayList();
    double lowerBound = getVerticalTickLowerBound();
    double upperBound = getRange().getUpperBound();

    int beginExponent = (int) Math.rint(switchedLog10(lowerBound));
    int endExponent = (int) Math.rint(switchedLog10(upperBound));

    if (shouldDecrementBeginExponent(beginExponent, endExponent, lowerBound)) {
        beginExponent--;
    }

    boolean zeroTickPending = false;

    for (int i = beginExponent; i <= endExponent; i++) {
        int tickCount = (i == endExponent) ? 1 : 10;

        for (int j = 0; j < tickCount; j++) {
            double tickValue;
            String tickLabel;

            if (this.smallLogFlag) {
                tickValue = calculateSmallLogTickValue(i, j);
                tickLabel = createSmallLogTickLabel(tickValue, i, j);
            }
            else {
                if (zeroTickPending) {
                    j--;
                }

                tickValue = calculateTickValue(i, j);

                if (j != 0) {
                    tickLabel = "";
                    zeroTickPending = false;
                }
                else if (zeroTickPending) {
                    tickLabel = "";
                    zeroTickPending = false;
                }
                else if (shouldInsertZeroTick(i, beginExponent,
                                             endExponent, tickValue)) {
                    tickValue = 0.0;
                    tickLabel = "0";
                    zeroTickPending = true;
                }
                else {
                    tickLabel = createTickLabel(tickValue, i);
                }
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
        lowerBound = SMALL_LOG_VALUE;
    }
    return lowerBound;
}

private boolean shouldDecrementBeginExponent(int beginExponent,
                                             int endExponent,
                                             double lowerBound) {
    return beginExponent == endExponent
            && beginExponent > 0
            && Math.pow(10, beginExponent) > lowerBound;
}

private double calculateSmallLogTickValue(int exponent, int tickIndex) {
    double base = Math.pow(10, exponent);
    return base + base * tickIndex;
}

private double calculateTickValue(int exponent, int tickIndex) {
    if (exponent >= 0) {
        double base = Math.pow(10, exponent);
        return base + base * tickIndex;
    }

    double base = Math.pow(10, -exponent);
    double increment = Math.pow(10, -exponent - 1);
    return -(base - increment * tickIndex);
}

private boolean shouldInsertZeroTick(int exponent,
                                     int beginExponent,
                                     int endExponent,
                                     double tickValue) {
    return exponent > beginExponent
            && exponent < endExponent
            && Math.abs(tickValue - 1.0) < 0.0001;
}

private String createSmallLogTickLabel(double tickValue,
                                       int exponent,
                                       int tickIndex) {
    if (tickIndex != 0) {
        return "";
    }
    if (this.log10TickLabelsFlag) {
        return "10^" + exponent;
    }
    if (this.expTickLabelsFlag) {
        return "1e" + exponent;
    }
    if (exponent >= 0) {
        return formatIntegralTickValue(tickValue);
    }

    this.numberFormatterObj.setMaximumFractionDigits(-exponent);
    return this.numberFormatterObj.format(tickValue);
}

private String createTickLabel(double tickValue, int exponent) {
    String sign = exponent < 0 ? "-" : "";
    int absoluteExponent = Math.abs(exponent);

    if (this.log10TickLabelsFlag) {
        return sign + "10^" + absoluteExponent;
    }
    if (this.expTickLabelsFlag) {
        return sign + "1e" + absoluteExponent;
    }
    return formatIntegralTickValue(tickValue);
}

private String formatIntegralTickValue(double tickValue) {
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
    TextAnchor rotationAnchor;
    double angle = 0.0;

    if (isVerticalTickLabels()) {
        anchor = TextAnchor.BOTTOM_CENTER;
        rotationAnchor = TextAnchor.BOTTOM_CENTER;
        angle = edge == RectangleEdge.LEFT
                ? -Math.PI / 2.0 : Math.PI / 2.0;
    }
    else if (edge == RectangleEdge.LEFT) {
        anchor = TextAnchor.CENTER_RIGHT;
        rotationAnchor = TextAnchor.CENTER_RIGHT;
    }
    else {
        anchor = TextAnchor.CENTER_LEFT;
        rotationAnchor = TextAnchor.CENTER_LEFT;
    }

    return new NumberTick(new Double(tickValue), tickLabel,
                          anchor, rotationAnchor, angle);
}