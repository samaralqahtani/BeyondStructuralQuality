public void autoAdjustRange() {
    Plot plot = getPlot();
    if (plot == null || !(plot instanceof ValueAxisPlot)) {
        return; // No plot or incompatible plot type.
    }

    ValueAxisPlot vap = (ValueAxisPlot) plot;
    Range dataRange = vap.getDataRange(this);
    if (dataRange == null) {
        dataRange = getDefaultAutoRange();
    }

    double lower = calculateLowerBound(dataRange);
    double upper = calculateUpperBound(dataRange);

    double minRange = getAutoRangeMinimumSize();
    if (upper - lower < minRange) {
        double[] adjustedBounds = adjustForMinimumRange(lower, upper, minRange);
        lower = adjustedBounds[0];
        upper = adjustedBounds[1];
    }

    setRange(new Range(lower, upper), false, false);
    setupSmallLogFlag();
}

private double calculateLowerBound(Range dataRange) {
    double lower = dataRange.getLowerBound();

    if (strictValuesFlag && !allowNegativesFlag && lower <= 0.0) {
        throw new RuntimeException("Values less than or equal to zero not allowed with logarithmic axis");
    }

    if (lower > 0.0 && getLowerMargin() > 0.0) {
        lower = applyMargin(lower, getLowerMargin(), false);
    }

    if (autoRangeNextLogFlag) {
        lower = computeLogFloor(lower);
    }

    if (!allowNegativesFlag && lower >= 0.0 && lower < SMALL_LOG_VALUE) {
        lower = dataRange.getLowerBound();
    }

    return lower;
}

private double calculateUpperBound(Range dataRange) {
    double upper = dataRange.getUpperBound();

    if (upper > 0.0 && getUpperMargin() > 0.0) {
        upper = applyMargin(upper, getUpperMargin(), true);
    }

    if (!allowNegativesFlag && upper < 1.0 && upper > 0.0) {
        upper = roundToNearestSignificantDigit(upper);
    } else {
        upper = autoRangeNextLogFlag ? computeLogCeil(upper) : Math.ceil(upper);
    }

    return upper;
}

private double applyMargin(double value, double margin, boolean isUpper) {
    double logValue = Math.log(value) / LOG10_VALUE;
    double logAbs = Math.max(1.0, Math.abs(logValue));
    return Math.pow(10, logValue + (isUpper ? logAbs * margin : -logAbs * margin));
}

private double roundToNearestSignificantDigit(double value) {
    double expVal = Math.ceil(-Math.log(value) / LOG10_VALUE + 0.001);
    double multiplier = Math.pow(10, expVal);
    return (multiplier > 0.0) ? Math.ceil(value * multiplier) / multiplier : Math.ceil(value);
}

private double[] adjustForMinimumRange(double lower, double upper, double minRange) {
    upper = (upper + lower + minRange) / 2;
    lower = (upper + lower - minRange) / 2;

    if (upper - lower < minRange) {
        double adjustment = Math.max(Math.abs(upper) / 100.0, 0.01);
        upper = (upper + lower + adjustment) / 2;
        lower = (upper + lower - adjustment) / 2;
    }

    return new double[]{lower, upper};
}