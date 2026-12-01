protected List refreshTicksHorizontal(Graphics2D g2,
                                      Rectangle2D dataArea,
                                      RectangleEdge edge)
{
    List ticks = new java.util.ArrayList();
    Range range = getRange();
    
    // Get bounds
    double lowerBoundVal = getAdjustedLowerBound(range.getLowerBound());
    double upperBoundVal = range.getUpperBound();
    
    // Calculate tick ranges
    int iBegCount = (int) Math.rint(switchedLog10(lowerBoundVal));
    int iEndCount = (int) Math.rint(switchedLog10(upperBoundVal));
    
    // Adjust for single power of 10 case
    if (shouldAdjustSinglePowerCase(iBegCount, iEndCount, lowerBoundVal)) {
        --iBegCount;
    }
    
    return generateTicks(iBegCount, iEndCount, lowerBoundVal, upperBoundVal, edge);
}

private double getAdjustedLowerBound(double lowerBoundVal) {
    if (this.smallLogFlag && lowerBoundVal < SMALL_LOG_VALUE) {
        return SMALL_LOG_VALUE;
    }
    return lowerBoundVal;
}

private boolean shouldAdjustSinglePowerCase(int iBegCount, int iEndCount, double lowerBoundVal) {
    return iBegCount == iEndCount && iBegCount > 0
            && Math.pow(10, iBegCount) > lowerBoundVal;
}

private List generateTicks(int iBegCount, int iEndCount, double lowerBoundVal, double upperBoundVal, RectangleEdge edge) {
    List ticks = new java.util.ArrayList();
    boolean zeroTickFlag = false;
    
    for (int i = iBegCount; i <= iEndCount; i++) {
        for (int j = 0; j < 10; ++j) {
            TickInfo tickInfo = createTickInfo(i, j, lowerBoundVal, upperBoundVal, zeroTickFlag);
            zeroTickFlag = tickInfo.zeroTickFlag;
            
            if (tickInfo.currentTickValue > upperBoundVal) {
                return ticks;
            }
            
            if (tickInfo.currentTickValue >= lowerBoundVal - SMALL_LOG_VALUE) {
                ticks.add(createNumberTick(tickInfo.currentTickValue, tickInfo.tickLabel, edge));
            }
        }
    }
    return ticks;
}

private TickInfo createTickInfo(int i, int j, double lowerBoundVal, double upperBoundVal, boolean zeroTickFlag) {
    if (this.smallLogFlag) {
        return createSmallLogTickInfo(i, j, upperBoundVal);
    } else {
        return createRegularTickInfo(i, j, lowerBoundVal, upperBoundVal, zeroTickFlag);
    }
}

private TickInfo createSmallLogTickInfo(int i, int j, double upperBoundVal) {
    double currentTickValue = Math.pow(10, i) + (Math.pow(10, i) * j);
    String tickLabel = "";
    
    if (this.expTickLabelsFlag || (i < 0 && currentTickValue > 0.0 && currentTickValue < 1.0)) {
        if (shouldShowExponentTick(j, i, currentTickValue, upperBoundVal)) {
            this.numberFormatterObj.setMaximumFractionDigits(-i);
            tickLabel = makeTickLabel(currentTickValue, true);
        }
    } else {
        if (shouldShowRegularTick(j, i, currentTickValue, upperBoundVal)) {
            tickLabel = makeTickLabel(currentTickValue);
        }
    }
    
    return new TickInfo(currentTickValue, tickLabel, false);
}

private boolean shouldShowExponentTick(int j, int i, double currentTickValue, double upperBoundVal) {
    return j == 0 || (i > -4 && j < 2) || currentTickValue >= upperBoundVal;
}

private boolean shouldShowRegularTick(int j, int i, double currentTickValue, double upperBoundVal) {
    return j < 1 || (i < 1 && j < 5) || (j < 4 - i) || currentTickValue >= upperBoundVal;
}

private TickInfo createRegularTickInfo(int i, int j, double lowerBoundVal, double upperBoundVal, boolean zeroTickFlag) {
    double currentTickValue;
    boolean newZeroTickFlag = zeroTickFlag;
    
    if (zeroTickFlag) {
        j--;
    }
    
    currentTickValue = (i >= 0)
        ? Math.pow(10, i) + (Math.pow(10, i) * j)
        : -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
    
    if (!zeroTickFlag) {
        if (Math.abs(currentTickValue - 1.0) < 0.0001
            && lowerBoundVal <= 0.0 && upperBoundVal >= 0.0) {
            currentTickValue = 0.0;
            newZeroTickFlag = true;
        }
    } else {
        newZeroTickFlag = false;
    }
    
    String tickLabel = shouldShowRegularTick(j, i, currentTickValue, upperBoundVal) 
        ? makeTickLabel(currentTickValue) : "";
        
    return new TickInfo(currentTickValue, tickLabel, newZeroTickFlag);
}

private NumberTick createNumberTick(double currentTickValue, String tickLabel, RectangleEdge edge) {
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
    
    return new NumberTick(new Double(currentTickValue), tickLabel, anchor, rotationAnchor, angle);
}

private static class TickInfo {
    final double currentTickValue;
    final String tickLabel;
    final boolean zeroTickFlag;
    
    TickInfo(double currentTickValue, String tickLabel, boolean zeroTickFlag) {
        this.currentTickValue = currentTickValue;
        this.tickLabel = tickLabel;
        this.zeroTickFlag = zeroTickFlag;
    }
}