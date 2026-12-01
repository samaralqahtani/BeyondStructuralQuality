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
            double midPoint = (upper + lower) / 2;
            upper = midPoint + minRange / 2;
            lower = midPoint - minRange / 2;
            if (upper - lower < minRange) {
                double adjustment = (Math.abs(upper) > SMALL_LOG_VALUE ? Math.abs(upper) : 0.01) / 100.0;
                upper = midPoint + adjustment;
                lower = midPoint - adjustment;
            }
        }

        setRange(new Range(lower, upper), false, false);
        setupSmallLogFlag();
    }
}

private double computeLowerBound(Range r) {
    double lowerBound = r.getLowerBound();
    if (this.strictValuesFlag && !this.allowNegativesFlag && lowerBound <= 0.0) {
        throw new RuntimeException("Values less than or equal to zero not allowed with logarithmic axis");
    }

    if (lowerBound > 0.0 && getLowerMargin() > 0.0) {
        double logLower = (Math.log(lowerBound) / LOG10_VALUE);
        double logAbs = Math.abs(logLower) < 1.0 ? 1.0 : logAbs;
        lowerBound = Math.pow(10, (logLower - (logAbs * getLowerMargin())));
    }

    if (this.autoRangeNextLogFlag) {
        lowerBound = computeLogFloor(lowerBound);
    }

    if (!this.allowNegativesFlag && lowerBound >= 0.0 && lowerBound < SMALL_LOG_VALUE) {
        lowerBound = r.getLowerBound();
    }

    return lowerBound;
}

private double computeUpperBound(Range r) {
    double upperBound = r.getUpperBound();

    if (upperBound > 0.0 && getUpperMargin() > 0.0) {
        double logUpper = (Math.log(upperBound) / LOG10_VALUE);
        double logAbs = Math.abs(logUpper) < 1.0 ? 1.0 : logAbs;
        upperBound = Math.pow(10, (logUpper + (logAbs * getUpperMargin())));
    }

    if (!this.allowNegativesFlag && upperBound < 1.0 && upperBound > 0.0) {
        double expVal = Math.ceil(-(Math.log(upperBound) / LOG10_VALUE) + 0.001);
        expVal = Math.pow(10, expVal);
        upperBound = (expVal > 0.0) ? Math.ceil(upperBound * expVal) / expVal : Math.ceil(upperBound);
    } else {
        upperBound = (this.autoRangeNextLogFlag) ? computeLogCeil(upperBound) : Math.ceil(upperBound);
    }

    return upperBound;
}