protected List refreshTicksHorizontal(Graphics2D g2,
                                      Rectangle2D dataArea,
                                      RectangleEdge edge)
{
    List ticks = new java.util.ArrayList();
    Range range = getRange();
    
    // Get bounds
    double lowerBoundVal = getLowerBoundValue(range);
    double upperBoundVal = range.getUpperBound();
    
    // Calculate tick counts
    int iBegCount = (int) Math.rint(switchedLog10(lowerBoundVal));
    int iEndCount = (int) Math.rint(switchedLog10(upperBoundVal));
    
    // Adjust for single power of 10 case
    if (shouldAdjustSinglePower(iBegCount, iEndCount, lowerBoundVal)) {
        --iBegCount;
    }
    
    boolean zeroTickFlag = false;
    for (int i = iBegCount; i <= iEndCount; i++) {
        for (int j = 0; j < 10; ++j) {
            TickInfo tickInfo = createTickInfo(i, j, zeroTickFlag, lowerBoundVal, upperBoundVal);
            zeroTickFlag = tickInfo.zeroTickFlag;
            
            if (tickInfo.currentTickValue > upperBoundVal) {
                return ticks;
            }
            
            if (tickInfo.currentTickValue >= lowerBoundVal - SMALL_LOG_VALUE) {
                addTickToList(ticks, tickInfo, edge);
            }
        }
    }
    return ticks;
}

private double getLowerBoundValue(Range range) {
    double lowerBoundVal = range.getLowerBound();
    if (this.smallLogFlag && lowerBoundVal < SMALL_LOG_VALUE) {
        lowerBoundVal = SMALL_LOG_VALUE;
    }
    return lowerBoundVal;
}

private boolean shouldAdjustSinglePower(int iBegCount, int iEndCount, double lowerBoundVal) {
    return iBegCount == iEndCount && iBegCount > 0 
           && Math.pow(10, iBegCount) > lowerBoundVal;
}

private TickInfo createTickInfo(int i, int j, boolean zeroTickFlag, 
                               double lowerBoundVal, double upperBoundVal) {
    double currentTickValue;
    String tickLabel = "";
    boolean newZeroTickFlag = zeroTickFlag;
    
    if (this.smallLogFlag) {
        currentTickValue = Math.pow(10, i) + (Math.pow(10, i) * j);
        tickLabel = createSmallLogTickLabel(i, j, currentTickValue, upperBoundVal);
    } else {
        if (zeroTickFlag) {
            j--;
        }
        currentTickValue = createNonSmallLogTickValue(i, j);
        
        if (!zeroTickFlag && shouldCreateZeroTick(currentTickValue, lowerBoundVal, upperBoundVal)) {
            currentTickValue = 0.0;
            newZeroTickFlag = true;
        } else if (zeroTickFlag) {
            newZeroTickFlag = false;
        }
        
        tickLabel = createNonSmallLogTickLabel(j, i, currentTickValue, upperBoundVal);
    }
    
    return new TickInfo(currentTickValue, tickLabel, newZeroTickFlag);
}

private String createSmallLogTickLabel(int i, int j, double currentTickValue, double upperBoundVal) {
    if (this.expTickLabelsFlag || (i < 0 && currentTickValue > 0.0 && currentTickValue < 1.0)) {
        if (j == 0 || (i > -4 && j < 2) || currentTickValue >= upperBoundVal) {
            this.numberFormatterObj.setMaximumFractionDigits(-i);
            return makeTickLabel(currentTickValue, true);
        } else {
            return "";
        }
    } else {
        return (j < 1 || (i < 1 && j < 5) || (j < 4 - i) || currentTickValue >= upperBoundVal)
               ? makeTickLabel(currentTickValue) : "";
    }
}

private double createNonSmallLogTickValue(int i, int j) {
    return (i >= 0) 
           ? Math.pow(10, i) + (Math.pow(10, i) * j)
           : -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
}

private boolean shouldCreateZeroTick(double currentTickValue, double lowerBoundVal, double upperBoundVal) {
    return Math.abs(currentTickValue - 1.0) < 0.0001
           && lowerBoundVal <= 0.0 && upperBoundVal >= 0.0;
}

private String createNonSmallLogTickLabel(int j, int i, double currentTickValue, double upperBoundVal) {
    return ((this.expTickLabelsFlag && j < 2) || j < 1
            || (i < 1 && j < 5) || (j < 4 - i)
            || currentTickValue >= upperBoundVal)
           ? makeTickLabel(currentTickValue) : "";
}

private void addTickToList(List ticks, TickInfo tickInfo, RectangleEdge edge) {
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
    
    Tick tick = new NumberTick(new Double(tickInfo.currentTickValue),
                              tickInfo.tickLabel, anchor, rotationAnchor, angle);
    ticks.add(tick);
}

// Helper class to hold tick information
private static class TickInfo {
    double currentTickValue;
    String tickLabel;
    boolean zeroTickFlag;
    
    TickInfo(double currentTickValue, String tickLabel, boolean zeroTickFlag) {
        this.currentTickValue = currentTickValue;
        this.tickLabel = tickLabel;
        this.zeroTickFlag = zeroTickFlag;
    }
}