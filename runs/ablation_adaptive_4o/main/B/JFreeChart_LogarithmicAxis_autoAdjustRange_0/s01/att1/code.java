public void autoAdjustRange() {
    Plot plot = getPlot();
    if (!(plot instanceof ValueAxisPlot)) {
        return; // No plot or not a ValueAxisPlot, no data to adjust.
    }

    ValueAxisPlot vap = (ValueAxisPlot) plot;
    Range dataRange = getValidatedDataRange(vap);

    double lowerBound = calculateLowerBound(dataRange);
    double upperBound = calculateUpperBound(dataRange);

    double minRange = getAutoRangeMinimumSize();
    Range adjustedRange = ensureMinimumRange(lowerBound, upperBound, minRange);

    setRange(adjustedRange, false, false);
    setupSmallLogFlag();
}

private Range getValidatedDataRange(ValueAxisPlot vap) {
    Range dataRange = vap.getDataRange(this);
    if (dataRange == null) {
        return getDefaultAutoRange();
    }

    double lower = dataRange.getLowerBound();
    if (strictValuesFlag && !allowNegativesFlag && lower <= 0.0) {
        throw new RuntimeException("Values less than or equal to zero not allowed with logarithmic axis");
    }

    return dataRange;
}

private double calculateLowerBound(Range dataRange) {
    double lower = dataRange.getLowerBound();

    if (lower > 0.0) {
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
    double lowerMargin = getLowerMargin();
    if (lowerMargin > 0.0) {
        double logLower = Math.log(lower) / LOG10_VALUE;
        double logAbs = Math.max(Math.abs(logLower), 1.0);
        return Math.pow(10, logLower - (logAbs * lowerMargin));
    }
    return lower;
}

private double calculateUpperBound(Range dataRange) {
    double upper = dataRange.getUpperBound();

    if (upper > 0.0) {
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
    double upperMargin = getUpperMargin();
    if (upperMargin > 0.0) {
        double logUpper = Math.log(upper) / LOG10_VALUE;
        double logAbs = Math.max(Math.abs(logUpper), 1.0);
        return Math.pow(10, logUpper + (logAbs * upperMargin));
    }
    return upper;
}

private double roundUpToSignificantDigit(double value) {
    double expVal = Math.ceil(-Math.log(value) / LOG10_VALUE + 0.001);
    double multiplier = Math.pow(10, expVal);
    return (multiplier > 0.0) ? Math.ceil(value * multiplier) / multiplier : Math.ceil(value);
}

private Range ensureMinimumRange(double lower, double upper, double minRange) {
    if (upper - lower < minRange) {
        double mid = (upper + lower) / 2;
        upper = mid + minRange / 2;
        lower = mid - minRange / 2;

        if (upper - lower < minRange) {
            double adjustment = Math.max(Math.abs(upper) / 100.0, 0.01);
            upper = mid + adjustment / 2;
            lower = mid - adjustment / 2;
        }
    }
    return new Range(lower, upper);
}