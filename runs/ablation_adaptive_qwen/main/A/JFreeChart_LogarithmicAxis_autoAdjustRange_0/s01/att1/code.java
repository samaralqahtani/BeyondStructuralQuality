public void autoAdjustRange() {
    Plot plot = getPlot();
    if (plot == null) {
        return;  // no plot, no data.
    }

    if (plot instanceof ValueAxisPlot) {
        ValueAxisPlot vap = (ValueAxisPlot) plot;
        Range dataRange = vap.getDataRange(this);
        
        AutoRangeBounds bounds = calculateAutoRangeBounds(dataRange);
        applyMarginsToBounds(bounds);
        adjustBoundsForLogScale(bounds);
        enforceMinimumRangeSize(bounds);
        
        setRange(new Range(bounds.lower, bounds.upper), false, false);
        setupSmallLogFlag();
    }
}

private AutoRangeBounds calculateAutoRangeBounds(Range dataRange) {
    AutoRangeBounds bounds = new AutoRangeBounds();
    
    if (dataRange == null) {
        // no real data present
        Range defaultRange = getDefaultAutoRange();
        bounds.lower = defaultRange.getLowerBound();
        bounds.upper = defaultRange.getUpperBound();
    } else {
        // actual data is present
        bounds.lower = dataRange.getLowerBound();
        bounds.upper = dataRange.getUpperBound();
        
        if (this.strictValuesFlag && !this.allowNegativesFlag && bounds.lower <= 0.0) {
            throw new RuntimeException("Values less than or equal to "
                    + "zero not allowed with logarithmic axis");
        }
    }
    
    return bounds;
}

private void applyMarginsToBounds(AutoRangeBounds bounds) {
    bounds.lower = applyLowerMargin(bounds.lower);
    bounds.upper = applyUpperMargin(bounds.upper);
}

private double applyLowerMargin(double lower) {
    final double lowerMargin;
    if (lower > 0.0 && (lowerMargin = getLowerMargin()) > 0.0) {
        final double logLower = (Math.log(lower) / LOG10_VALUE);
        double logAbs = Math.abs(logLower);
        if (logAbs < 1.0) {
            logAbs = 1.0;
        }
        return Math.pow(10, (logLower - (logAbs * lowerMargin)));
    }
    return lower;
}

private double applyUpperMargin(double upper) {
    final double upperMargin;
    if (upper > 0.0 && (upperMargin = getUpperMargin()) > 0.0) {
        final double logUpper = (Math.log(upper) / LOG10_VALUE);
        double logAbs = Math.abs(logUpper);
        if (logAbs < 1.0) {
            logAbs = 1.0;
        }
        return Math.pow(10, (logUpper + (logAbs * upperMargin)));
    }
    return upper;
}

private void adjustBoundsForLogScale(AutoRangeBounds bounds) {
    if (this.autoRangeNextLogFlag) {
        bounds.lower = computeLogFloor(bounds.lower);
    }

    if (!this.allowNegativesFlag && bounds.lower >= 0.0 && bounds.lower < SMALL_LOG_VALUE) {
        // negatives not allowed and lower range bound is zero
        // use data range bound instead - handled in caller
    }

    if (!this.allowNegativesFlag && bounds.upper < 1.0 && bounds.upper > 0.0 && bounds.lower > 0.0) {
        bounds.upper = roundUpToSignificantDigit(bounds.upper);
    } else {
        bounds.upper = (this.autoRangeNextLogFlag) ? computeLogCeil(bounds.upper) : Math.ceil(bounds.upper);
    }
}

private double roundUpToSignificantDigit(double value) {
    double expVal = Math.log(value) / LOG10_VALUE;
    expVal = Math.ceil(-expVal + 0.001);
    expVal = Math.pow(10, expVal);
    return (expVal > 0.0) ? Math.ceil(value * expVal) / expVal : Math.ceil(value);
}

private void enforceMinimumRangeSize(AutoRangeBounds bounds) {
    double minRange = getAutoRangeMinimumSize();
    if (bounds.upper - bounds.lower < minRange) {
        double midpoint = (bounds.upper + bounds.lower) / 2;
        bounds.upper = midpoint + minRange / 2;
        bounds.lower = midpoint - minRange / 2;
        
        // if autorange still below minimum then adjust by 1%
        if (bounds.upper - bounds.lower < minRange) {
            double absUpper = Math.abs(bounds.upper);
            double adjVal = (absUpper > SMALL_LOG_VALUE) ? absUpper / 100.0 : 0.01;
            double newMidpoint = (bounds.upper + bounds.lower) / 2;
            bounds.upper = newMidpoint + adjVal / 2;
            bounds.lower = newMidpoint - adjVal / 2;
        }
    }
}

private static class AutoRangeBounds {
    double lower;
    double upper;
}