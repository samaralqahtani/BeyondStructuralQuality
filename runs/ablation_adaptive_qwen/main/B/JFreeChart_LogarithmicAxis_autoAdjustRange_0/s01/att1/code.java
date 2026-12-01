public void autoAdjustRange() {
    Plot plot = getPlot();
    if (plot == null) {
        return;  // no plot, no data.
    }

    if (!(plot instanceof ValueAxisPlot)) {
        return;
    }

    ValueAxisPlot vap = (ValueAxisPlot) plot;
    Range r = vap.getDataRange(this);
    
    // Handle range determination
    double lower;
    if (r == null) {
        r = getDefaultAutoRange();
        lower = r.getLowerBound();
    } else {
        lower = r.getLowerBound();
        validateLowerBound(lower);
    }

    // Apply margins and adjustments
    lower = applyLowerMargin(lower);
    lower = adjustLowerBound(lower, r);
    
    double upper = r.getUpperBound();
    upper = applyUpperMargin(upper);
    upper = adjustUpperBound(upper, lower);

    // Ensure minimum range size
    double minRange = getAutoRangeMinimumSize();
    if (upper - lower < minRange) {
        adjustRangeForMinimumSize(minRange, upper, lower);
    }

    setRange(new Range(lower, upper), false, false);
    setupSmallLogFlag();
}

private void validateLowerBound(double lower) {
    if (this.strictValuesFlag && !this.allowNegativesFlag && lower <= 0.0) {
        throw new RuntimeException("Values less than or equal to "
                + "zero not allowed with logarithmic axis");
    }
}

private double applyLowerMargin(double lower) {
    final double lowerMargin = getLowerMargin();
    if (lower > 0.0 && lowerMargin > 0.0) {
        final double logLower = (Math.log(lower) / LOG10_VALUE);
        double logAbs = Math.abs(logLower);
        if (logAbs < 1.0) {
            logAbs = 1.0;
        }
        lower = Math.pow(10, (logLower - (logAbs * lowerMargin)));
    }
    return lower;
}

private double adjustLowerBound(double lower, Range r) {
    if (this.autoRangeNextLogFlag) {
        lower = computeLogFloor(lower);
    }

    if (!this.allowNegativesFlag && lower >= 0.0 && lower < SMALL_LOG_VALUE) {
        lower = r.getLowerBound();
    }
    return lower;
}

private double applyUpperMargin(double upper) {
    final double upperMargin = getUpperMargin();
    if (upper > 0.0 && upperMargin > 0.0) {
        final double logUpper = (Math.log(upper) / LOG10_VALUE);
        double logAbs = Math.abs(logUpper);
        if (logAbs < 1.0) {
            logAbs = 1.0;
        }
        upper = Math.pow(10, (logUpper + (logAbs * upperMargin)));
    }
    return upper;
}

private double adjustUpperBound(double upper, double lower) {
    if (!this.allowNegativesFlag && upper < 1.0 && upper > 0.0 && lower > 0.0) {
        upper = roundUpToUpperBound(upper);
    } else {
        upper = (this.autoRangeNextLogFlag) ? computeLogCeil(upper) : Math.ceil(upper);
    }
    return upper;
}

private double roundUpToUpperBound(double upper) {
    double expVal = Math.log(upper) / LOG10_VALUE;
    expVal = Math.ceil(-expVal + 0.001);
    expVal = Math.pow(10, expVal);
    return (expVal > 0.0) ? Math.ceil(upper * expVal) / expVal : Math.ceil(upper);
}

private void adjustRangeForMinimumSize(double minRange, double upper, double lower) {
    upper = (upper + lower + minRange) / 2;
    lower = (upper + lower - minRange) / 2;
    
    if (upper - lower < minRange) {
        double absUpper = Math.abs(upper);
        double adjVal = (absUpper > SMALL_LOG_VALUE) ? absUpper / 100.0 : 0.01;
        upper = (upper + lower + adjVal) / 2;
        lower = (upper + lower - adjVal) / 2;
    }
}