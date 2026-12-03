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

    // Adjust for single power of 10 case
    if (shouldAdjustSinglePower(iBegCount, iEndCount, lowerBoundVal)) {
        --iBegCount;
    }

    boolean zeroTickFlag = false;
    TextAnchor anchor = getTextAnchor(edge);
    TextAnchor rotationAnchor = getRotationAnchor(edge);
    double angle = getAngle(edge);

    for (int i = iBegCount; i <= iEndCount; i++) {
        for (int j = 0; j < 10; ++j) {
            TickData tickData = createTickData(i, j, lowerBoundVal, upperBoundVal, zeroTickFlag);
            zeroTickFlag = tickData.zeroTickFlag;
            
            if (tickData.currentTickValue > upperBoundVal) {
                return ticks;
            }

            if (tickData.currentTickValue >= lowerBoundVal - SMALL_LOG_VALUE) {
                Tick tick = new NumberTick(new Double(tickData.currentTickValue),
                        tickData.tickLabel, anchor, rotationAnchor, angle);
                ticks.add(tick);
            }
        }
    }
    return ticks;
}

private double getAdjustedLowerBound(double lowerBoundVal) {
    if (this.smallLogFlag && lowerBoundVal < SMALL_LOG_VALUE) {
        return SMALL_LOG_VALUE;
    }
    return lowerBoundVal;
}

private boolean shouldAdjustSinglePower(int iBegCount, int iEndCount, double lowerBoundVal) {
    return iBegCount == iEndCount && iBegCount > 0
            && Math.pow(10, iBegCount) > lowerBoundVal;
}

private TextAnchor getTextAnchor(RectangleEdge edge) {
    if (isVerticalTickLabels()) {
        return TextAnchor.CENTER_RIGHT;
    } else {
        return (edge == RectangleEdge.TOP) ? 
            TextAnchor.BOTTOM_CENTER : TextAnchor.TOP_CENTER;
    }
}

private TextAnchor getRotationAnchor(RectangleEdge edge) {
    if (isVerticalTickLabels()) {
        return TextAnchor.CENTER_RIGHT;
    } else {
        return (edge == RectangleEdge.TOP) ? 
            TextAnchor.BOTTOM_CENTER : TextAnchor.TOP_CENTER;
    }
}

private double getAngle(RectangleEdge edge) {
    if (isVerticalTickLabels()) {
        return (edge == RectangleEdge.TOP) ? Math.PI / 2.0 : -Math.PI / 2.0;
    }
    return 0.0;
}

private class TickData {
    double currentTickValue;
    String tickLabel;
    boolean zeroTickFlag;
    
    TickData(double value, String label, boolean zeroFlag) {
        this.currentTickValue = value;
        this.tickLabel = label;
        this.zeroTickFlag = zeroFlag;
    }
}

private TickData createTickData(int i, int j, double lowerBoundVal, 
                               double upperBoundVal, boolean zeroTickFlag) {
    if (this.smallLogFlag) {
        return createSmallLogTickData(i, j, upperBoundVal);
    } else {
        return createRegularTickData(i, j, lowerBoundVal, upperBoundVal, zeroTickFlag);
    }
}

private TickData createSmallLogTickData(int i, int j, double upperBoundVal) {
    double currentTickValue = Math.pow(10, i) + (Math.pow(10, i) * j);
    String tickLabel = "";
    
    if (this.expTickLabelsFlag || (i < 0 && currentTickValue > 0.0 
                                  && currentTickValue < 1.0)) {
        if (j == 0 || (i > -4 && j < 2) || currentTickValue >= upperBoundVal) {
            this.numberFormatterObj.setMaximumFractionDigits(-i);
            tickLabel = makeTickLabel(currentTickValue, true);
        }
    } else {
        if (j < 1 || (i < 1 && j < 5) || (j < 4 - i) 
                   || currentTickValue >= upperBoundVal) {
            tickLabel = makeTickLabel(currentTickValue);
        }
    }
    
    return new TickData(currentTickValue, tickLabel, false);
}

private TickData createRegularTickData(int i, int j, double lowerBoundVal, 
                                     double upperBoundVal, boolean zeroTickFlag) {
    double currentTickValue;
    boolean newZeroTickFlag = zeroTickFlag;
    
    if (zeroTickFlag) {
        --j;
    }
    
    currentTickValue = (i >= 0) ?
        Math.pow(10, i) + (Math.pow(10, i) * j) :
        -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
        
    if (!zeroTickFlag) {
        if (Math.abs(currentTickValue - 1.0) < 0.0001
            && lowerBoundVal <= 0.0 && upperBoundVal >= 0.0) {
            currentTickValue = 0.0;
            newZeroTickFlag = true;
        }
    } else {
        newZeroTickFlag = false;
    }
    
    String tickLabel = shouldShowTickLabel(j, i, this.expTickLabelsFlag, 
                                          currentTickValue, upperBoundVal) ?
        makeTickLabel(currentTickValue) : "";
        
    return new TickData(currentTickValue, tickLabel, newZeroTickFlag);
}

private boolean shouldShowTickLabel(int j, int i, boolean expTickLabelsFlag, 
                                   double currentTickValue, double upperBoundVal) {
    return (expTickLabelsFlag && j < 2) || j < 1 || (i < 1 && j < 5) 
           || (j < 4 - i) || currentTickValue >= upperBoundVal;
}