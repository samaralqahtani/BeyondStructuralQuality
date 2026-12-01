public void autoAdjustRange() {
    Plot plot = getPlot();
    if (plot == null) {
        return;  // no plot, no data.
    }

    if (plot instanceof ValueAxisPlot) {
        ValueAxisPlot vap = (ValueAxisPlot) plot;
        Range dataRange = vap.getDataRange(this);
        
        AutoRangeResult result = calculateAutoRange(dataRange);
        setRange(new Range(result.lower, result.upper), false, false);
        setupSmallLogFlag();
    }
}

private AutoRangeResult calculateAutoRange(Range dataRange) {
    Range effectiveRange = dataRange;
    if (effectiveRange == null) {
        effectiveRange = getDefaultAutoRange();
    }
    
    double lower = calculateLowerBound(effectiveRange, dataRange == null);
    double upper = calculateUpperBound(effectiveRange);
    
    return adjustRangeToFitMinimum(lower, upper);
}

private double calculateLowerBound(Range range, boolean isDefaultRange) {
    double lower = range.getLowerBound();
    
    if (!isDefaultRange) {
        validateLowerBound(lower);
    }
    
    lower = applyLowerMargin(lower);
    
    if (this.autoRangeNextLogFlag) {
        lower = computeLogFloor(lower);
    }
    
    if (!this.allowNegativesFlag && lower >= 0.0 && lower < SMALL_LOG_VALUE) {
        lower = range.getLowerBound();
    }
    
    return lower;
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

private double calculateUpperBound(Range range) {
    double upper = range.getUpperBound();
    upper = applyUpperMargin(upper);
    upper = adjustUpperBoundForNegatives(upper);
    return upper;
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

private double adjustUpperBoundForNegatives(double upper) {
    if (!this.allowNegativesFlag && upper < 1.0 && upper > 0.0) {
        // Round up to nearest significant digit for bound
        double expVal = Math.log(upper) / LOG10_VALUE;
        expVal = Math.ceil(-expVal + 0.001);
        expVal = Math.pow(10, expVal);
        upper = (expVal > 0.0) ? Math.ceil(upper * expVal) / expVal
            : Math.ceil(upper);
    } else {
        upper = (this.autoRangeNextLogFlag) ? computeLogCeil(upper)
            : Math.ceil(upper);
    }
    return upper;
}

private AutoRangeResult adjustRangeToFitMinimum(double lower, double upper) {
    double minRange = getAutoRangeMinimumSize();
    if (upper - lower < minRange) {
        upper = (upper + lower + minRange) / 2;
        lower = (upper + lower - minRange) / 2;
        
        if (upper - lower < minRange) {
            double absUpper = Math.abs(upper);
            double adjVal = (absUpper > SMALL_LOG_VALUE) ? absUpper / 100.0 : 0.01;
            upper = (upper + lower + adjVal) / 2;
            lower = (upper + lower - adjVal) / 2;
        }
    }
    
    return new AutoRangeResult(lower, upper);
}

private static class AutoRangeResult {
    final double lower;
    final double upper;
    
    AutoRangeResult(double lower, double upper) {
        this.lower = lower;
        this.upper = upper;
    }
}