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
        double lower = r.getLowerBound();
        validateStrictValues(lower);
        lower = adjustLowerMargin(lower);
        lower = adjustLowerRange(lower, r);
        double upper = r.getUpperBound();
        upper = adjustUpperMargin(upper);
        upper = adjustUpperRange(upper);
        Range adjustedRange = ensureMinRange(lower, upper);
        setRange(adjustedRange, false, false);
        setupSmallLogFlag();
    }
}

private void validateStrictValues(double lower) {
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

private double adjustLowerRange(double lower, Range r) {
    if (this.autoRangeNextLogFlag) {
        lower = computeLogFloor(lower);
    }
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

private double adjustUpperRange(double upper) {
    if (!this.allowNegativesFlag && upper < 1.0 && upper > 0.0) {
        double expVal = Math.ceil(-(Math.log(upper) / LOG10_VALUE) + 0.001);
        double multiplier = Math.pow(10, expVal);
        upper = multiplier > 0.0 ? Math.ceil(upper * multiplier) / multiplier : Math.ceil(upper);
    } else {
        upper = this.autoRangeNextLogFlag ? computeLogCeil(upper) : Math.ceil(upper);
    }
    return upper;
}

private Range ensureMinRange(double lower, double upper) {
    double minRange = getAutoRangeMinimumSize();
    if (upper - lower < minRange) {
        double midPoint = (upper + lower) / 2;
        upper = midPoint + minRange / 2;
        lower = midPoint - minRange / 2;
        if (upper - lower < minRange) {
            double adjVal = Math.abs(upper) > SMALL_LOG_VALUE ? Math.abs(upper) / 100.0 : 0.01;
            upper = (upper + lower + adjVal) / 2;
            lower = (upper + lower - adjVal) / 2;
        }
    }
    return new Range(lower, upper);
}