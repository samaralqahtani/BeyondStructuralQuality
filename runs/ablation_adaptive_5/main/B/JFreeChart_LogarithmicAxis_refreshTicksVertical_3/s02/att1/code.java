protected List refreshTicksVertical(Graphics2D g2,
                                    Rectangle2D dataArea,
                                    RectangleEdge edge) {
    List ticks = new java.util.ArrayList();
    double lowerBound = getVerticalTickLowerBound();
    double upperBound = getRange().getUpperBound();
    int firstExponent = (int) Math.rint(switchedLog10(lowerBound));
    int lastExponent = (int) Math.rint(switchedLog10(upperBound));

    if (firstExponent == lastExponent
            && firstExponent > 0
            && Math.pow(10, firstExponent) > lowerBound) {
        firstExponent--;
    }

    if (this.smallLogFlag) {
        addSmallLogVerticalTicks(ticks, lowerBound, upperBound,
                firstExponent, lastExponent, edge);
    }
    else {
        addStandardLogVerticalTicks(ticks, lowerBound, upperBound,
                firstExponent, lastExponent, edge);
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

private void addSmallLogVerticalTicks(List ticks,
                                      double lowerBound,
                                      double upperBound,
                                      int firstExponent,
                                      int lastExponent,
                                      RectangleEdge edge) {
    for (int i = firstExponent; i <= lastExponent; i++) {
        int tickCount = getTickCount(i, lastExponent);

        for (int j = 0; j < tickCount; j++) {
            double power = Math.pow(10, i);
            double tickValue = power + power * j;
            String tickLabel = j == 0
                    ? createSmallLogTickLabel(tickValue, i) : "";

            if (tickValue > upperBound) {
                return;
            }
            addVerticalTick(ticks, tickValue, tickLabel, lowerBound, edge);
        }
    }
}

private void addStandardLogVerticalTicks(List ticks,
                                         double lowerBound,
                                         double upperBound,
                                         int firstExponent,
                                         int lastExponent,
                                         RectangleEdge edge) {
    boolean zeroTickPending = false;

    for (int i = firstExponent; i <= lastExponent; i++) {
        int tickCount = getTickCount(i, lastExponent);

        for (int j = 0; j < tickCount; j++) {
            if (zeroTickPending) {
                j--;
            }

            double tickValue = calculateStandardLogTickValue(i, j);
            String tickLabel = "";

            if (j == 0) {
                if (zeroTickPending) {
                    zeroTickPending = false;
                }
                else if (isZeroTick(i, firstExponent, lastExponent,
                        tickValue)) {
                    tickValue = 0.0;
                    tickLabel = "0";
                    zeroTickPending = true;
                }
                else {
                    tickLabel = createStandardLogTickLabel(tickValue, i);
                }
            }
            else {
                zeroTickPending = false;
            }

            if (tickValue > upperBound) {
                return;
            }
            addVerticalTick(ticks, tickValue, tickLabel, lowerBound, edge);
        }
    }
}

private int getTickCount(int exponent, int lastExponent) {
    return exponent == lastExponent ? 1 : 10;
}

private double calculateStandardLogTickValue(int exponent, int index) {
    if (exponent >= 0) {
        double power = Math.pow(10, exponent);
        return power + power * index;
    }

    double power = Math.pow(10, -exponent);
    return -(power - Math.pow(10, -exponent - 1) * index);
}

private boolean isZeroTick(int exponent,
                           int firstExponent,
                           int lastExponent,
                           double tickValue) {
    return exponent > firstExponent
            && exponent < lastExponent
            && Math.abs(tickValue - 1.0) < 0.0001;
}

private String createSmallLogTickLabel(double tickValue, int exponent) {
    if (this.log10TickLabelsFlag) {
        return "10^" + exponent;
    }
    if (this.expTickLabelsFlag) {
        return "1e" + exponent;
    }

    if (exponent >= 0) {
        NumberFormat format = getNumberFormatOverride();
        if (format != null) {
            return format.format(tickValue);
        }
        return Long.toString((long) Math.rint(tickValue));
    }

    this.numberFormatterObj.setMaximumFractionDigits(-exponent);
    return this.numberFormatterObj.format(tickValue);
}

private String createStandardLogTickLabel(double tickValue, int exponent) {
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

private void addVerticalTick(List ticks,
                             double tickValue,
                             String tickLabel,
                             double lowerBound,
                             RectangleEdge edge) {
    if (tickValue < lowerBound - SMALL_LOG_VALUE) {
        return;
    }

    TextAnchor anchor;
    double angle = 0.0;

    if (isVerticalTickLabels()) {
        anchor = TextAnchor.BOTTOM_CENTER;
        angle = edge == RectangleEdge.LEFT
                ? -Math.PI / 2.0 : Math.PI / 2.0;
    }
    else {
        anchor = edge == RectangleEdge.LEFT
                ? TextAnchor.CENTER_RIGHT : TextAnchor.CENTER_LEFT;
    }

    ticks.add(new NumberTick(new Double(tickValue), tickLabel,
            anchor, anchor, angle));
}