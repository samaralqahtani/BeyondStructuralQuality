public void autoAdjustRange() {
    Plot plot = getPlot();
    if (plot == null || !(plot instanceof ValueAxisPlot)) {
        return; // No plot or not a ValueAxisPlot, no data to adjust.
    }

    ValueAxisPlot vap = (ValueAxisPlot) plot;
    Range dataRange = vap.getDataRange(this);
    Range adjustedRange = (dataRange != null) ? adjustDataRange(dataRange) : getDefaultAutoRange();

    double lower = adjustedRange.getLowerBound();
    double upper = adjustedRange.getUpperBound();

    lower = applyLowerMargin(lower);
    lower = adjustLowerForLogScale(lower, adjustedRange);

    upper = applyUpperMargin(upper);
    upper = adjustUpperForLogScale(upper, lower);

    ensureMinimumRange(lower, upper);

    setRange(new Range(lower, upper), false, false);
    setupSmallLogFlag();
}

private Range adjustDataRange(Range dataRange) {
    double lower = dataRange.getLowerBound();
    if (this.strictValuesFlag && !this.allowNegativesFlag && lower <= 0.0) {
        throw new RuntimeException("Values less than or equal to zero not allowed with logarithmic axis");
    }
    return dataRange;
}

private double applyLowerMargin(double lower) {
    if (lower > 0.0 && getLowerMargin() > 0.0) {
        double logLower = Math.log(lower) / LOG10_VALUE;
        double logAbs = Math.max(Math.abs(logLower), 1.0);
        lower = Math.pow(10, logLower - (logAbs * getLowerMargin()));
    }
    return lower;
}

private double adjustLowerForLogScale(double lower, Range dataRange) {
    if (this.autoRangeNextLogFlag) {
        lower = computeLogFloor(lower);
    }
    if (!this.allowNegativesFlag && lower >= 0.0 && lower < SMALL_LOG_VALUE) {
        lower = dataRange.getLowerBound();
    }
    return lower;
}

private double applyUpperMargin(double upper) {
    if (upper > 0.0 && getUpperMargin() > 0.0) {
        double logUpper = Math.log(upper) / LOG10_VALUE;
        double logAbs = Math.max(Math.abs(logUpper), 1.0);
        upper = Math.pow(10, logUpper + (logAbs * getUpperMargin()));
    }
    return upper;
}

private double adjustUpperForLogScale(double upper, double lower) {
    if (!this.allowNegativesFlag && upper < 1.0 && upper > 0.0 && lower > 0.0) {
        double expVal = Math.ceil(-Math.log(upper) / LOG10_VALUE + 0.001);
        expVal = Math.pow(10, expVal);
        upper = (expVal > 0.0) ? Math.ceil(upper * expVal) / expVal : Math.ceil(upper);
    } else {
        upper = this.autoRangeNextLogFlag ? computeLogCeil(upper) : Math.ceil(upper);
    }
    return upper;
}

private void ensureMinimumRange(double lower, double upper) {
    double minRange = getAutoRangeMinimumSize();
    if (upper - lower < minRange) {
        double midPoint = (upper + lower) / 2;
        upper = midPoint + minRange / 2;
        lower = midPoint - minRange / 2;

        if (upper - lower < minRange) {
            double adjustment = Math.max(Math.abs(upper) / 100.0, 0.01);
            upper = midPoint + adjustment / 2;
            lower = midPoint - adjustment / 2;
        }
    }
}