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
    if (iBegCount == iEndCount && iBegCount > 0
            && Math.pow(10, iBegCount) > lowerBoundVal) {
        --iBegCount;
    }
    
    return generateTicks(ticks, lowerBoundVal, upperBoundVal, iBegCount, iEndCount, edge);
}

private double getAdjustedLowerBound(double lowerBound) {
    if (this.smallLogFlag && lowerBound < SMALL_LOG_VALUE) {
        return SMALL_LOG_VALUE;
    }
    return lowerBound;
}

private List generateTicks(List ticks, double lowerBoundVal, double upperBoundVal, 
                          int iBegCount, int iEndCount, RectangleEdge edge) {
    double currentTickValue;
    String tickLabel;
    boolean zeroTickFlag = false;
    
    for (int i = iBegCount; i <= iEndCount; i++) {
        for (int j = 0; j < 10; ++j) {
            TickInfo tickInfo = createTickValueAndLabel(i, j, lowerBoundVal, upperBoundVal, zeroTickFlag);
            currentTickValue = tickInfo.value;
            tickLabel = tickInfo.label;
            zeroTickFlag = tickInfo.zeroTickFlag;
            
            if (shouldExitLoop(currentTickValue, upperBoundVal)) {
                return ticks;
            }
            
            if (currentTickValue >= lowerBoundVal - SMALL_LOG_VALUE) {
                addTickToList(ticks, currentTickValue, tickLabel, edge);
            }
        }
    }
    return ticks;
}

private boolean shouldExitLoop(double currentTickValue, double upperBoundVal) {
    return currentTickValue > upperBoundVal;
}

private void addTickToList(List ticks, double currentTickValue, String tickLabel, RectangleEdge edge) {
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
    
    Tick tick = new NumberTick(new Double(currentTickValue), tickLabel, 
                              anchor, rotationAnchor, angle);
    ticks.add(tick);
}

private TickInfo createTickValueAndLabel(int i, int j, double lowerBoundVal, 
                                        double upperBoundVal, boolean zeroTickFlag) {
    double currentTickValue;
    String tickLabel = "";
    boolean newZeroTickFlag = zeroTickFlag;
    
    if (this.smallLogFlag) {
        currentTickValue = Math.pow(10, i) + (Math.pow(10, i) * j);
        tickLabel = createSmallLogTickLabel(i, j, currentTickValue, upperBoundVal);
    } else {
        TickCalculation calc = calculateNonSmallLogValue(i, j, lowerBoundVal, upperBoundVal, zeroTickFlag);
        currentTickValue = calc.value;
        tickLabel = calc.label;
        newZeroTickFlag = calc.zeroTickFlag;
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
        boolean showLabel = (j < 1 || (i < 1 && j < 5) || (j < 4 - i) || currentTickValue >= upperBoundVal);
        return showLabel ? makeTickLabel(currentTickValue) : "";
    }
}

private TickCalculation calculateNonSmallLogValue(int i, int j, double lowerBoundVal, 
                                                 double upperBoundVal, boolean zeroTickFlag) {
    double currentTickValue;
    boolean newZeroTickFlag = zeroTickFlag;
    String tickLabel = "";
    
    if (zeroTickFlag) {
        j--; // decrement to do 1.0 tick now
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
    
    boolean showLabel = ((this.expTickLabelsFlag && j < 2) || j < 1
                        || (i < 1 && j < 5) || (j < 4 - i) 
                        || currentTickValue >= upperBoundVal);
    tickLabel = showLabel ? makeTickLabel(currentTickValue) : "";
    
    return new TickCalculation(currentTickValue, tickLabel, newZeroTickFlag);
}

// Helper classes to encapsulate return values
private static class TickInfo {
    final double value;
    final String label;
    final boolean zeroTickFlag;
    
    TickInfo(double value, String label, boolean zeroTickFlag) {
        this.value = value;
        this.label = label;
        this.zeroTickFlag = zeroTickFlag;
    }
}

private static class TickCalculation {
    final double value;
    final String label;
    final boolean zeroTickFlag;
    
    TickCalculation(double value, String label, boolean zeroTickFlag) {
        this.value = value;
        this.label = label;
        this.zeroTickFlag = zeroTickFlag;
    }
}