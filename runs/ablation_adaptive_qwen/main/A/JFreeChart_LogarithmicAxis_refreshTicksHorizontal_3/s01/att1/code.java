protected List refreshTicksHorizontal(Graphics2D g2,
                                      Rectangle2D dataArea,
                                      RectangleEdge edge) {

    List ticks = new java.util.ArrayList();
    Range range = getRange();
    double lowerBoundVal = adjustLowerBound(range.getLowerBound());
    double upperBoundVal = range.getUpperBound();
    
    TickBounds bounds = calculateTickBounds(lowerBoundVal, upperBoundVal);
    
    boolean zeroTickFlag = false;
    for (int i = bounds.beginCount; i <= bounds.endCount; i++) {
        for (int j = 0; j < 10; ++j) {
            TickValueResult result = createTickValue(i, j, lowerBoundVal, 
                                                    upperBoundVal, zeroTickFlag);
            
            if (result.currentTickValue > upperBoundVal) {
                return ticks;
            }
            
            zeroTickFlag = result.zeroTickFlag;
            
            if (shouldAddTick(result.currentTickValue, lowerBoundVal)) {
                Tick tick = createTick(result.currentTickValue, result.tickLabel, edge);
                ticks.add(tick);
            }
        }
    }
    return ticks;
}

private double adjustLowerBound(double lowerBound) {
    if (this.smallLogFlag && lowerBound < SMALL_LOG_VALUE) {
        return SMALL_LOG_VALUE;
    }
    return lowerBound;
}

private TickBounds calculateTickBounds(double lowerBound, double upperBound) {
    int iBegCount = (int) Math.rint(switchedLog10(lowerBound));
    int iEndCount = (int) Math.rint(switchedLog10(upperBound));
    
    if (iBegCount == iEndCount && iBegCount > 0
            && Math.pow(10, iBegCount) > lowerBound) {
        --iBegCount;
    }
    
    return new TickBounds(iBegCount, iEndCount);
}

private TickValueResult createTickValue(int i, int j, double lowerBound, 
                                       double upperBound, boolean zeroTickFlag) {
    double currentTickValue;
    String tickLabel = "";
    boolean newZeroTickFlag = zeroTickFlag;
    
    if (this.smallLogFlag) {
        currentTickValue = Math.pow(10, i) + (Math.pow(10, i) * j);
        tickLabel = createSmallLogTickLabel(i, j, currentTickValue, upperBound);
    } else {
        TickCalculationResult calcResult = calculateNonSmallLogValue(i, j, 
                                                                   lowerBound, 
                                                                   upperBound, 
                                                                   zeroTickFlag);
        currentTickValue = calcResult.currentTickValue;
        newZeroTickFlag = calcResult.zeroTickFlag;
        tickLabel = createNonSmallLogTickLabel(calcResult, i, j, upperBound);
    }
    
    return new TickValueResult(currentTickValue, tickLabel, newZeroTickFlag);
}

private String createSmallLogTickLabel(int i, int j, double currentValue, double upperBound) {
    if (this.expTickLabelsFlag || (i < 0 && currentValue > 0.0 && currentValue < 1.0)) {
        return createExponentStyleTickLabel(i, j, currentValue, upperBound);
    } else {
        return createRegularTickLabel(i, j, currentValue, upperBound);
    }
}

private String createExponentStyleTickLabel(int i, int j, double currentValue, double upperBound) {
    if (j == 0 || (i > -4 && j < 2) || currentValue >= upperBound) {
        this.numberFormatterObj.setMaximumFractionDigits(-i);
        return makeTickLabel(currentValue, true);
    }
    return "";
}

private String createRegularTickLabel(int i, int j, double currentValue, double upperBound) {
    if (j < 1 || (i < 1 && j < 5) || (j < 4 - i) || currentValue >= upperBound) {
        return makeTickLabel(currentValue);
    }
    return "";
}

private TickCalculationResult calculateNonSmallLogValue(int i, int j, 
                                                        double lowerBound, 
                                                        double upperBound, 
                                                        boolean zeroTickFlag) {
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
            && lowerBound <= 0.0 && upperBound >= 0.0) {
            currentTickValue = 0.0;
            newZeroTickFlag = true;
        }
    } else {
        newZeroTickFlag = false;
    }
    
    return new TickCalculationResult(currentTickValue, newZeroTickFlag);
}

private String createNonSmallLogTickLabel(TickCalculationResult result, 
                                         int i, int j, double upperBound) {
    if ((this.expTickLabelsFlag && j < 2) || j < 1
        || (i < 1 && j < 5) || (j < 4 - i)
        || result.currentTickValue >= upperBound) {
        return makeTickLabel(result.currentTickValue);
    }
    return "";
}

private boolean shouldAddTick(double tickValue, double lowerBound) {
    return tickValue >= lowerBound - SMALL_LOG_VALUE;
}

private Tick createTick(double value, String label, RectangleEdge edge) {
    TextAnchor anchor;
    TextAnchor rotationAnchor;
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

private static class TickBounds {
    final int beginCount;
    final int endCount;
    
    TickBounds(int beginCount, int endCount) {
        this.beginCount = beginCount;
        this.endCount = endCount;
    }
}

private static class TickValueResult {
    final double currentTickValue;
    final String tickLabel;
    final boolean zeroTickFlag;
    
    TickValueResult(double currentTickValue, String tickLabel, boolean zeroTickFlag) {
        this.currentTickValue = currentTickValue;
        this.tickLabel = tickLabel;
        this.zeroTickFlag = zeroTickFlag;
    }
}

private static class TickCalculationResult {
    final double currentTickValue;
    final boolean zeroTickFlag;
    
    TickCalculationResult(double currentTickValue, boolean zeroTickFlag) {
        this.currentTickValue = currentTickValue;
        this.zeroTickFlag = zeroTickFlag;
    }
}