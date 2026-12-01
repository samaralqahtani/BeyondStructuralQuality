public void autoAdjustRange() {
    Plot plot = getPlot();
    if (plot == null || !(plot instanceof ValueAxisPlot)) {
        return;
    }

    ValueAxisPlot vap = (ValueAxisPlot) plot;
    Range r = vap.getDataRange(this);
    if (r == null) {
        r = getDefaultAutoRange();
    }

    double lower = r.getLowerBound();
    validateLowerBound(lower);

    lower = adjustLowerMargin(lower);
    lower = adjustLowerBoundForAutoRangeNextLogFlag(lower);
    lower = adjustLowerBoundForSmallLogFlag(r, lower);

    double upper = r.getUpperBound();
    upper = adjustUpperMargin(upper);
    upper = adjustUpperBoundForSmallLogFlag(upper);
    upper = adjustUpperBoundForAutoRangeNextLogFlag(upper);

    double minRange = getAutoRangeMinimumSize();
    if (upper - lower < minRange) {
        double midPoint = (upper + lower) / 2;
        upper = midPoint + minRange / 2;
        lower = midPoint - minRange / 2;
        adjustBoundsForMinRange(upper, lower, minRange);
    }

    setRange(new Range(lower, upper), false, false);
    setupSmallLogFlag();
}

private void validateLowerBound(double lower) {
    if (this.strictValuesFlag && !this.allowNegativesFlag && lower <= 0.0) {
        throw new RuntimeException("Values less than or equal to zero not allowed with logarithmic axis");
    }
}

private double adjustLowerMargin(double lower) {
    if (lower > 0.0 && getLowerMargin() > 0.0) {
        double logLower = (Math.log(lower) / LOG10_VALUE);
        double logAbs = Math.abs(logLower) < 1.0 ? 1.0 : Math.abs(logLower);
        lower = Math.pow(10, (logLower - (logAbs * getLowerMargin())));
    }
    return lower;
}

private double adjustLowerBoundForAutoRangeNextLogFlag(double lower) {
    if (this.autoRangeNextLogFlag) {
        lower = computeLogFloor(lower);
    }
    return lower;
}

private double adjustLowerBoundForSmallLogFlag(Range r, double lower) {
    if (!this.allowNegativesFlag && lower >= 0.0 && lower < SMALL_LOG_VALUE) {
        lower = r.getLowerBound();
    }
    return lower;
}

private double adjustUpperMargin(double upper) {
    if (upper > 0.0 && getUpperMargin() > 0.0) {
        double logUpper = (Math.log(upper) / LOG10_VALUE);
        double logAbs = Math.abs(logUpper) < 1.0 ? 1.0 : Math.abs(logUpper);
        upper = Math.pow(10, (logUpper + (logAbs * getUpperMargin())));
    }
    return upper;
}

private double adjustUpperBoundForSmallLogFlag(double upper) {
    if (!this.allowNegativesFlag && upper < 1.0 && upper > 0.0) {
        double expVal = Math.ceil(-(Math.log(upper) / LOG10_VALUE) + 0.001);
        expVal = Math.pow(10, expVal);
        upper = (expVal > 0.0) ? Math.ceil(upper * expVal) / expVal : Math.ceil(upper);
    }
    return upper;
}

private double adjustUpperBoundForAutoRangeNextLogFlag(double upper) {
    if (this.autoRangeNextLogFlag) {
        upper = computeLogCeil(upper);
    } else {
        upper = Math.ceil(upper);
    }
    return upper;
}

private void adjustBoundsForMinRange(double upper, double lower, double minRange) {
    if (upper - lower < minRange) {
        double absUpper = Math.abs(upper);
        double adjVal = (absUpper > SMALL_LOG_VALUE) ? absUpper / 100.0 : 0.01;
        upper = (upper + lower + adjVal) / 2;
        lower = (upper + lower - adjVal) / 2;
    }
}