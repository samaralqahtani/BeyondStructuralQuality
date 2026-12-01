public void autoAdjustRange() {
    Plot plot = getPlot();
    if (!(plot instanceof ValueAxisPlot)) {
        return;
    }

    Range dataRange = getDataRange((ValueAxisPlot) plot);
    double lower = adjustLowerBound(dataRange);
    double upper = adjustUpperBound(dataRange.getUpperBound(), lower);
    Range adjustedRange = ensureMinimumRange(lower, upper);

    setRange(adjustedRange, false, false);
    setupSmallLogFlag();
}

private Range getDataRange(ValueAxisPlot plot) {
    Range dataRange = plot.getDataRange(this);
    if (dataRange == null) {
        return getDefaultAutoRange();
    }

    validateDataRange(dataRange);
    return dataRange;
}

private void validateDataRange(Range dataRange) {
    if (this.strictValuesFlag
            && !this.allowNegativesFlag
            && dataRange.getLowerBound() <= 0.0) {
        throw new RuntimeException("Values less than or equal to "
                + "zero not allowed with logarithmic axis");
    }
}

private double adjustLowerBound(Range dataRange) {
    double lower = applyLowerMargin(dataRange.getLowerBound());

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

private double applyLowerMargin(double lower) {
    if (lower <= 0.0) {
        return lower;
    }

    double margin = getLowerMargin();
    if (margin <= 0.0) {
        return lower;
    }

    double logLower = Math.log(lower) / LOG10_VALUE;
    double logAbs = Math.abs(logLower);
    if (logAbs < 1.0) {
        logAbs = 1.0;
    }

    return Math.pow(10.0, logLower - logAbs * margin);
}

private double adjustUpperBound(double upper, double lower) {
    upper = applyUpperMargin(upper);

    if (!this.allowNegativesFlag
            && upper < 1.0
            && upper > 0.0
            && lower > 0.0) {
        return roundSmallPositiveUpperBound(upper);
    }

    if (this.autoRangeNextLogFlag) {
        return computeLogCeil(upper);
    }
    return Math.ceil(upper);
}

private double applyUpperMargin(double upper) {
    if (upper <= 0.0) {
        return upper;
    }

    double margin = getUpperMargin();
    if (margin <= 0.0) {
        return upper;
    }

    double logUpper = Math.log(upper) / LOG10_VALUE;
    double logAbs = Math.abs(logUpper);
    if (logAbs < 1.0) {
        logAbs = 1.0;
    }

    return Math.pow(10.0, logUpper + logAbs * margin);
}

private double roundSmallPositiveUpperBound(double upper) {
    double exponent = Math.log(upper) / LOG10_VALUE;
    exponent = Math.ceil(-exponent + 0.001);

    double multiplier = Math.pow(10.0, exponent);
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