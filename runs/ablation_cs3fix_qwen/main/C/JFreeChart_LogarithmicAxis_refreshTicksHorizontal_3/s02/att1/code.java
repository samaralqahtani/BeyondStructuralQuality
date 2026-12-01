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
            TickData tickData = createTickData(i, j, zeroTickFlag, lowerBoundVal, upperBoundVal);
            
            if (tickData.currentTickValue > upperBoundVal) {
                return ticks;
            }
            
            if (tickData.currentTickValue >= lowerBoundVal - SMALL_LOG_VALUE) {
                addTickToList(ticks, tickData, edge);
            }
            
            zeroTickFlag = tickData.zeroTickFlag;
        }
    }
    return ticks;
}

private TickData createTickData(int i, int j, boolean zeroTickFlag, 
                               double lowerBoundVal, double upperBoundVal) {
    TickData data = new TickData();
    
    if (this.smallLogFlag) {
        createSmallLogTick(data, i, j, upperBoundVal);
    } else {
        createRegularTick(data, i, j, zeroTickFlag, lowerBoundVal, upperBoundVal);
    }
    
    return data;
}

private void createSmallLogTick(TickData data, int i, int j, double upperBoundVal) {
    data.currentTickValue = Math.pow(10, i) + (Math.pow(10, i) * j);
    
    if (shouldShowDetailedLabels(i, j, data.currentTickValue, upperBoundVal)) {
        this.numberFormatterObj.setMaximumFractionDigits(-i);
        data.tickLabel = makeTickLabel(data.currentTickValue, true);
    } else {
        data.tickLabel = "";
    }
}

private boolean shouldShowDetailedLabels(int i, int j, double currentTickValue, double upperBoundVal) {
    return this.expTickLabelsFlag 
           || (i < 0 && currentTickValue > 0.0 && currentTickValue < 1.0) 
           ? (j == 0 || (i > -4 && j < 2) || currentTickValue >= upperBoundVal)
           : (j < 1 || (i < 1 && j < 5) || (j < 4 - i) || currentTickValue >= upperBoundVal);
}

private void createRegularTick(TickData data, int i, int j, boolean zeroTickFlag,
                              double lowerBoundVal, double upperBoundVal) {
    if (zeroTickFlag) {
        // Adjust for zero tick
        data.adjustedJ = j - 1;
        data.currentTickValue = calculateCurrentValue(i, data.adjustedJ);
        data.zeroTickFlag = false;
    } else {
        data.currentTickValue = calculateCurrentValue(i, j);
        
        if (Math.abs(data.currentTickValue - 1.0) < 0.0001
            && lowerBoundVal <= 0.0 && upperBoundVal >= 0.0) {
            data.currentTickValue = 0.0;
            data.zeroTickFlag = true;
        } else {
            data.zeroTickFlag = false;
        }
    }
    
    data.tickLabel = shouldShowLabel(j, i, data.currentTickValue, upperBoundVal) 
                     ? makeTickLabel(data.currentTickValue) : "";
}

private double calculateCurrentValue(int i, int j) {
    return (i >= 0)
        ? Math.pow(10, i) + (Math.pow(10, i) * j)
        : -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
}

private boolean shouldShowLabel(int j, int i, double currentTickValue, double upperBoundVal) {
    return (this.expTickLabelsFlag && j < 2)
           || j < 1
           || (i < 1 && j < 5) 
           || (j < 4 - i)
           || currentTickValue >= upperBoundVal;
}

private void addTickToList(List ticks, TickData data, RectangleEdge edge) {
    TextProperties textProps = getTextProperties(edge);
    
    Tick tick = new NumberTick(new Double(data.currentTickValue),
            data.tickLabel, textProps.anchor, textProps.rotationAnchor, textProps.angle);
    ticks.add(tick);
}

private TextProperties getTextProperties(RectangleEdge edge) {
    TextProperties props = new TextProperties();
    
    if (isVerticalTickLabels()) {
        props.anchor = TextAnchor.CENTER_RIGHT;
        props.rotationAnchor = TextAnchor.CENTER_RIGHT;
        props.angle = (edge == RectangleEdge.TOP) ? Math.PI / 2.0 : -Math.PI / 2.0;
    } else {
        if (edge == RectangleEdge.TOP) {
            props.anchor = TextAnchor.BOTTOM_CENTER;
            props.rotationAnchor = TextAnchor.BOTTOM_CENTER;
        } else {
            props.anchor = TextAnchor.TOP_CENTER;
            props.rotationAnchor = TextAnchor.TOP_CENTER;
        }
        props.angle = 0.0;
    }
    
    return props;
}

// Helper classes to hold data
private static class TickData {
    double currentTickValue;
    String tickLabel = "";
    boolean zeroTickFlag = false;
    int adjustedJ;
}

private static class TextProperties {
    TextAnchor anchor;
    TextAnchor rotationAnchor;
    double angle;
}