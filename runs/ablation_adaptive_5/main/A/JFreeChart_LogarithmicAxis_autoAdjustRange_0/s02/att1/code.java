public void autoAdjustRange() {
    Plot plot = getPlot();
    if (!(plot instanceof ValueAxisPlot)) {
        return;
    }

    Range dataRange = ((ValueAxisPlot) plot).getDataRange(this);
    Range range = dataRange != null ? dataRange : getDefaultAutoRange();

    validateLowerBound(range.getLowerBound(), dataRange != null);

    double lower = calculateLowerBound(range);
    double upper = calculateUpperBound(range.getUpperBound(), lower);
    Range adjustedRange = ensureMinimumRange(lower, upper);

    setRange(adjustedRange, false, false);
    setupSmallLogFlag();
}

private void validateLowerBound(double lower, boolean hasData) {
    if (hasData && strictValuesFlag && !allowNegativesFlag && lower <= 0.0) {
        throw new RuntimeException(
                "Values less than or equal to zero not allowed with logarithmic axis");
    }
}

private double calculateLowerBound(Range range) {
    double lower = applyLowerMargin(range.getLowerBound());

    if (autoRangeNextLogFlag) {
        lower = computeLogFloor(lower);
    }

    if (!allowNegativesFlag && lower >= 0.0 && lower < SMALL_LOG_VALUE) {
        return range.getLowerBound();
    }

    return lower;
}

private double applyLowerMargin(double lower) {
    if (lower <= 0.0) {
        return lower;
    }

    double margin = getLowerMargin();
    if (margin <= 0.0) {
        return lower;
    }

    double logarithm = Math.log(lower) / LOG10_VALUE;
    return Math.pow(10.0, logarithm - normalizedLogMagnitude(logarithm) * margin);
}

private double calculateUpperBound(double upper, double lower) {
    upper = applyUpperMargin(upper);

    if (shouldRoundFractionalUpperBound(upper, lower)) {
        return roundUpToSignificantDigit(upper);
    }

    return autoRangeNextLogFlag ? computeLogCeil(upper) : Math.ceil(upper);
}

private double applyUpperMargin(double upper) {
    if (upper <= 0.0) {
        return upper;
    }

    double margin = getUpperMargin();
    if (margin <= 0.0) {
        return upper;
    }

    double logarithm = Math.log(upper) / LOG10_VALUE;
    return Math.pow(10.0, logarithm + normalizedLogMagnitude(logarithm) * margin);
}

private double normalizedLogMagnitude(double logarithm) {
    return Math.max(Math.abs(logarithm), 1.0);
}

private boolean shouldRoundFractionalUpperBound(double upper, double lower) {
    return !allowNegativesFlag && upper > 0.0 && upper < 1.0 && lower > 0.0;
}

private double roundUpToSignificantDigit(double value) {
    double exponent = Math.ceil(-(Math.log(value) / LOG10_VALUE) + 0.001);
    double multiplier = Math.pow(10.0, exponent);
    return multiplier > 0.0
            ? Math.ceil(value * multiplier) / multiplier
            : Math.ceil(value);
}

private Range ensureMinimumRange(double lower, double upper) {
    double minimumRange = getAutoRangeMinimumSize();
    if (upper - lower >= minimumRange) {
        return new Range(lower, upper);
    }

    upper = (upper + lower + minimumRange) / 2.0;
    lower = (upper + lower - minimumRange) / 2.0;

    if (upper - lower < minimumRange) {
        double absoluteUpper = Math.abs(upper);
        double adjustment = absoluteUpper > SMALL_LOG_VALUE
                ? absoluteUpper / 100.0
                : 0.01;

        upper = (upper + lower + adjustment) / 2.0;
        lower = (upper + lower - adjustment) / 2.0;
    }

    return new Range(lower, upper);
}