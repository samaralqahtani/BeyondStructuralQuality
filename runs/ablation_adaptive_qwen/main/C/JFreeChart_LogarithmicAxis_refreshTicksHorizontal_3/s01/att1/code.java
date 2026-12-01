protected List refreshTicksHorizontal(Graphics2D g2,
                                      Rectangle2D dataArea,
                                      RectangleEdge edge)
{
    List ticks = new java.util.ArrayList();
    Range range = getRange();

    // Get bounds
    double lowerBoundVal = getAdjustedLowerBound(range.getLowerBound());
    double upperBoundVal = range.getUpperBound();

    // Get log10 versions and round to integers
    int iBegCount = (int) Math.rint(switchedLog10(lowerBoundVal));
    int iEndCount = (int) Math.rint(switchedLog10(upperBoundVal));

    // Adjust beginning count if needed
    iBegCount = adjustBeginningCount(iBegCount, iEndCount, lowerBoundVal);

    boolean zeroTickFlag = false;
    for (int i = iBegCount; i <= iEndCount; i++) {
        for (int j = 0; j < 10; ++j) {
            TickGenerationResult result = generateTickForPowerOfTen(
                i, j, lowerBoundVal, upperBoundVal, zeroTickFlag);
            
            if (result.shouldExit) {
                return ticks;
            }
            
            if (result.tickValue >= lowerBoundVal - SMALL_LOG_VALUE) {
                Tick tick = createTick(result.tickValue, result.tickLabel, edge);
                ticks.add(tick);
            }
            
            zeroTickFlag = result.zeroTickFlag;
        }
    }
    return ticks;
}

private double getAdjustedLowerBound(double lowerBound) {
    if (this.smallLogFlag && lowerBound < SMALL_LOG_VALUE) {
        return SMALL_LOG_VALUE;
    }
    return lowerBound;
}

private int adjustBeginningCount(int iBegCount, int iEndCount, double lowerBoundVal) {
    if (iBegCount == iEndCount && iBegCount > 0
            && Math.pow(10, iBegCount) > lowerBoundVal) {
        return iBegCount - 1;
    }
    return iBegCount;
}

private TickGenerationResult generateTickForPowerOfTen(int i, int j, 
                                                      double lowerBoundVal, 
                                                      double upperBoundVal, 
                                                      boolean zeroTickFlag) {
    double currentTickValue;
    String tickLabel = "";
    boolean newZeroTickFlag = zeroTickFlag;
    boolean shouldExit = false;

    if (this.smallLogFlag) {
        currentTickValue = Math.pow(10, i) + (Math.pow(10, i) * j);
        tickLabel = generateSmallLogTickLabel(i, j, currentTickValue, upperBoundVal);
    } else {
        TickCalculationResult calcResult = calculateNonSmallLogTickValue(
            i, j, lowerBoundVal, upperBoundVal, zeroTickFlag);
        currentTickValue = calcResult.tickValue;
        tickLabel = calcResult.tickLabel;
        newZeroTickFlag = calcResult.zeroTickFlag;
    }

    if (currentTickValue > upperBoundVal) {
        shouldExit = true;
    }

    return new TickGenerationResult(currentTickValue, tickLabel, newZeroTickFlag, shouldExit);
}

private String generateSmallLogTickLabel(int i, int j, double currentTickValue, double upperBoundVal) {
    if (this.expTickLabelsFlag || (i < 0 && currentTickValue > 0.0 && currentTickValue < 1.0)) {
        if (j == 0 || (i > -4 && j < 2) || currentTickValue >= upperBoundVal) {
            this.numberFormatterObj.setMaximumFractionDigits(-i);
            return makeTickLabel(currentTickValue, true);
        }
    } else {
        if (j < 1 || (i < 1 && j < 5) || (j < 4 - i) || currentTickValue >= upperBoundVal) {
            return makeTickLabel(currentTickValue);
        }
    }
    return "";
}

private TickCalculationResult calculateNonSmallLogTickValue(int i, int j,
                                                           double lowerBoundVal,
                                                           double upperBoundVal,
                                                           boolean zeroTickFlag) {
    double currentTickValue;
    boolean newZeroTickFlag = zeroTickFlag;
    String tickLabel = "";

    if (zeroTickFlag) {
        // If did zero tick last iteration, decrement j to do 1.0 tick now
        int adjustedJ = j - 1;
        currentTickValue = calculatePowerOfTenValue(i, adjustedJ);
    } else {
        currentTickValue = calculatePowerOfTenValue(i, j);
    }

    if (!zeroTickFlag) {
        if (Math.abs(currentTickValue - 1.0) < 0.0001
            && lowerBoundVal <= 0.0 && upperBoundVal >= 0.0) {
            currentTickValue = 0.0;
            newZeroTickFlag = true;
        }
    } else {
        newZeroTickFlag = false;
    }

    if ((this.expTickLabelsFlag && j < 2) || j < 1
        || (i < 1 && j < 5) || (j < 4 - i) || currentTickValue >= upperBoundVal) {
        tickLabel = makeTickLabel(currentTickValue);
    }

    return new TickCalculationResult(currentTickValue, tickLabel, newZeroTickFlag);
}

private double calculatePowerOfTenValue(int i, int j) {
    if (i >= 0) {
        return Math.pow(10, i) + (Math.pow(10, i) * j);
    } else {
        return -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
    }
}

private Tick createTick(double value, String label, RectangleEdge edge) {
    TextAnchor anchor = null;
    TextAnchor rotationAnchor = null;
    double angle = 0.0;
    
    if (isVerticalTickLabels()) {
        anchor = TextAnchor.CENTER_RIGHT;
        rotationAnchor = TextAnchor.CENTER_RIGHT;
        angle = (edge == RectangleEdge.TOP) ? Math.PI / 2.0 : -Math.PI / 2.0;
    } else {
        if (edge == RectangleEdge.TOP) {
            anchor = TextAnchor.BOTTOM_CENTER;
            rotationAnchor = TextAnchor.BOTTOM_CENTER;
        } else {
            anchor = TextAnchor.TOP_CENTER;
            rotationAnchor = TextAnchor.TOP_CENTER;
        }
    }

    return new NumberTick(new Double(value), label, anchor, rotationAnchor, angle);
}

// Helper classes to encapsulate return values
private static class TickGenerationResult {
    final double tickValue;
    final String tickLabel;
    final boolean zeroTickFlag;
    final boolean shouldExit;

    TickGenerationResult(double tickValue, String tickLabel, boolean zeroTickFlag, boolean shouldExit) {
        this.tickValue = tickValue;
        this.tickLabel = tickLabel;
        this.zeroTickFlag = zeroTickFlag;
        this.shouldExit = shouldExit;
    }
}

private static class TickCalculationResult {
    final double tickValue;
    final String tickLabel;
    final boolean zeroTickFlag;

    TickCalculationResult(double tickValue, String tickLabel, boolean zeroTickFlag) {
        this.tickValue = tickValue;
        this.tickLabel = tickLabel;
        this.zeroTickFlag = zeroTickFlag;
    }
}