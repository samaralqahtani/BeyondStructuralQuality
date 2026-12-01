public void autoAdjustRange() {
    Plot plot = getPlot();
    if (plot == null) {
        return;
    }

    if (plot instanceof ValueAxisPlot) {
        ValueAxisPlot vap = (ValueAxisPlot) plot;
        Range r = vap.getDataRange(this);
        if (r == null) {
            r = getDefaultAutoRange();
        }
        double lower = adjustLowerBound(r);
        double upper = adjustUpperBound(r);
        adjustAutoRangeSize(lower, upper);
    }
}

private double adjustLowerBound(Range r) {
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
    final double lowerMargin;
    if (lower > 0.0 && (lowerMargin = getLowerMargin()) > 0.0) {
        final double logLower = (Math.log(lower) / LOG10_VALUE);
        double logAbs = Math.abs(logLower) < 1.0 ? 1.0 : Math.abs(logLower);
        lower = Math.pow(10, (logLower - (logAbs * lowerMargin)));
    }
    return lower;
}

private double adjustUpperBound(Range r) {
    double upper = r.getUpperBound();
    upper = applyUpperMargin(upper);
    if (!this.allowNegativesFlag && upper < 1.0 && upper > 0.0) {
        upper = roundUpToNearestSignificantDigit(upper);
    } else {
        upper = this.autoRangeNextLogFlag ? computeLogCeil(upper) : Math.ceil(upper);
    }
    return upper;
}

private double applyUpperMargin(double upper) {
    final double upperMargin;
    if (upper > 0.0 && (upperMargin = getUpperMargin()) > 0.0) {
        final double logUpper = (Math.log(upper) / LOG10_VALUE);
        double logAbs = Math.abs(logUpper) < 1.0 ? 1.0 : Math.abs(logUpper);
        upper = Math.pow(10, (logUpper + (logAbs * upperMargin)));
    }
    return upper;
}

private double roundUpToNearestSignificantDigit(double upper) {
    double expVal = Math.log(upper) / LOG10_VALUE;
    expVal = Math.ceil(-expVal + 0.001);
    expVal = Math.pow(10, expVal);
    upper = (expVal > 0.0) ? Math.ceil(upper * expVal) / expVal : Math.ceil(upper);
    return upper;
}

private void adjustAutoRangeSize(double lower, double upper) {
    double minRange = getAutoRangeMinimumSize();
    if (upper - lower < minRange) {
        upper = (upper + lower + minRange) / 2;
        lower = (upper + lower - minRange) / 2;
        if (upper - lower < minRange) {
            double adjVal = Math.abs(upper) > SMALL_LOG_VALUE ? Math.abs(upper) / 100.0 : 0.01;
            upper = (upper + lower + adjVal) / 2;
            lower = (upper + lower - adjVal) / 2;
        }
    }
    setRange(new Range(lower, upper), false, false);
    setupSmallLogFlag();
}