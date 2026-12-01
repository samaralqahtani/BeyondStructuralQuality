protected List refreshTicksVertical(Graphics2D g2,
                                    Rectangle2D dataArea,
                                    RectangleEdge edge) {
    List ticks = new java.util.ArrayList();
    double lowerBound = getVerticalTickLowerBound();
    double upperBound = getRange().getUpperBound();

    int firstExponent = (int) Math.rint(switchedLog10(lowerBound));
    int lastExponent = (int) Math.rint(switchedLog10(upperBound));
    firstExponent = adjustFirstVerticalExponent(
            firstExponent, lastExponent, lowerBound);

    for (int exponent = firstExponent;
         exponent <= lastExponent;
         exponent++) {

        int tickCount = exponent == lastExponent ? 1 : 10;
        boolean complete;

        if (this.smallLogFlag) {
            complete = addSmallLogVerticalTicks(ticks, edge, exponent,
                    tickCount, lowerBound, upperBound);
        }
        else {
            complete = addSignedLogVerticalTicks(ticks, edge, exponent,
                    firstExponent, lastExponent, tickCount,
                    lowerBound, upperBound);
        }

        if (complete) {
            return ticks;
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

private int adjustFirstVerticalExponent(int firstExponent,
                                        int lastExponent,
                                        double lowerBound) {
    if (firstExponent == lastExponent
            && firstExponent > 0
            && Math.pow(10, firstExponent) > lowerBound) {
        return firstExponent - 1;
    }
    return firstExponent;
}

private boolean addSmallLogVerticalTicks(List ticks,
                                         RectangleEdge edge,
                                         int exponent,
                                         int tickCount,
                                         double lowerBound,
                                         double upperBound) {
    double baseValue = Math.pow(10, exponent);

    for (int index = 0; index < tickCount; index++) {
        double tickValue = baseValue + baseValue * index;
        String tickLabel = index == 0
                ? createSmallLogTickLabel(tickValue, exponent) : "";

        if (addVerticalTick(ticks, edge, tickValue, tickLabel,
                lowerBound, upperBound)) {
            return true;
        }
    }
    return false;
}

private boolean addSignedLogVerticalTicks(List ticks,
                                          RectangleEdge edge,
                                          int exponent,
                                          int firstExponent,
                                          int lastExponent,
                                          int tickCount,
                                          double lowerBound,
                                          double upperBound) {
    boolean zeroTickPending = false;

    for (int index = 0; index < tickCount; index++) {
        if (zeroTickPending) {
            index--;
        }

        double tickValue = calculateSignedLogTickValue(exponent, index);
        String tickLabel = "";

        if (index == 0) {
            if (zeroTickPending) {
                zeroTickPending = false;
            }
            else if (isZeroTick(exponent, firstExponent, lastExponent,
                    tickValue)) {
                tickValue = 0.0;
                tickLabel = "0";
                zeroTickPending = true;
            }
            else {
                tickLabel = createSignedLogTickLabel(tickValue, exponent);
            }
        }
        else {
            zeroTickPending = false;
        }

        if (addVerticalTick(ticks, edge, tickValue, tickLabel,
                lowerBound, upperBound)) {
            return true;
        }
    }
    return false;
}

private double calculateSignedLogTickValue(int exponent, int index) {
    if (exponent >= 0) {
        double baseValue = Math.pow(10, exponent);
        return baseValue + baseValue * index;
    }

    double baseValue = Math.pow(10, -exponent);
    double increment = Math.pow(10, -exponent - 1);
    return -(baseValue - increment * index);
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
        return formatIntegralTickValue(tickValue);
    }

    this.numberFormatterObj.setMaximumFractionDigits(-exponent);
    return this.numberFormatterObj.format(tickValue);
}

private String createSignedLogTickLabel(double tickValue, int exponent) {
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

private boolean addVerticalTick(List ticks,
                                RectangleEdge edge,
                                double tickValue,
                                String tickLabel,
                                double lowerBound,
                                double upperBound) {
    if (tickValue > upperBound) {
        return true;
    }
    if (tickValue < lowerBound - SMALL_LOG_VALUE) {
        return false;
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
    return false;
}