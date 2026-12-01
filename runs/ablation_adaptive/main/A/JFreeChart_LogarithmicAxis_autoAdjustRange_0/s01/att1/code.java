public void autoAdjustRange() {
    Plot plot = getPlot();
    if (plot == null || !(plot instanceof ValueAxisPlot)) {
        return;
    }

    ValueAxisPlot vap = (ValueAxisPlot) plot;
    Range r = vap.getDataRange(this);
    r = r == null ? getDefaultAutoRange() : r;
    double lower = r.getLowerBound();

    if (this.strictValuesFlag && !this.allowNegativesFlag && lower <= 0.0) {
        throw new RuntimeException("Values less than or equal to zero not allowed with logarithmic axis");
    }

    lower = adjustLowerMargin(lower);
    lower = adjustForLogFlag(lower, r);
    double upper = adjustUpperMargin(r.getUpperBound());
    upper = adjustForNegativesFlag(upper, lower);

    double minRange = getAutoRangeMinimumSize();
    if (upper - lower < minRange) {
        double[] adjustedBounds = adjustBoundsForMinRange(upper, lower, minRange);
        upper = adjustedBounds[0];
        lower = adjustedBounds[1];
    }

    setRange(new Range(lower, upper), false, false);
    setupSmallLogFlag();
}

private double adjustLowerMargin(double lower) {
    final double lowerMargin = getLowerMargin();
    if (lower > 0.0 && lowerMargin > 0.0) {
        final double logLower = (Math.log(lower) / LOG10_VALUE);
        double logAbs = Math.abs(logLower) < 1.0 ? 1.0 : Math.abs(logLower);
        lower = Math.pow(10, (logLower - (logAbs * lowerMargin)));
    }
    return lower;
}

private double adjustForLogFlag(double lower, Range r) {
    if (this.autoRangeNextLogFlag) {
        lower = computeLogFloor(lower);
    }

    if (!this.allowNegativesFlag && lower >= 0.0 && lower < SMALL_LOG_VALUE) {
        lower = r.getLowerBound();
    }
    return lower;
}

private double adjustUpperMargin(double upper) {
    final double upperMargin = getUpperMargin();
    if (upper > 0.0 && upperMargin > 0.0) {
        final double logUpper = (Math.log(upper) / LOG10_VALUE);
        double logAbs = Math.abs(logUpper) < 1.0 ? 1.0 : Math.abs(logUpper);
        upper = Math.pow(10, (logUpper + (logAbs * upperMargin)));
    }
    return upper;
}

private double adjustForNegativesFlag(double upper, double lower) {
    if (!this.allowNegativesFlag && upper < 1.0 && upper > 0.0 && lower > 0.0) {
        double expVal = Math.ceil(-Math.log(upper) / LOG10_VALUE + 0.001);
        double expValMultiplier = Math.pow(10, expVal);
        upper = expValMultiplier > 0.0 ? Math.ceil(upper * expValMultiplier) / expValMultiplier : Math.ceil(upper);
    } else {
        upper = this.autoRangeNextLogFlag ? computeLogCeil(upper) : Math.ceil(upper);
    }
    return upper;
}

private double[] adjustBoundsForMinRange(double upper, double lower, double minRange) {
    upper = (upper + lower + minRange) / 2;
    lower = (upper + lower - minRange) / 2;
    if (upper - lower < minRange) {
        double absUpper = Math.abs(upper);
        double adjVal = absUpper > SMALL_LOG_VALUE ? absUpper / 100.0 : 0.01;
        upper = (upper + lower + adjVal) / 2;
        lower = (upper + lower - adjVal) / 2;
    }
    return new double[]{upper, lower};
}