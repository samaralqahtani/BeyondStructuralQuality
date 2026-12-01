public void autoAdjustRange() {
    Plot plot = getPlot();
    if (!(plot instanceof ValueAxisPlot)) {
        return; // no plot or not a ValueAxisPlot, no data.
    }

    ValueAxisPlot vap = (ValueAxisPlot) plot;
    Range dataRange = vap.getDataRange(this);
    if (dataRange == null) {
        dataRange = getDefaultAutoRange(); // no real data present
    }

    double lower = calculateLowerBound(dataRange);
    double upper = calculateUpperBound(dataRange);

    double minRange = getAutoRangeMinimumSize();
    if (upper - lower < minRange) {
        adjustRangeForMinimumSize(minRange, lower, upper);
    }

    setRange(new Range(lower, upper), false, false);
    setupSmallLogFlag(); // setup flag based on bounds values
}

private double calculateLowerBound(Range dataRange) {
    double lower = dataRange.getLowerBound();

    if (strictValuesFlag && !allowNegativesFlag && lower <= 0.0) {
        throw new RuntimeException("Values less than or equal to zero not allowed with logarithmic axis");
    }

    if (lower > 0.0 && getLowerMargin() > 0.0) {
        lower = applyMarginToLowerBound(lower);
    }

    if (autoRangeNextLogFlag) {
        lower = computeLogFloor(lower);
    }

    if (!allowNegativesFlag && lower >= 0.0 && lower < SMALL_LOG_VALUE) {
        lower = dataRange.getLowerBound();
    }

    return lower;
}

private double applyMarginToLowerBound(double lower) {
    double logLower = Math.log(lower) / LOG10_VALUE;
    double logAbs = Math.max(Math.abs(logLower), 1.0);
    return Math.pow(10, logLower - (logAbs * getLowerMargin()));
}

private double calculateUpperBound(Range dataRange) {
    double upper = dataRange.getUpperBound();

    if (upper > 0.0 && getUpperMargin() > 0.0) {
        upper = applyMarginToUpperBound(upper);
    }

    if (!allowNegativesFlag && upper < 1.0 && upper > 0.0) {
        upper = roundUpToSignificantDigit(upper);
    } else {
        upper = autoRangeNextLogFlag ? computeLogCeil(upper) : Math.ceil(upper);
    }

    return upper;
}

private double applyMarginToUpperBound(double upper) {
    double logUpper = Math.log(upper) / LOG10_VALUE;
    double logAbs = Math.max(Math.abs(logUpper), 1.0);
    return Math.pow(10, logUpper + (logAbs * getUpperMargin()));
}

private double roundUpToSignificantDigit(double upper) {
    double expVal = Math.ceil(-Math.log(upper) / LOG10_VALUE + 0.001);
    double multiplier = Math.pow(10, expVal);
    return (multiplier > 0.0) ? Math.ceil(upper * multiplier) / multiplier : Math.ceil(upper);
}

private void adjustRangeForMinimumSize(double minRange, double lower, double upper) {
    double mid = (upper + lower) / 2;
    upper = mid + minRange / 2;
    lower = mid - minRange / 2;

    if (upper - lower < minRange) {
        double adjustment = Math.max(Math.abs(upper) / 100.0, 0.01);
        upper = mid + adjustment / 2;
        lower = mid - adjustment / 2;
    }
}