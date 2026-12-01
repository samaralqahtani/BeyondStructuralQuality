public void autoAdjustRange() {
    Plot plot = getPlot();
    if (!(plot instanceof ValueAxisPlot)) {
        return;
    }

    Range dataRange = ((ValueAxisPlot) plot).getDataRange(this);
    boolean hasData = dataRange != null;
    if (!hasData) {
        dataRange = getDefaultAutoRange();
    }

    double lower = dataRange.getLowerBound();
    validateLowerBound(lower, hasData);
    lower = calculateAutoLowerBound(lower, dataRange);

    double upper = calculateAutoUpperBound(
        dataRange.getUpperBound(), lower
    );

    Range adjustedRange = ensureMinimumRange(lower, upper);
    setRange(adjustedRange, false, false);
    setupSmallLogFlag();
}

private void validateLowerBound(double lower, boolean hasData) {
    if (hasData && this.strictValuesFlag
            && !this.allowNegativesFlag && lower <= 0.0) {
        throw new RuntimeException(
            "Values less than or equal to zero not allowed "
            + "with logarithmic axis"
        );
    }
}

private double calculateAutoLowerBound(double lower, Range dataRange) {
    lower = applyLogarithmicMargin(lower, getLowerMargin(), false);

    if (this.autoRangeNextLogFlag) {
        lower = computeLogFloor(lower);
    }

    if (!this.allowNegativesFlag
            && lower >= 0.0 && lower < SMALL_LOG_VALUE) {
        lower = dataRange.getLowerBound();
    }

    return lower;
}

private double calculateAutoUpperBound(double upper, double lower) {
    upper = applyLogarithmicMargin(upper, getUpperMargin(), true);

    if (requiresFractionalUpperBoundRounding(upper, lower)) {
        return roundFractionalUpperBound(upper);
    }

    if (this.autoRangeNextLogFlag) {
        return computeLogCeil(upper);
    }
    return Math.ceil(upper);
}

private double applyLogarithmicMargin(double value, double margin,
                                      boolean increase) {
    if (value <= 0.0 || margin <= 0.0) {
        return value;
    }

    double logarithm = Math.log(value) / LOG10_VALUE;
    double magnitude = Math.abs(logarithm);
    if (magnitude < 1.0) {
        magnitude = 1.0;
    }

    double adjustment = magnitude * margin;
    if (!increase) {
        adjustment = -adjustment;
    }
    return Math.pow(10.0, logarithm + adjustment);
}

private boolean requiresFractionalUpperBoundRounding(double upper,
                                                      double lower) {
    return !this.allowNegativesFlag
        && upper > 0.0
        && upper < 1.0
        && lower > 0.0;
}

private double roundFractionalUpperBound(double upper) {
    double exponent = Math.log(upper) / LOG10_VALUE;
    double multiplier = Math.pow(10.0, Math.ceil(-exponent + 0.001));

    if (multiplier > 0.0) {
        return Math.ceil(upper * multiplier) / multiplier;
    }
    return Math.ceil(upper);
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
            ? absoluteUpper / 100.0 : 0.01;

        upper = (upper + lower + adjustment) / 2.0;
        lower = (upper + lower - adjustment) / 2.0;
    }

    return new Range(lower, upper);
}