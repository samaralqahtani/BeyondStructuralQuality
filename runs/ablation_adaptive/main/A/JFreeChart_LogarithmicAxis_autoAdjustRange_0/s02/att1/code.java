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

    double lower = calculateLowerBound(r);
    double upper = calculateUpperBound(r);

    double minRange = getAutoRangeMinimumSize();
    if (upper - lower < minRange) {
        double[] bounds = adjustBoundsForMinRange(upper, lower, minRange);
        upper = bounds[0];
        lower = bounds[1];
    }

    setRange(new Range(lower, upper), false, false);
    setupSmallLogFlag();
}

private double calculateLowerBound(Range r) {
    double lower = r.getLowerBound();
    if (this.strictValuesFlag && !this.allowNegativesFlag && lower <= 0.0) {
        throw new RuntimeException("Values less than or equal to zero not allowed with logarithmic axis");
    }

    lower = applyLowerMargin(lower);
    if (this.autoRangeNextLogFlag) {
        lower = computeLogFloor(lower);
    }

    if (!this.allowNegativesFlag && lower >= 0.0 && lower < SMALL_LOG_VALUE) {
        lower = r.getLowerBound();
    }

    return lower;
}

private double applyLowerMargin(double lower) {
    final double lowerMargin = getLowerMargin();
    if (lower > 0.0 && lowerMargin > 0.0) {
        final double logLower = (Math.log(lower) / LOG10_VALUE);
        double logAbs = Math.abs(logLower) < 1.0 ? 1.0 : Math.abs(logLower);
        lower = Math.pow(10, (logLower - (logAbs * lowerMargin)));
    }
    return lower;
}

private double calculateUpperBound(Range r) {
    double upper = r.getUpperBound();
    upper = applyUpperMargin(upper);
    if (!this.allowNegativesFlag && upper < 1.0 && upper > 0.0) {
        upper = roundUpToNearestSignificantDigitForBound(upper);
    } else {
        upper = this.autoRangeNextLogFlag ? computeLogCeil(upper) : Math.ceil(upper);
    }
    return upper;
}

private double applyUpperMargin(double upper) {
    final double upperMargin = getUpperMargin();
    if (upper > 0.0 && upperMargin > 0.0) {
        final double logUpper = (Math.log(upper) / LOG10_VALUE);
        double logAbs = Math.abs(logUpper) < 1.0 ? 1.0 : Math.abs(logUpper);
        upper = Math.pow(10, (logUpper + (logAbs * upperMargin)));
    }
    return upper;
}

private double roundUpToNearestSignificantDigitForBound(double upper) {
    double expVal = Math.ceil(-(Math.log(upper) / LOG10_VALUE) + 0.001);
    double expValMultiplier = Math.pow(10, expVal);
    return (expValMultiplier > 0.0) ? Math.ceil(upper * expValMultiplier) / expValMultiplier : Math.ceil(upper);
}

private double[] adjustBoundsForMinRange(double upper, double lower, double minRange) {
    upper = (upper + lower + minRange) / 2;
    lower = (upper + lower - minRange) / 2;

    if (upper - lower < minRange) {
        double adjVal = (Math.abs(upper) > SMALL_LOG_VALUE) ? Math.abs(upper) / 100.0 : 0.01;
        upper = (upper + lower + adjVal) / 2;
        lower = (upper + lower - adjVal) / 2;
    }

    return new double[]{upper, lower};
}