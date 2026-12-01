protected List refreshTicksHorizontal(Graphics2D g2,
                                      Rectangle2D dataArea,
                                      RectangleEdge edge) {

    List ticks = new java.util.ArrayList();
    Range range = getRange();
    double lowerBoundVal = adjustLowerBound(range.getLowerBound());
    double upperBoundVal = range.getUpperBound();
    
    BoundCounts boundCounts = calculateBoundCounts(lowerBoundVal, upperBoundVal);
    int iBegCount = boundCounts.beginCount;
    int iEndCount = boundCounts.endCount;

    TickGenerationContext context = new TickGenerationContext(
        lowerBoundVal, upperBoundVal, iBegCount, iEndCount, edge);

    return generateTicks(context, ticks);
}

private double adjustLowerBound(double lowerBoundVal) {
    if (this.smallLogFlag && lowerBoundVal < SMALL_LOG_VALUE) {
        return SMALL_LOG_VALUE;
    }
    return lowerBoundVal;
}

private BoundCounts calculateBoundCounts(double lowerBoundVal, double upperBoundVal) {
    int iBegCount = (int) Math.rint(switchedLog10(lowerBoundVal));
    int iEndCount = (int) Math.rint(switchedLog10(upperBoundVal));

    if (iBegCount == iEndCount && iBegCount > 0
            && Math.pow(10, iBegCount) > lowerBoundVal) {
        --iBegCount;
    }
    
    return new BoundCounts(iBegCount, iEndCount);
}

private List generateTicks(TickGenerationContext context, List ticks) {
    boolean zeroTickFlag = false;
    
    for (int i = context.iBegCount; i <= context.iEndCount; i++) {
        for (int j = 0; j < 10; ++j) {
            TickInfo tickInfo = createTickInfo(context, i, j, zeroTickFlag);
            zeroTickFlag = tickInfo.zeroTickFlag;
            
            if (shouldExitEarly(tickInfo.currentTickValue, context.upperBoundVal)) {
                return ticks;
            }
            
            if (isWithinBounds(tickInfo.currentTickValue, context.lowerBoundVal)) {
                addTickToList(ticks, tickInfo, context.edge);
            }
        }
    }
    return ticks;
}

private TickInfo createTickInfo(TickGenerationContext context, int i, int j, boolean zeroTickFlag) {
    double currentTickValue;
    String tickLabel;
    boolean newZeroTickFlag = zeroTickFlag;
    
    if (this.smallLogFlag) {
        SmallLogTickResult result = calculateSmallLogTick(context, i, j);
        currentTickValue = result.value;
        tickLabel = determineSmallLogTickLabel(result, context, i, j);
    } else {
        NonSmallLogTickResult result = calculateNonSmallLogTick(context, i, j, zeroTickFlag);
        currentTickValue = result.value;
        tickLabel = determineNonSmallLogTickLabel(result, context, i, j);
        newZeroTickFlag = result.zeroTickFlag;
    }
    
    return new TickInfo(currentTickValue, tickLabel, newZeroTickFlag);
}

private SmallLogTickResult calculateSmallLogTick(TickGenerationContext context, int i, int j) {
    double value = Math.pow(10, i) + (Math.pow(10, i) * j);
    return new SmallLogTickResult(value);
}

private String determineSmallLogTickLabel(SmallLogTickResult result, 
                                          TickGenerationContext context, int i, int j) {
    double currentTickValue = result.value;
    
    if (this.expTickLabelsFlag || (i < 0 && currentTickValue > 0.0 && currentTickValue < 1.0)) {
        if (j == 0 || (i > -4 && j < 2) || currentTickValue >= context.upperBoundVal) {
            this.numberFormatterObj.setMaximumFractionDigits(-i);
            return makeTickLabel(currentTickValue, true);
        } else {
            return "";
        }
    } else {
        boolean shouldShowLabel = (j < 1 || (i < 1 && j < 5) || (j < 4 - i)
                                 || currentTickValue >= context.upperBoundVal);
        return shouldShowLabel ? makeTickLabel(currentTickValue) : "";
    }
}

