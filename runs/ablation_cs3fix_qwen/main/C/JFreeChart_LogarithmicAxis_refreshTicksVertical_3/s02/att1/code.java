protected List refreshTicksVertical(Graphics2D g2,
                                    Rectangle2D dataArea,
                                    RectangleEdge edge)
{
    List ticks = new java.util.ArrayList();
    
    // Get bounds and adjust if necessary
    double lowerBoundVal = getRange().getLowerBound();
    if (this.smallLogFlag && lowerBoundVal < SMALL_LOG_VALUE) {
        lowerBoundVal = SMALL_LOG_VALUE;
    }
    double upperBoundVal = getRange().getUpperBound();
    
    // Calculate tick ranges
    int iBegCount = (int) Math.rint(switchedLog10(lowerBoundVal));
    int iEndCount = (int) Math.rint(switchedLog10(upperBoundVal));
    
    if (shouldAdjustSinglePowerTick(iBegCount, iEndCount, lowerBoundVal)) {
        --iBegCount;
    }
    
    boolean zeroTickFlag = false;
    for (int i = iBegCount; i <= iEndCount; i++) {
        int jEndCount = (i == iEndCount) ? 1 : 10;
        
        for (int j = 0; j < jEndCount; j++) {
            TickInfo tickInfo = createTickInfo(i, j, zeroTickFlag, 
                                              iBegCount, iEndCount, lowerBoundVal);
            
            if (tickInfo.tickVal > upperBoundVal) {
                return ticks;
            }
            
            if (tickInfo.tickVal >= lowerBoundVal - SMALL_LOG_VALUE) {
                TextProperties textProps = getTextProperties(edge);
                ticks.add(new NumberTick(new Double(tickInfo.tickVal), 
                                       tickInfo.tickLabel,
                                       textProps.anchor, 
                                       textProps.rotationAnchor, 
                                       textProps.angle));
            }
            
            zeroTickFlag = tickInfo.zeroTickFlag;
        }
    }
    return ticks;
}

private boolean shouldAdjustSinglePowerTick(int iBegCount, int iEndCount, 
                                          double lowerBoundVal) {
    return iBegCount == iEndCount && iBegCount > 0
            && Math.pow(10, iBegCount) > lowerBoundVal;
}

private TickInfo createTickInfo(int i, int j, boolean zeroTickFlag,
                              int iBegCount, int iEndCount, double lowerBoundVal) {
    double tickVal;
    String tickLabel = "";
    boolean newZeroTickFlag = zeroTickFlag;
    
    if (this.smallLogFlag) {
        tickVal = Math.pow(10, i) + (Math.pow(10, i) * j);
        if (j == 0) {
            tickLabel = createSmallLogTickLabel(i, tickVal);
        }
    } else {
        if (zeroTickFlag) {
            j--;
        }
        tickVal = (i >= 0) ? Math.pow(10, i) + (Math.pow(10, i) * j)
                 : -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
        
        if (j == 0) {
            TickLabelResult result = createRegularTickLabel(i, tickVal, 
                                                           zeroTickFlag, 
                                                           iBegCount, iEndCount);
            tickLabel = result.label;
            newZeroTickFlag = result.zeroTickFlag;
        } else {
            newZeroTickFlag = false;
        }
    }
    
    return new TickInfo(tickVal, tickLabel, newZeroTickFlag);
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

private TickLabelResult createRegularTickLabel(int i, double tickVal,
                                             boolean zeroTickFlag,
                                             int iBegCount, int iEndCount) {
    String tickLabel = "";
    boolean newZeroTickFlag = zeroTickFlag;
    
    if (!zeroTickFlag) {
        if (i > iBegCount && i < iEndCount && Math.abs(tickVal - 1.0) < 0.0001) {
            tickVal = 0.0;
            newZeroTickFlag = true;
            tickLabel = "0";
        } else {
            tickLabel = createNonZeroTickLabel(i);
        }
    }
    
    return new TickLabelResult(tickLabel, newZeroTickFlag);
}

private String createNonZeroTickLabel(int i) {
    if (this.log10TickLabelsFlag) {
        return (((i < 0) ? "-" : "") + "10^" + Math.abs(i));
    } else if (this.expTickLabelsFlag) {
        return (((i < 0) ? "-" : "") + "1e" + Math.abs(i));
    } else {
        NumberFormat format = getNumberFormatOverride();
        if (format != null) {
            return format.format(tickVal);
        } else {
            return Long.toString((long) Math.rint(tickVal));
        }
    }
}

private TextProperties getTextProperties(RectangleEdge edge) {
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
    
    return new TextProperties(anchor, rotationAnchor, angle);
}

// Helper classes to encapsulate related data
private static class TickInfo {
    final double tickVal;
    final String tickLabel;
    final boolean zeroTickFlag;
    
    TickInfo(double tickVal, String tickLabel, boolean zeroTickFlag) {
        this.tickVal = tickVal;
        this.tickLabel = tickLabel;
        this.zeroTickFlag = zeroTickFlag;
    }
}

private static class TickLabelResult {
    final String label;
    final boolean zeroTickFlag;
    
    TickLabelResult(String label, boolean zeroTickFlag) {
        this.label = label;
        this.zeroTickFlag = zeroTickFlag;
    }
}

private static class TextProperties {
    final TextAnchor anchor;
    final TextAnchor rotationAnchor;
    final double angle;
    
    TextProperties(TextAnchor anchor, TextAnchor rotationAnchor, double angle) {
        this.anchor = anchor;
        this.rotationAnchor = rotationAnchor;
        this.angle = angle;
    }
}