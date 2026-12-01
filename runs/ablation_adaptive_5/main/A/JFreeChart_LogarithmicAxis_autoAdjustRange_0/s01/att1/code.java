public void autoAdjustRange() {
    Plot plot = getPlot();
    if (!(plot instanceof ValueAxisPlot)) {
        return;
    }

    ValueAxisPlot valueAxisPlot = (ValueAxisPlot) plot;
    Range dataRange = valueAxisPlot.getDataRange(this);
    boolean hasData = dataRange != null;

    if (!hasData) {
        dataRange = getDefaultAutoRange();
    }

    validateDataRange(dataRange, hasData);

    double lower = calculateLowerBound(dataRange);
    double upper = calculateUpperBound(dataRange, lower);
    Range adjustedRange = ensureMinimumRange(lower, upper);

    setRange(adjustedRange, false, false);
    setupSmallLogFlag();
}

private void validateDataRange(Range range, boolean hasData) {
    if (hasData
            && this.strictValuesFlag
            && !this.allowNegativesFlag
            && range.getLowerBound() <= 0.0) {
        throw new RuntimeException(
                "Values less than or equal to zero not allowed with logarithmic axis");
    }
}

private double calculateLowerBound(Range range) {
    double lower = applyLogMargin(
            range.getLowerBound(), getLowerMargin(), false);

    if (this.autoRangeNextLogFlag) {
        lower = computeLogFloor(lower);
    }

    if (!this.allowNegativesFlag
            && lower >= 0.0
            && lower < SMALL_LOG_VALUE) {
        return range.getLowerBound();
    }

    return lower;
}

private double calculateUpperBound(Range range, double lower) {
    double upper = applyLogMargin(
            range.getUpperBound(), getUpperMargin(), true);

    if (shouldRoundFractionalUpperBound(upper, lower)) {
        return roundUpFractionalValue(upper);
    }

    return this.autoRangeNextLogFlag
            ? computeLogCeil(upper)
            : Math.ceil(upper);
}

private double applyLogMargin(double value, double margin, boolean increase) {
    if (value <= 0.0 || margin <= 0.0) {
        return value;
    }

    double logarithm = Math.log(value) / LOG10_VALUE;
    double magnitude = Math.max(Math.abs(logarithm), 1.0);
    double adjustment = magnitude * margin;

    return Math.pow(10.0,
            increase ? logarithm + adjustment : logarithm - adjustment);
}

private boolean shouldRoundFractionalUpperBound(
        double upper, double lower) {
    return !this.allowNegativesFlag
            && upper > 0.0
            && upper < 1.0
            && lower > 0.0;
}

private double roundUpFractionalValue(double value) {
    double exponent = Math.ceil(
            -(Math.log(value) / LOG10_VALUE) + 0.001);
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