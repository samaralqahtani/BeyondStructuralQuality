protected List refreshTicksVertical(Graphics2D g2,
                                    Rectangle2D dataArea,
                                    RectangleEdge edge)
{
    List ticks = new java.util.ArrayList();
    
    // Get bounds and adjust if necessary
    double lowerBoundVal = getRange().getLowerBound();
    double upperBoundVal = getRange().getUpperBound();
    
    if (this.smallLogFlag && lowerBoundVal < SMALL_LOG_VALUE) {
        lowerBoundVal = SMALL_LOG_VALUE;
    }
    
    // Calculate tick ranges
    int iBegCount = (int) Math.rint(switchedLog10(lowerBoundVal));
    int iEndCount = (int) Math.rint(switchedLog10(upperBoundVal));
    
    if (shouldAdjustBounds(iBegCount, iEndCount, lowerBoundVal)) {
        --iBegCount;
    }
    
    return generateTicks(iBegCount, iEndCount, lowerBoundVal, upperBoundVal, edge, ticks);
}

private boolean shouldAdjustBounds(int iBegCount, int iEndCount, double lowerBoundVal) {
    return iBegCount == iEndCount && iBegCount > 0 
           && Math.pow(10, iBegCount) > lowerBoundVal;
}

private List generateTicks(int iBegCount, int iEndCount, double lowerBoundVal, 
                          double upperBoundVal, RectangleEdge edge, List ticks) {
    boolean zeroTickFlag = false;
    
    for (int i = iBegCount; i <= iEndCount; i++) {
        int jEndCount = (i == iEndCount) ? 1 : 10;
        
        for (int j = 0; j < jEndCount; j++) {
            TickData tickData = createTickData(i, j, zeroTickFlag, lowerBoundVal, upperBoundVal);
            
            if (tickData.value > upperBoundVal) {
                return ticks;
            }
            
            if (tickData.value >= lowerBoundVal - SMALL_LOG_VALUE) {
                addTickToList(tickData, edge, ticks);
            }
            
            zeroTickFlag = tickData.zeroFlag;
        }
    }
    
    return ticks;
}

private static class TickData {
    double value;
    String label;
    boolean zeroFlag;
    
    TickData(double value, String label, boolean zeroFlag) {
        this.value = value;
        this.label = label;
        this.zeroFlag = zeroFlag;
    }
}

private TickData createTickData(int i, int j, boolean zeroTickFlag, 
                               double lowerBoundVal, double upperBoundVal) {
    if (this.smallLogFlag) {
        return createSmallLogTickData(i, j);
    } else {
        return createRegularTickData(i, j, zeroTickFlag, lowerBoundVal);
    }
}

private TickData createSmallLogTickData(int i, int j) {
    double tickVal = Math.pow(10, i) + (Math.pow(10, i) * j);
    String tickLabel = "";
    
    if (j == 0) {
        tickLabel = createSmallLogTickLabel(i, tickVal);
    }
    
    return new TickData(tickVal, tickLabel, false);
}

private String createSmallLogTickLabel(int i, double tickVal) {
    if (this.log10TickLabelsFlag) {
        return "10^" + i;
    } else if (this.expTickLabelsFlag) {
        return "1e" + i;
    } else {
        return formatSmallLogValue(i, tickVal);
    }
}

private String formatSmallLogValue(int i, double tickVal) {
    if (i >= 0) {
        NumberFormat format = getNumberFormatOverride();
        if (format != null) {
            return format.format(tickVal);
        } else {
            return Long.toString((long) Math.rint(tickVal));
        }
    } else {
        this.numberFormatterObj.setMaximumFractionDigits(-i);
        return this.numberFormatterObj.format(tickVal);
    }
}

private TickData createRegularTickData(int i, int j, boolean zeroTickFlag, 
                                      double lowerBoundVal) {
    boolean newZeroTickFlag = zeroTickFlag;
    int adjustedJ = j;
    
    if (zeroTickFlag) {
        adjustedJ--;
        newZeroTickFlag = false;
    }
    
    double tickVal = calculateRegularTickValue(i, adjustedJ);
    
    if (adjustedJ == 0) {
        if (!zeroTickFlag) {
            return createFirstTickOfGroup(i, adjustedJ, tickVal, lowerBoundVal, newZeroTickFlag);
        } else {
            return new TickData(tickVal, "", false);
        }
    } else {
        return new TickData(tickVal, "", false);
    }
}

private double calculateRegularTickValue(int i, int j) {
    if (i >= 0) {
        return Math.pow(10, i) + (Math.pow(10, i) * j);
    } else {
        return -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
    }
}

private TickData createFirstTickOfGroup(int i, int j, double tickVal, 
                                       double lowerBoundVal, boolean zeroFlag) {
    if (i > Math.rint(switchedLog10(lowerBoundVal)) && i < Math.rint(switchedLog10(getRange().getUpperBound()))
            && Math.abs(tickVal - 1.0) < 0.0001) {
        return new TickData(0.0, "0", true);
    } else {
        String tickLabel = createRegularTickLabel(i);
        return new TickData(tickVal, tickLabel, zeroFlag);
    }
}

private String createRegularTickLabel(int i) {
    if (this.log10TickLabelsFlag) {
        return (((i < 0) ? "-" : "") + "10^" + Math.abs(i));
    } else if (this.expTickLabelsFlag) {
        return (((i < 0) ? "-" : "") + "1e" + Math.abs(i));
    } else {
        NumberFormat format = getNumberFormatOverride();
        if (format != null) {
            return format.format(calculateRegularTickValue(i, 0));
        } else {
            return Long.toString((long) Math.rint(calculateRegularTickValue(i, 0)));
        }
    }
}

private void addTickToList(TickData tickData, RectangleEdge edge, List ticks) {
    TextAnchor anchor = null;
    TextAnchor rotationAnchor = null;
    double angle = 0.0;
    
    if (isVerticalTickLabels()) {
        anchor = TextAnchor.BOTTOM_CENTER;
        rotationAnchor = TextAnchor.BOTTOM_CENTER;
        angle = (edge == RectangleEdge.LEFT) ? -Math.PI / 2.0 : Math.PI / 2.0;
    } else {
        if (edge == RectangleEdge.LEFT) {
            anchor = TextAnchor.CENTER_RIGHT;
            rotationAnchor = TextAnchor.CENTER_RIGHT;
        } else {
            anchor = TextAnchor.CENTER_LEFT;
            rotationAnchor = TextAnchor.CENTER_LEFT;
        }
    }
    
    ticks.add(new NumberTick(new Double(tickData.value), tickData.label,
                            anchor, rotationAnchor, angle));
}