protected List refreshTicksHorizontal(Graphics2D g2,
                                      Rectangle2D dataArea,
                                      RectangleEdge edge) {
    List ticks = new java.util.ArrayList();
    Range range = getRange();
    double lowerBound = getEffectiveLowerBound(range);
    double upperBound = range.getUpperBound();
    int firstExponent = getFirstExponent(lowerBound, upperBound);
    int lastExponent = (int) Math.rint(switchedLog10(upperBound));
    TextAnchor anchor = getHorizontalTickAnchor(edge);
    double angle = getHorizontalTickAngle(edge);

    for (int i = firstExponent; i <= lastExponent; i++) {
        for (int j = 0; j < 10; j++) {
            double tickValue;

            if (this.smallLogFlag) {
                tickValue = calculateSmallLogTickValue(i, j);
                if (!addHorizontalTick(ticks, tickValue,
                        createSmallLogTickLabel(tickValue, i, j, upperBound),
                        lowerBound, upperBound, anchor, angle)) {
                    return ticks;
                }
            }
            else {
                tickValue = calculateTickValue(i, j);

                if (shouldInsertZeroTick(tickValue, lowerBound, upperBound)) {
                    if (!addHorizontalTick(ticks, 0.0,
                            createTickLabel(0.0, i, j, upperBound),
                            lowerBound, upperBound, anchor, angle)) {
                        return ticks;
                    }
                }

                if (!addHorizontalTick(ticks, tickValue,
                        createTickLabel(tickValue, i, j, upperBound),
                        lowerBound, upperBound, anchor, angle)) {
                    return ticks;
                }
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

private int getFirstExponent(double lowerBound, double upperBound) {
    int firstExponent = (int) Math.rint(switchedLog10(lowerBound));
    int lastExponent = (int) Math.rint(switchedLog10(upperBound));

    if (firstExponent == lastExponent
            && firstExponent > 0
            && Math.pow(10.0, firstExponent) > lowerBound) {
        firstExponent--;
    }
    return firstExponent;
}

private double calculateSmallLogTickValue(int exponent, int index) {
    double power = Math.pow(10.0, exponent);
    return power * (index + 1);
}

private double calculateTickValue(int exponent, int index) {
    if (exponent >= 0) {
        double power = Math.pow(10.0, exponent);
        return power * (index + 1);
    }

    double power = Math.pow(10.0, -exponent);
    return -(power - Math.pow(10.0, -exponent - 1) * index);
}

private boolean shouldInsertZeroTick(double tickValue,
                                     double lowerBound,
                                     double upperBound) {
    return Math.abs(tickValue - 1.0) < 0.0001
            && lowerBound <= 0.0
            && upperBound >= 0.0;
}

private String createSmallLogTickLabel(double tickValue,
                                       int exponent,
                                       int index,
                                       double upperBound) {
    boolean fractionalTick = exponent < 0
            && tickValue > 0.0
            && tickValue < 1.0;

    if (this.expTickLabelsFlag || fractionalTick) {
        if (index == 0
                || (exponent > -4 && index < 2)
                || tickValue >= upperBound) {
            this.numberFormatterObj.setMaximumFractionDigits(-exponent);
            return makeTickLabel(tickValue, true);
        }
        return "";
    }

    if (isTickLabelVisible(tickValue, exponent, index, upperBound)) {
        return makeTickLabel(tickValue);
    }
    return "";
}

private String createTickLabel(double tickValue,
                               int exponent,
                               int index,
                               double upperBound) {
    if ((this.expTickLabelsFlag && index < 2)
            || isTickLabelVisible(tickValue, exponent, index, upperBound)) {
        return makeTickLabel(tickValue);
    }
    return "";
}

private boolean isTickLabelVisible(double tickValue,
                                   int exponent,
                                   int index,
                                   double upperBound) {
    return index < 1
            || (exponent < 1 && index < 5)
            || index < 4 - exponent
            || tickValue >= upperBound;
}

private boolean addHorizontalTick(List ticks,
                                  double tickValue,
                                  String tickLabel,
                                  double lowerBound,
                                  double upperBound,
                                  TextAnchor anchor,
                                  double angle) {
    if (tickValue > upperBound) {
        return false;
    }

    if (tickValue >= lowerBound - SMALL_LOG_VALUE) {
        ticks.add(new NumberTick(new Double(tickValue), tickLabel,
                anchor, anchor, angle));
    }
    return true;
}

private TextAnchor getHorizontalTickAnchor(RectangleEdge edge) {
    if (isVerticalTickLabels()) {
        return TextAnchor.CENTER_RIGHT;
    }
    if (edge == RectangleEdge.TOP) {
        return TextAnchor.BOTTOM_CENTER;
    }
    return TextAnchor.TOP_CENTER;
}

private double getHorizontalTickAngle(RectangleEdge edge) {
    if (!isVerticalTickLabels()) {
        return 0.0;
    }
    if (edge == RectangleEdge.TOP) {
        return Math.PI / 2.0;
    }
    return -Math.PI / 2.0;
}