private NonSmallLogTickResult calculateNonSmallLogTick(TickGenerationContext context, 
                                                     int i, int j, boolean zeroTickFlag) {
    double value;
    boolean newZeroTickFlag = zeroTickFlag;
    
    if (zeroTickFlag) {
        j--; // decrement to do 1.0 tick now
    }
    
    if (i >= 0) {
        value = Math.pow(10, i) + (Math.pow(10, i) * j);
    } else {
        value = -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
    }
    
    if (!zeroTickFlag) {
        if (Math.abs(value - 1.0) < 0.0001
            && context.lowerBoundVal <= 0.0 && context.upperBoundVal >= 0.0) {
            value = 0.0;
            newZeroTickFlag = true;
        }
    } else {
        newZeroTickFlag = false;
    }
    
    return new NonSmallLogTickResult(value, newZeroTickFlag);
}

private String determineNonSmallLogTickLabel(NonSmallLogTickResult result,
                                            TickGenerationContext context, int i, int j) {
    double currentTickValue = result.value;
    
    boolean shouldShowLabel = ((this.expTickLabelsFlag && j < 2)
                              || j < 1
                              || (i < 1 && j < 5) || (j < 4 - i)
                              || currentTickValue >= context.upperBoundVal);
                              
    return shouldShowLabel ? makeTickLabel(currentTickValue) : "";
}

private boolean shouldExitEarly(double currentTickValue, double upperBoundVal) {
    return currentTickValue > upperBoundVal;
}

private boolean isWithinBounds(double currentTickValue, double lowerBoundVal) {
    return currentTickValue >= lowerBoundVal - SMALL_LOG_VALUE;
}

private void addTickToList(List ticks, TickInfo tickInfo, RectangleEdge edge) {
    TickLabelPositions positions = calculateTickLabelPositions(edge);
    
    Tick tick = new NumberTick(new Double(tickInfo.currentTickValue),
            tickInfo.tickLabel, positions.anchor, positions.rotationAnchor, positions.angle);
    ticks.add(tick);
}

private TickLabelPositions calculateTickLabelPositions(RectangleEdge edge) {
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
    
    return new TickLabelPositions(anchor, rotationAnchor, angle);
}

// Helper classes to encapsulate related data
private static class BoundCounts {
    final int beginCount;
    final int endCount;
    
    BoundCounts(int beginCount, int endCount) {
        this.beginCount = beginCount;
        this.endCount = endCount;
    }
}

private static class TickGenerationContext {
    final double lowerBoundVal;
    final double upperBoundVal;
    final int iBegCount;
    final int iEndCount;
    final RectangleEdge edge;
    
    TickGenerationContext(double lowerBoundVal, double upperBoundVal, 
                         int iBegCount, int iEndCount, RectangleEdge edge) {
        this.lowerBoundVal = lowerBoundVal;
        this.upperBoundVal = upperBoundVal;
        this.iBegCount = iBegCount;
        this.iEndCount = iEndCount;
        this.edge = edge;
    }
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

private static class SmallLogTickResult {
    final double value;
    
    SmallLogTickResult(double value) {
        this.value = value;
    }
}

private static class NonSmallLogTickResult {
    final double value;
    final boolean zeroTickFlag;
    
    NonSmallLogTickResult(double value, boolean zeroTickFlag) {
        this.value = value;
        this.zeroTickFlag = zeroTickFlag;
    }
}

private static class TickLabelPositions {
    final TextAnchor anchor;
    final TextAnchor rotationAnchor;
    final double angle;
    
    TickLabelPositions(TextAnchor anchor, TextAnchor rotationAnchor, double angle) {
        this.anchor = anchor;
        this.rotationAnchor = rotationAnchor;
        this.angle = angle;
    }
}