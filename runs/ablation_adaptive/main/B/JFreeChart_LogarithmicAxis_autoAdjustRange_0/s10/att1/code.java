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
        double lower = computeLowerBound(r);
        double upper = computeUpperBound(r);

        double minRange = getAutoRangeMinimumSize();
        if (upper - lower < minRange) {
            double average = (upper + lower) / 2;
            upper = average + minRange / 2;
            lower = average - minRange / 2;
            if (upper - lower < minRange) {
                double adjVal = (Math.abs(upper) > SMALL_LOG_VALUE) ? Math.abs(upper) / 100.0 : 0.01;
                upper = (upper + lower + adjVal) / 2;
                lower = (upper + lower - adjVal) / 2;
            }
        }

        setRange(new Range(lower, upper), false, false);
        setupSmallLogFlag();
    }
}

private double computeLowerBound(Range r) {
    double lower = r.getLowerBound();
    if (this.strictValuesFlag && !this.allowNegativesFlag && lower <= 0.0) {
        throw new RuntimeException("Values less than or equal to zero not allowed with logarithmic axis");
    }

    if (lower > 0.0 && getLowerMargin() > 0.0) {
        double logLower = (Math.log(lower) / LOG10_VALUE);
        double logAbs = Math.abs(logLower) < 1.0 ? 1.0 : logAbs;
        lower = Math.pow(10, (logLower - (logAbs * getLowerMargin())));
    }

    if (this.autoRangeNextLogFlag) {
        lower = computeLogFloor(lower);
    }

    if (!this.allowNegativesFlag && lower >= 0.0 && lower < SMALL_LOG_VALUE) {
        lower = r.getLowerBound();
    }

    return lower;
}

private double computeUpperBound(Range r) {
    double upper = r.getUpperBound();

    if (upper > 0.0 && getUpperMargin() > 0.0) {
        double logUpper = (Math.log(upper) / LOG10_VALUE);
        double logAbs = Math.abs(logUpper) < 1.0 ? 1.0 : logAbs;
        upper = Math.pow(10, (logUpper + (logAbs * getUpperMargin())));
    }

    if (!this.allowNegativesFlag && upper < 1.0 && upper > 0.0 && lower > 0.0) {
        double expVal = Math.ceil(-(Math.log(upper) / LOG10_VALUE) + 0.001);
        double expVal = Math.pow(10, expVal);
        upper = (expVal > 0.0) ? Math.ceil(upper * expVal) / expVal : Math.ceil(upper);
    } else {
        upper = (this.autoRangeNextLogFlag) ? computeLogCeil(upper) : Math.ceil(upper);
    }

    return upper;
}