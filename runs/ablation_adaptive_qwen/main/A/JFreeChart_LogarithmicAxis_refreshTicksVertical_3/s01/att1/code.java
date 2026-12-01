protected List refreshTicksVertical(Graphics2D g2,
                                    Rectangle2D dataArea,
                                    RectangleEdge edge)
{
    List ticks = new java.util.ArrayList();
    
    double lowerBoundVal = getRange().getLowerBound();
    if (this.smallLogFlag && lowerBoundVal < SMALL_LOG_VALUE) {
        lowerBoundVal = SMALL_LOG_VALUE;
    }
    
    double upperBoundVal = getRange().getUpperBound();
    int iBegCount = (int) Math.rint(switchedLog10(lowerBoundVal));
    int iEndCount = (int) Math.rint(switchedLog10(upperBoundVal));

    if (shouldAdjustBounds(iBegCount, iEndCount, lowerBoundVal)) {
        --iBegCount;
    }

    return generateTicks(iBegCount, iEndCount, lowerBoundVal, upperBoundVal, edge);
}

private boolean shouldAdjustBounds(int iBegCount, int iEndCount, double lowerBoundVal) {
    return iBegCount == iEndCount && iBegCount > 0
            && Math.pow(10, iBegCount) > lowerBoundVal;
}

private List generateTicks(int iBegCount, int iEndCount, 
                          double lowerBoundVal, double upperBoundVal, 
                          RectangleEdge edge) {
    List ticks = new ArrayList();
    boolean zeroTickFlag = false;
    
    for (int i = iBegCount; i <= iEndCount; i++) {
        int jEndCount = (i == iEndCount) ? 1 : 10;
        
        for (int j = 0; j < jEndCount; j++) {
            TickData tickData = createTickData(i, j, zeroTickFlag, lowerBoundVal, upperBoundVal);
            
            if (tickData.shouldExit) {
                return ticks;
            }
            
            if (tickData.tickVal >= lowerBoundVal - SMALL_LOG_VALUE) {
                Tick tick = createTick(tickData, edge);
                ticks.add(tick);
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
        data = createSmallLogTickData(i, j);
    } else {
        data = createRegularTickData(i, j, zeroTickFlag);
    }
    
    data.shouldExit = data.tickVal > upperBoundVal;
    return data;
}

private TickData createSmallLogTickData(int i, int j) {
    TickData data = new TickData();
    data.tickVal = Math.pow(10, i) + (Math.pow(10, i) * j);
    
    if (j == 0) {
        data.tickLabel = createTickLabel(i, data.tickVal);
    }
    
    return data;
}

private TickData createRegularTickData(int i, int j, boolean zeroTickFlag) {
    TickData data = new TickData();
    
    if (zeroTickFlag) {
        j--;
    }
    
    data.tickVal = (i >= 0) ? Math.pow(10, i) + (Math.pow(10, i) * j)
                   : -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
                   
    if (j == 0) {
        if (!zeroTickFlag && shouldCreateZeroTick(data.tickVal, i)) {
            data.tickVal = 0.0;
            data.zeroTickFlag = true;
            data.tickLabel = "0";
        } else {
            data.tickLabel = createTickLabel(i, data.tickVal);
        }
    }
    
    return data;
}

private boolean shouldCreateZeroTick(double tickVal, int i) {
    return Math.abs(tickVal - 1.0) < 0.0001;
}

private String createTickLabel(int i, double tickVal) {
    if (this.log10TickLabelsFlag) {
        return createLog10Label(i);
    } else if (this.expTickLabelsFlag) {
        return createExpLabel(i);
    } else {
        return formatNormalLabel(tickVal, i);
    }
}

private String createLog10Label(int i) {
    return (((i < 0) ? "-" : "") + "10^" + Math.abs(i));
}

private String createExpLabel(int i) {
    return (((i < 0) ? "-" : "") + "1e" + Math.abs(i));
}

private String formatNormalLabel(double tickVal, int i) {
    NumberFormat format = getNumberFormatOverride();
    if (format != null) {
        return format.format(tickVal);
    } else if (i >= 0) {
        return Long.toString((long) Math.rint(tickVal));
    } else {
        this.numberFormatterObj.setMaximumFractionDigits(-i);
        return this.numberFormatterObj.format(tickVal);
    }
}

private Tick createTick(TickData data, RectangleEdge edge) {
    TextAnchorInfo anchorInfo = getTextAnchorInfo(edge);
    return new NumberTick(new Double(data.tickVal), data.tickLabel,
                         anchorInfo.anchor, anchorInfo.rotationAnchor, 
                         anchorInfo.angle);
}

private TextAnchorInfo getTextAnchorInfo(RectangleEdge edge) {
    TextAnchorInfo info = new TextAnchorInfo();
    
    if (isVerticalTickLabels()) {
        info.anchor = TextAnchor.BOTTOM_CENTER;
        info.rotationAnchor = TextAnchor.BOTTOM_CENTER;
        info.angle = (edge == RectangleEdge.LEFT) ? -Math.PI / 2.0 : Math.PI / 2.0;
    } else {
        if (edge == RectangleEdge.LEFT) {
            info.anchor = TextAnchor.CENTER_RIGHT;
            info.rotationAnchor = TextAnchor.CENTER_RIGHT;
        } else {
            info.anchor = TextAnchor.CENTER_LEFT;
            info.rotationAnchor = TextAnchor.CENTER_LEFT;
        }
    }
    
    return info;
}

// Helper classes to encapsulate data
private static class TickData {
    double tickVal = 0.0;
    String tickLabel = "";
    boolean zeroTickFlag = false;
    boolean shouldExit = false;
}

private static class TextAnchorInfo {
    TextAnchor anchor;
    TextAnchor rotationAnchor;
    double angle = 0.0;
}