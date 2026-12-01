public void autoAdjustRange() {
    Plot plot = getPlot();
    if (!(plot instanceof ValueAxisPlot)) {
        return;
    }

    ValueAxisPlot valueAxisPlot = (ValueAxisPlot) plot;
    Range dataRange = valueAxisPlot.getDataRange(this);
    boolean dataPresent = dataRange != null;

    if (!dataPresent) {
        dataRange = getDefaultAutoRange();
    }

    validateDataRange(dataRange, dataPresent);

    double lower = calculateAutoRangeLowerBound(dataRange);
    double upper = calculateAutoRangeUpperBound(dataRange, lower);
    Range adjustedRange = ensureMinimumAutoRange(lower, upper);

    setRange(adjustedRange, false, false);
    setupSmallLogFlag();
}

private void validateDataRange(Range dataRange, boolean dataPresent) {
    if (dataPresent
            && this.strictValuesFlag
            && !this.allowNegativesFlag
            && dataRange.getLowerBound() <= 0.0) {
        throw new RuntimeException("Values less than or equal to zero "
                + "not allowed with logarithmic axis");
    }
}

private double calculateAutoRangeLowerBound(Range dataRange) {
    double lower = dataRange.getLowerBound();
    lower = applyLogarithmicMargin(lower, getLowerMargin(), false);

    if (this.autoRangeNextLogFlag) {
        lower = computeLogFloor(lower);
    }

    if (!this.allowNegativesFlag
            && lower >= 0.0
            && lower < SMALL_LOG_VALUE) {
        lower = dataRange.getLowerBound();
    }

    return lower;
}

private double calculateAutoRangeUpperBound(Range dataRange, double lower) {
    double upper = dataRange.getUpperBound();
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

private Range ensureMinimumAutoRange(double lower, double upper) {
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