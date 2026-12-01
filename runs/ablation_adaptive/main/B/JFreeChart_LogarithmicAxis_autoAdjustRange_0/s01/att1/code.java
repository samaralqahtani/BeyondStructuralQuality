/**
    public void autoAdjustRange() {
        Plot plot = getPlot();
        if (plot == null) {
            return;  // no plot, no data.
        }

        if (plot instanceof ValueAxisPlot) {
            ValueAxisPlot vap = (ValueAxisPlot) plot;

            Range r = vap.getDataRange(this);
            if (r == null) {
                r = getDefaultAutoRange();
            }

            checkStrictValuesFlag(r);

            double lower = calculateLowerBound(r);
            double upper = calculateUpperBound(r);

            ensureAutoRangeMinimumSize(lower, upper);

            setRange(new Range(lower, upper), false, false);
            setupSmallLogFlag();       //setup flag based on bounds values
        }
    }

    private void checkStrictValuesFlag(Range r) {
        if (this.strictValuesFlag && !this.allowNegativesFlag && r.getLowerBound() <= 0.0) {
            throw new RuntimeException("Values less than or equal to "
                    + "zero not allowed with logarithmic axis");
        }
    }

    private double calculateLowerBound(Range r) {
        double lower = r.getLowerBound();
        if (lower > 0.0 && getLowerMargin() > 0.0) {
            lower = adjustLowerMargin(lower);
        }

        if (this.autoRangeNextLogFlag) {
            lower = computeLogFloor(lower);
        }

        if (!this.allowNegativesFlag && lower >= 0.0 && lower < SMALL_LOG_VALUE) {
            lower = r.getLowerBound();
        }
        return lower;
    }

    private double adjustLowerMargin(double lower) {
        final double logLower = (Math.log(lower) / LOG10_VALUE);
        double logAbs = Math.abs(logLower) < 1.0 ? 1.0 : Math.abs(logLower);
        return Math.pow(10, (logLower - (logAbs * getLowerMargin())));
    }

    private double calculateUpperBound(Range r) {
        double upper = r.getUpperBound();
        if (upper > 0.0 && getUpperMargin() > 0.0) {
            upper = adjustUpperMargin(upper);
        }

        if (!this.allowNegativesFlag && upper < 1.0 && upper > 0.0) {
            upper = roundUpToNearestSignificantDigit(upper);
        } else {
            upper = this.autoRangeNextLogFlag ? computeLogCeil(upper) : Math.ceil(upper);
        }
        return upper;
    }

    private double adjustUpperMargin(double upper) {
        final double logUpper = (Math.log(upper) / LOG10_VALUE);
        double logAbs = Math.abs(logUpper) < 1.0 ? 1.0 : Math.abs(logUpper);
        return Math.pow(10, (logUpper + (logAbs * getUpperMargin())));
    }

    private double roundUpToNearestSignificantDigit(double upper) {
        double expVal = Math.ceil(-(Math.log(upper) / LOG10_VALUE) + 0.001);
        expVal = Math.pow(10, expVal);
        return expVal > 0.0 ? Math.ceil(upper * expVal) / expVal : Math.ceil(upper);
    }

    private void ensureAutoRangeMinimumSize(double lower, double upper) {
        double minRange = getAutoRangeMinimumSize();
        if (upper - lower < minRange) {
            upper = (upper + lower + minRange) / 2;
            lower = (upper + lower - minRange) / 2;
            if (upper - lower < minRange) {
                adjustBoundsForMinRange(lower, upper);
            }
        }
    }

    private void adjustBoundsForMinRange(double lower, double upper) {
        double absUpper = Math.abs(upper);
        double adjVal = absUpper > SMALL_LOG_VALUE ? absUpper / 100.0 : 0.01;
        upper = (upper + lower + adjVal) / 2;
        lower = (upper + lower - adjVal) / 2;
    }