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
    Range calculatedRange;
    if (r == null) {
        calculatedRange = getDefaultAutoRange();
    } else {
        calculatedRange = r;
    }
    
    double lower = calculateLowerBound(calculatedRange);
    double upper = calculateUpperBound(calculatedRange);
    
    // Ensure minimum range size
    double minRange = getAutoRangeMinimumSize();
    if (upper - lower < minRange) {
        adjustRangeForMinimumSize(lower, upper, minRange);
    }

    setRange(new Range(lower, upper), false, false);
    setupSmallLogFlag();
}

private double calculateLowerBound(Range range) {
    double lower = range.getLowerBound();
    
    // Validate lower bound for strict mode
    if (range != getDefaultAutoRange() && 
        this.strictValuesFlag && 
        !this.allowNegativesFlag && 
        lower <= 0.0) {
        throw new RuntimeException("Values less than or equal to "
                + "zero not allowed with logarithmic axis");
    }

    // Apply lower margin
    double lowerMargin = getLowerMargin();
    if (lower > 0.0 && lowerMargin > 0.0) {
        lower = applyLowerMargin(lower, lowerMargin);
    }

    // Adjust to log floor if needed
    if (this.autoRangeNextLogFlag) {
        lower = computeLogFloor(lower);
    }

    // Handle small positive values when negatives not allowed
    if (!this.allowNegativesFlag && lower >= 0.0 && lower < SMALL_LOG_VALUE) {
        lower = range.getLowerBound();
    }

    return lower;
}

private double calculateUpperBound(Range range) {
    double upper = range.getUpperBound();
    
    // Apply upper margin
    double upperMargin = getUpperMargin();
    if (upper > 0.0 && upperMargin > 0.0) {
        upper = applyUpperMargin(upper, upperMargin);
    }

    // Adjust upper bound based on constraints
    if (!this.allowNegativesFlag && upper < 1.0 && upper > 0.0) {
        upper = roundUpToSignificantDigit(upper);
    } else {
        upper = (this.autoRangeNextLogFlag) ? computeLogCeil(upper) : Math.ceil(upper);
    }

    return upper;
}

private double applyLowerMargin(double value, double margin) {
    double logValue = Math.log(value) / LOG10_VALUE;
    double logAbs = Math.abs(logValue);
    if (logAbs < 1.0) {
        logAbs = 1.0;
    }
    return Math.pow(10, (logValue - (logAbs * margin)));
}

private double applyUpperMargin(double value, double margin) {
    double logValue = Math.log(value) / LOG10_VALUE;
    double logAbs = Math.abs(logValue);
    if (logAbs < 1.0) {
        logAbs = 1.0;
    }
    return Math.pow(10, (logValue + (logAbs * margin)));
}

private double roundUpToSignificantDigit(double value) {
    double expVal = Math.log(value) / LOG10_VALUE;
    expVal = Math.ceil(-expVal + 0.001);
    expVal = Math.pow(10, expVal);
    return (expVal > 0.0) ? Math.ceil(value * expVal) / expVal : Math.ceil(value);
}

private void adjustRangeForMinimumSize(double lower, double upper, double minRange) {
    double midpoint = (upper + lower) / 2.0;
    double halfMinRange = minRange / 2.0;
    upper = midpoint + halfMinRange;
    lower = midpoint - halfMinRange;
    
    // Second adjustment if still below minimum
    if (upper - lower < minRange) {
        double absUpper = Math.abs(upper);
        double adjVal = (absUpper > SMALL_LOG_VALUE) ? absUpper / 100.0 : 0.01;
        midpoint = (upper + lower) / 2.0;
        upper = midpoint + adjVal / 2.0;
        lower = midpoint - adjVal / 2.0;
    }
}