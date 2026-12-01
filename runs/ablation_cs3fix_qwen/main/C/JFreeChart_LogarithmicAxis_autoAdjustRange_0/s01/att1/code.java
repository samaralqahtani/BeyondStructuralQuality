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
    
    // Handle range calculation
    Range effectiveRange = (r == null) ? getDefaultAutoRange() : r;
    double lower = calculateLowerBound(effectiveRange, r);
    double upper = calculateUpperBound(effectiveRange);
    
    // Apply margins
    lower = applyLowerMargin(lower);
    upper = applyUpperMargin(upper);
    
    // Adjust for minimum range size
    adjustRangeForMinimumSize(lower, upper);
}

private double calculateLowerBound(Range effectiveRange, Range dataRange) {
    double lower = effectiveRange.getLowerBound();
    
    if (dataRange != null && this.strictValuesFlag 
            && !this.allowNegativesFlag && lower <= 0.0) {
        throw new RuntimeException("Values less than or equal to "
                + "zero not allowed with logarithmic axis");
    }
    
    // Apply auto range logic
    if (this.autoRangeNextLogFlag) {
        lower = computeLogFloor(lower);
    }
    
    // Handle small positive values when negatives not allowed
    if (!this.allowNegativesFlag && lower >= 0.0 && lower < SMALL_LOG_VALUE) {
        lower = effectiveRange.getLowerBound();
    }
    
    return lower;
}

private double calculateUpperBound(Range effectiveRange) {
    double upper = effectiveRange.getUpperBound();
    
    // Handle upper bound adjustment for small positive values
    if (!this.allowNegativesFlag && upper < 1.0 && upper > 0.0) {
        upper = roundUpToSignificantDigit(upper);
    } else {
        // Use log ceiling or ceiling based on flag
        upper = (this.autoRangeNextLogFlag) ? computeLogCeil(upper) : Math.ceil(upper);
    }
    
    return upper;
}

private double roundUpToSignificantDigit(double value) {
    // Get negative exponent and convert to positive
    double expVal = Math.log(value) / LOG10_VALUE;
    expVal = Math.ceil(-expVal + 0.001);
    expVal = Math.pow(10, expVal);
    
    // Multiply, round up, and divide for bound value
    return (expVal > 0.0) ? Math.ceil(value * expVal) / expVal : Math.ceil(value);
}

private double applyLowerMargin(double lower) {
    final double lowerMargin = getLowerMargin();
    if (lower > 0.0 && lowerMargin > 0.0) {
        final double logLower = Math.log(lower) / LOG10_VALUE;
        double logAbs = Math.abs(logLower);
        if (logAbs < 1.0) {
            logAbs = 1.0;
        }
        lower = Math.pow(10, (logLower - (logAbs * lowerMargin)));
    }
    return lower;
}

private double applyUpperMargin(double upper) {
    final double upperMargin = getUpperMargin();
    if (upper > 0.0 && upperMargin > 0.0) {
        final double logUpper = Math.log(upper) / LOG10_VALUE;
        double logAbs = Math.abs(logUpper);
        if (logAbs < 1.0) {
            logAbs = 1.0;
        }
        upper = Math.pow(10, (logUpper + (logAbs * upperMargin)));
    }
    return upper;
}

private void adjustRangeForMinimumSize(double lower, double upper) {
    double currentRange = upper - lower;
    double minRange = getAutoRangeMinimumSize();
    
    if (currentRange < minRange) {
        double center = (upper + lower) / 2.0;
        upper = center + (minRange / 2.0);
        lower = center - (minRange / 2.0);
        
        // Additional adjustment if still below minimum
        if (upper - lower < minRange) {
            double absUpper = Math.abs(upper);
            double adjVal = (absUpper > SMALL_LOG_VALUE) ? absUpper / 100.0 : 0.01;
            double newCenter = (upper + lower) / 2.0;
            upper = newCenter + (adjVal / 2.0);
            lower = newCenter - (adjVal / 2.0);
        }
    }
    
    setRange(new Range(lower, upper), false, false);
    setupSmallLogFlag();
}