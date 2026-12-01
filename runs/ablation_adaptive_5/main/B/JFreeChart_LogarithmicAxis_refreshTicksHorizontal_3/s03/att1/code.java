protected List refreshTicksHorizontal(Graphics2D g2,
                                      Rectangle2D dataArea,
                                      RectangleEdge edge) {
    List ticks = new java.util.ArrayList();
    Range range = getRange();
    double lowerBound = getHorizontalLowerBound(range);
    double upperBound = range.getUpperBound();

    int firstExponent = (int) Math.rint(switchedLog10(lowerBound));
    int lastExponent = (int) Math.rint(switchedLog10(upperBound));

    if (firstExponent == lastExponent
            && firstExponent > 0
            && Math.pow(10, firstExponent) > lowerBound) {
        firstExponent--;
    }

    if (this.smallLogFlag) {
        addSmallLogTicks(ticks, lowerBound, upperBound,
                firstExponent, lastExponent, edge);
    }
    else {
        addAdjustedLogTicks(ticks, lowerBound, upperBound,
                firstExponent, lastExponent, edge);
    }
    return ticks;
}

private double getHorizontalLowerBound(Range range) {
    double lowerBound = range.getLowerBound();
    if (this.smallLogFlag && lowerBound < SMALL_LOG_VALUE) {
        return SMALL_LOG_VALUE;
    }
    return lowerBound;
}

private void addSmallLogTicks(List ticks,
                              double lowerBound,
                              double upperBound,
                              int firstExponent,
                              int lastExponent,
                              RectangleEdge edge) {
    for (int i = firstExponent; i <= lastExponent; i++) {
        double power = Math.pow(10, i);
        for (int j = 0; j < 10; j++) {
            double tickValue = power + power * j;
            String tickLabel = createSmallLogTickLabel(
                    tickValue, i, j, upperBound);

            if (!addHorizontalTick(ticks, tickValue, tickLabel,
                    lowerBound, upperBound, edge)) {
                return;
            }
        }
    }
}

private String createSmallLogTickLabel(double tickValue,
                                       int exponent,
                                       int multiplier,
                                       double upperBound) {
    boolean fractionalValue = exponent < 0
            && tickValue > 0.0
            && tickValue < 1.0;

    if (this.expTickLabelsFlag || fractionalValue) {
        boolean visible = multiplier == 0
                || (exponent > -4 && multiplier < 2)
                || tickValue >= upperBound;
        if (!visible) {
            return "";
        }

        this.numberFormatterObj.setMaximumFractionDigits(-exponent);
        return makeTickLabel(tickValue, true);
    }

    boolean visible = multiplier < 1
            || (exponent < 1 && multiplier < 5)
            || multiplier < 4 - exponent
            || tickValue >= upperBound;
    return visible ? makeTickLabel(tickValue) : "";
}

private void addAdjustedLogTicks(List ticks,
                                 double lowerBound,
                                 double upperBound,
                                 int firstExponent,
                                 int lastExponent,
                                 RectangleEdge edge) {
    boolean zeroTickPending = false;

    for (int i = firstExponent; i <= lastExponent; i++) {
        for (int j = 0; j < 10; j++) {
            if (zeroTickPending) {
                j--;
            }

            double tickValue = calculateAdjustedTickValue(i, j);
            if (!zeroTickPending
                    && Math.abs(tickValue - 1.0) < 0.0001
                    && lowerBound <= 0.0
                    && upperBound >= 0.0) {
                tickValue = 0.0;
                zeroTickPending = true;
            }
            else if (zeroTickPending) {
                zeroTickPending = false;
            }

            String tickLabel = createAdjustedLogTickLabel(
                    tickValue, i, j, upperBound);
            if (!addHorizontalTick(ticks, tickValue, tickLabel,
                    lowerBound, upperBound, edge)) {
                return;
            }
        }
    }
}

private double calculateAdjustedTickValue(int exponent, int multiplier) {
    if (exponent >= 0) {
        double power = Math.pow(10, exponent);
        return power + power * multiplier;
    }

    double power = Math.pow(10, -exponent);
    double increment = Math.pow(10, -exponent - 1);
    return -(power - increment * multiplier);
}

private String createAdjustedLogTickLabel(double tickValue,
                                          int exponent,
                                          int multiplier,
                                          double upperBound) {
    boolean visible = (this.expTickLabelsFlag && multiplier < 2)
            || multiplier < 1
            || (exponent < 1 && multiplier < 5)
            || multiplier < 4 - exponent
            || tickValue >= upperBound;
    return visible ? makeTickLabel(tickValue) : "";
}

private boolean addHorizontalTick(List ticks,
                                  double tickValue,
                                  String tickLabel,
                                  double lowerBound,
                                  double upperBound,
                                  RectangleEdge edge) {
    if (tickValue > upperBound) {
        return false;
    }

    if (tickValue >= lowerBound - SMALL_LOG_VALUE) {
        ticks.add(createHorizontalTick(tickValue, tickLabel, edge));
    }
    return true;
}

private Tick createHorizontalTick(double tickValue,
                                  String tickLabel,
                                  RectangleEdge edge) {
    TextAnchor anchor;
    TextAnchor rotationAnchor;
    double angle = 0.0;

    if (isVerticalTickLabels()) {
        anchor = TextAnchor.CENTER_RIGHT;
        rotationAnchor = TextAnchor.CENTER_RIGHT;
        angle = edge == RectangleEdge.TOP
                ? Math.PI / 2.0 : -Math.PI / 2.0;
    }
    else if (edge == RectangleEdge.TOP) {
        anchor = TextAnchor.BOTTOM_CENTER;
        rotationAnchor = TextAnchor.BOTTOM_CENTER;
    }
    else {
        anchor = TextAnchor.TOP_CENTER;
        rotationAnchor = TextAnchor.TOP_CENTER;
    }

    return new NumberTick(new Double(tickValue), tickLabel,
            anchor, rotationAnchor, angle);
}