protected List refreshTicksHorizontal(Graphics2D g2,
                                      Rectangle2D dataArea,
                                      RectangleEdge edge)
{
    List ticks = new java.util.ArrayList();
    Range range = getRange();
    
    // Get bounds
    double lowerBoundVal = getLowerBoundValue(range);
    double upperBoundVal = range.getUpperBound();
    
    // Calculate tick ranges
    int iBegCount = (int) Math.rint(switchedLog10(lowerBoundVal));
    int iEndCount = (int) Math.rint(switchedLog10(upperBoundVal));
    
    if (shouldAdjustBeginCount(iBegCount, iEndCount, lowerBoundVal)) {
        --iBegCount;
    }
    
    return generateTicks(iBegCount, iEndCount, lowerBoundVal, upperBoundVal, edge);
}

private double getLowerBoundValue(Range range) {
    double lowerBoundVal = range.getLowerBound();
    if (this.smallLogFlag && lowerBoundVal < SMALL_LOG_VALUE) {
        lowerBoundVal = SMALL_LOG_VALUE;
    }
    return lowerBoundVal;
}

private boolean shouldAdjustBeginCount(int iBegCount, int iEndCount, double lowerBoundVal) {
    return iBegCount == iEndCount && iBegCount > 0 
           && Math.pow(10, iBegCount) > lowerBoundVal;
}

private List generateTicks(int iBegCount, int iEndCount, 
                          double lowerBoundVal, double upperBoundVal, 
                          RectangleEdge edge) {
    List ticks = new java.util.ArrayList();
    boolean zeroTickFlag = false;
    
    for (int i = iBegCount; i <= iEndCount; i++) {
        for (int j = 0; j < 10; ++j) {
            TickGenerationResult result = createTick(i, j, lowerBoundVal, upperBoundVal, zeroTickFlag);
            
            if (result.currentTickValue > upperBoundVal) {
                return ticks;
            }
            
            if (result.currentTickValue >= lowerBoundVal - SMALL_LOG_VALUE) {
                Tick tick = createNumberTick(result.currentTickValue, result.tickLabel, edge);
                ticks.add(tick);
            }
            
            zeroTickFlag = result.zeroTickFlag;
        }
    }
    
    return ticks;
}

private TickGenerationResult createTick(int i, int j, double lowerBoundVal, 
                                       double upperBoundVal, boolean zeroTickFlag) {
    if (this.smallLogFlag) {
        return createSmallLogTick(i, j, upperBoundVal);
    } else {
        return createRegularTick(i, j, lowerBoundVal, upperBoundVal, zeroTickFlag);
    }
}

private TickGenerationResult createSmallLogTick(int i, int j, double upperBoundVal) {
    double currentTickValue = Math.pow(10, i) + (Math.pow(10, i) * j);
    String tickLabel = "";
    
    if (this.expTickLabelsFlag || (i < 0 && currentTickValue > 0.0 && currentTickValue < 1.0)) {
        if (j == 0 || (i > -4 && j < 2) || currentTickValue >= upperBoundVal) {
            this.numberFormatterObj.setMaximumFractionDigits(-i);
            tickLabel = makeTickLabel(currentTickValue, true);
        }
    } else {
        if (j < 1 || (i < 1 && j < 5) || (j < 4 - i) || currentTickValue >= upperBoundVal) {
            tickLabel = makeTickLabel(currentTickValue);
        }
    }
    
    return new TickGenerationResult(currentTickValue, tickLabel, false);
}

private TickGenerationResult createRegularTick(int i, int j, double lowerBoundVal, 
                                               double upperBoundVal, boolean zeroTickFlag) {
    double currentTickValue;
    boolean newZeroTickFlag = zeroTickFlag;
    
    if (zeroTickFlag) {
        --j;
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
    
    String tickLabel = ((this.expTickLabelsFlag && j < 2)
                       || j < 1
                       || (i < 1 && j < 5) 
                       || (j < 4 - i)
                       || currentTickValue >= upperBoundVal)
                       ? makeTickLabel(currentTickValue) : "";
                       
    return new TickGenerationResult(currentTickValue, tickLabel, newZeroTickFlag);
}

private Tick createNumberTick(double currentValue, String label, RectangleEdge edge) {
    TextAnchor anchor = null;
    TextAnchor rotationAnchor = null;
    double angle = 0.0;
    
    if (isVerticalTickLabels()) {
        anchor = TextAnchor.CENTER_RIGHT;
        rotationAnchor = TextAnchor.CENTER_RIGHT;
        if (edge == RectangleEdge.TOP) {
            angle = Math.PI / 2.0;
        } else {
            angle = -Math.PI / 2.0;
        }
    } else {
        if (edge == RectangleEdge.TOP) {
            anchor = TextAnchor.BOTTOM_CENTER;
            rotationAnchor = TextAnchor.BOTTOM_CENTER;
        } else {
            anchor = TextAnchor.TOP_CENTER;
            rotationAnchor = TextAnchor.TOP_CENTER;
        }
    }
    
    return new NumberTick(new Double(currentValue), label, anchor, rotationAnchor, angle);
}

private static class TickGenerationResult {
    final double currentTickValue;
    final String tickLabel;
    final boolean zeroTickFlag;
    
    TickGenerationResult(double currentTickValue, String tickLabel, boolean zeroTickFlag) {
        this.currentTickValue = currentTickValue;
        this.tickLabel = tickLabel;
        this.zeroTickFlag = zeroTickFlag;
    }
}