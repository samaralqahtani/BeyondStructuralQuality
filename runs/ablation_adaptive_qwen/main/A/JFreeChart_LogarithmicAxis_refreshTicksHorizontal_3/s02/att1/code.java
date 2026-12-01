protected List refreshTicksHorizontal(Graphics2D g2,
                                          Rectangle2D dataArea,
                                          RectangleEdge edge)
{

        List ticks = new java.util.ArrayList();
        Range range = getRange();

        //get bounds:
        double lowerBoundVal = adjustLowerBound(range.getLowerBound());
        double upperBoundVal = range.getUpperBound();

        //get log10 versions of bounds and round to integers:
        int iBegCount = (int) Math.rint(switchedLog10(lowerBoundVal));
        int iEndCount = (int) Math.rint(switchedLog10(upperBoundVal));

        iBegCount = adjustBeginCount(iBegCount, iEndCount, lowerBoundVal);

        return generateTicks(iBegCount, iEndCount, lowerBoundVal, upperBoundVal, edge);
}

private double adjustLowerBound(double lowerBoundVal) {
    if (this.smallLogFlag && lowerBoundVal < SMALL_LOG_VALUE) {
        return SMALL_LOG_VALUE;
    }
    return lowerBoundVal;
}

private int adjustBeginCount(int iBegCount, int iEndCount, double lowerBoundVal) {
    if (iBegCount == iEndCount && iBegCount > 0
            && Math.pow(10, iBegCount) > lowerBoundVal) {
          //only 1 power of 10 value, it's > 0 and its resulting
          // tick value will be larger than lower bound of data
        return iBegCount - 1;       //decrement to generate more ticks
    }
    return iBegCount;
}

private List generateTicks(int iBegCount, int iEndCount, 
                          double lowerBoundVal, double upperBoundVal, 
                          RectangleEdge edge) {
    
    List ticks = new ArrayList();
    boolean zeroTickFlag = false;
    
    for (int i = iBegCount; i <= iEndCount; i++) {
        //for each power of 10 value; create ten ticks
        for (int j = 0; j < 10; ++j) {
            TickInfo tickInfo = createTickInfo(i, j, lowerBoundVal, 
                                              upperBoundVal, zeroTickFlag);
            
            if (tickInfo.shouldExit) {
                return ticks;
            }
            
            zeroTickFlag = tickInfo.zeroTickFlag;
            
            if (tickInfo.currentTickValue >= lowerBoundVal - SMALL_LOG_VALUE) {
                ticks.add(createNumberTick(tickInfo, edge));
            }
        }
    }
    return ticks;
}

private TickInfo createTickInfo(int i, int j, double lowerBoundVal, 
                               double upperBoundVal, boolean zeroTickFlag) {
    
    TickInfo info = new TickInfo();
    info.zeroTickFlag = zeroTickFlag;
    
    if (this.smallLogFlag) {
        return createSmallLogTickInfo(i, j, upperBoundVal);
    } else {
        return createRegularTickInfo(i, j, lowerBoundVal, upperBoundVal, zeroTickFlag);
    }
}

private TickInfo createSmallLogTickInfo(int i, int j, double upperBoundVal) {
    TickInfo info = new TickInfo();
    info.currentTickValue = Math.pow(10, i) + (Math.pow(10, i) * j);
    
    if (shouldShowSmallLogTickLabel(i, j, info.currentTickValue, upperBoundVal)) {
        info.tickLabel = makeTickLabel(info.currentTickValue, true);
        this.numberFormatterObj.setMaximumFractionDigits(-i);
    } else {
        info.tickLabel = "";
    }
    
    info.shouldExit = info.currentTickValue > upperBoundVal;
    return info;
}

private boolean shouldShowSmallLogTickLabel(int i, int j, 
                                            double currentTickValue, 
                                            double upperBoundVal) {
    return this.expTickLabelsFlag
        || (i < 0 && currentTickValue > 0.0 && currentTickValue < 1.0) ?
            (j == 0 || (i > -4 && j < 2) || currentTickValue >= upperBoundVal) :
            (j < 1 || (i < 1 && j < 5) || (j < 4 - i) || currentTickValue >= upperBoundVal);
}

private TickInfo createRegularTickInfo(int i, int j, double lowerBoundVal, 
                                      double upperBoundVal, boolean zeroTickFlag) {
    TickInfo info = new TickInfo();
    
    if (zeroTickFlag) {
        j--; // decrement to do 1.0 tick now
    }
    
    info.currentTickValue = calculateCurrentValue(i, j);
    
    if (!zeroTickFlag && shouldCreateZeroTick(info.currentTickValue, lowerBoundVal, upperBoundVal)) {
        info.currentTickValue = 0.0;
        info.zeroTickFlag = true;
    } else if (zeroTickFlag) {
        info.zeroTickFlag = false;
    }
    
    info.tickLabel = shouldShowRegularTickLabel(j, i, info.currentTickValue, upperBoundVal) 
                     ? makeTickLabel(info.currentTickValue) : "";
    
    info.shouldExit = info.currentTickValue > upperBoundVal;
    return info;
}

private double calculateCurrentValue(int i, int j) {
    return (i >= 0) 
        ? Math.pow(10, i) + (Math.pow(10, i) * j)
        : -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
}

private boolean shouldCreateZeroTick(double currentTickValue, 
                                     double lowerBoundVal, double upperBoundVal) {
    return Math.abs(currentTickValue - 1.0) < 0.0001
        && lowerBoundVal <= 0.0 && upperBoundVal >= 0.0;
}

private boolean shouldShowRegularTickLabel(int j, int i, 
                                          double currentTickValue, 
                                          double upperBoundVal) {
    return (this.expTickLabelsFlag && j < 2)
        || j < 1
        || (i < 1 && j < 5) 
        || (j < 4 - i)
        || currentTickValue >= upperBoundVal;
}

private Tick createNumberTick(TickInfo info, RectangleEdge edge) {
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

    return new NumberTick(new Double(info.currentTickValue),
                         info.tickLabel, anchor, rotationAnchor, angle);
}

// Helper class to hold tick information
private static class TickInfo {
    double currentTickValue;
    String tickLabel = "";
    boolean zeroTickFlag = false;
    boolean shouldExit = false;
}