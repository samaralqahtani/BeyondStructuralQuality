protected List refreshTicksVertical(Graphics2D g2,
                                        Rectangle2D dataArea,
                                        RectangleEdge edge)
{
    List ticks = new java.util.ArrayList();
    
    TickRange range = calculateTickRange();
    TickLabelContext context = new TickLabelContext(range.lowerBoundVal, range.upperBoundVal);
    
    int iBegCount = (int) Math.rint(switchedLog10(range.lowerBoundVal));
    int iEndCount = (int) Math.rint(switchedLog10(range.upperBoundVal));
    
    iBegCount = adjustBeginCount(iBegCount, iEndCount, range.lowerBoundVal);
    
    return generateTicks(context, iBegCount, iEndCount, edge);
}

private TickRange calculateTickRange() {
    double lowerBoundVal = getRange().getLowerBound();
    double upperBoundVal = getRange().getUpperBound();
    
    if (this.smallLogFlag && lowerBoundVal < SMALL_LOG_VALUE) {
        lowerBoundVal = SMALL_LOG_VALUE;
    }
    
    return new TickRange(lowerBoundVal, upperBoundVal);
}

private int adjustBeginCount(int iBegCount, int iEndCount, double lowerBoundVal) {
    if (iBegCount == iEndCount && iBegCount > 0
            && Math.pow(10, iBegCount) > lowerBoundVal) {
        return iBegCount - 1;
    }
    return iBegCount;
}

private List generateTicks(TickLabelContext context, int iBegCount, int iEndCount, RectangleEdge edge) {
    List ticks = new java.util.ArrayList();
    boolean zeroTickFlag = false;
    
    for (int i = iBegCount; i <= iEndCount; i++) {
        int jEndCount = (i == iEndCount) ? 1 : 10;
        
        for (int j = 0; j < jEndCount; j++) {
            TickInfo tickInfo = createTickInfo(context, i, j, zeroTickFlag);
            
            if (tickInfo.tickVal > context.upperBoundVal) {
                return ticks;
            }
            
            if (tickInfo.tickVal >= context.lowerBoundVal - SMALL_LOG_VALUE) {
                TextAnchorInfo anchorInfo = calculateTextAnchors(edge);
                ticks.add(new NumberTick(new Double(tickInfo.tickVal), 
                                       tickInfo.tickLabel,
                                       anchorInfo.anchor, 
                                       anchorInfo.rotationAnchor, 
                                       anchorInfo.angle));
            }
            
            zeroTickFlag = tickInfo.zeroTickFlag;
        }
    }
    
    return ticks;
}

private TickInfo createTickInfo(TickLabelContext context, int i, int j, boolean zeroTickFlag) {
    if (this.smallLogFlag) {
        return createSmallLogTick(context, i, j);
    } else {
        return createRegularTick(context, i, j, zeroTickFlag);
    }
}

private TickInfo createSmallLogTick(TickLabelContext context, int i, int j) {
    double tickVal = Math.pow(10, i) + (Math.pow(10, i) * j);
    String tickLabel = "";
    
    if (j == 0) {
        tickLabel = createTickLabel(i, tickVal);
    }
    
    return new TickInfo(tickVal, tickLabel, false);
}

private TickInfo createRegularTick(TickLabelContext context, int i, int j, boolean zeroTickFlag) {
    if (zeroTickFlag) {
        j--;
    }
    
    double tickVal = calculateRegularTickValue(i, j);
    String tickLabel = "";
    boolean newZeroTickFlag = false;
    
    if (j == 0) {
        if (!zeroTickFlag) {
            TickResult result = handleZeroTick(context, i, tickVal);
            tickLabel = result.label;
            tickVal = result.value;
            newZeroTickFlag = result.zeroTickFlag;
        } else {
            newZeroTickFlag = false;
        }
    } else {
        newZeroTickFlag = false;
    }
    
    return new TickInfo(tickVal, tickLabel, newZeroTickFlag);
}

private double calculateRegularTickValue(int i, int j) {
    return (i >= 0) ? Math.pow(10, i) + (Math.pow(10, i) * j)
                   : -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
}

private TickResult handleZeroTick(TickLabelContext context, int i, double tickVal) {
    if (i > iBegCount && i < iEndCount && Math.abs(tickVal - 1.0) < 0.0001) {
        return new TickResult(0.0, "0", true);
    } else {
        String label = createTickLabel(i, tickVal);
        return new TickResult(tickVal, label, false);
    }
}

private String createTickLabel(int i, double tickVal) {
    if (this.log10TickLabelsFlag) {
        return createLog10Label(i);
    } else if (this.expTickLabelsFlag) {
        return createExpLabel(i);
    } else {
        return formatTickValue(tickVal, i);
    }
}

private String createLog10Label(int i) {
    return (((i < 0) ? "-" : "") + "10^" + Math.abs(i));
}

private String createExpLabel(int i) {
    return (((i < 0) ? "-" : "") + "1e" + Math.abs(i));
}

private String formatTickValue(double tickVal, int i) {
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

private TextAnchorInfo calculateTextAnchors(RectangleEdge edge) {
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
    
    return new TextAnchorInfo(anchor, rotationAnchor, angle);
}

private static class TickRange {
    final double lowerBoundVal;
    final double upperBoundVal;
    
    TickRange(double lowerBoundVal, double upperBoundVal) {
        this.lowerBoundVal = lowerBoundVal;
        this.upperBoundVal = upperBoundVal;
    }
}

private static class TickLabelContext {
    final double lowerBoundVal;
    final double upperBoundVal;
    
    TickLabelContext(double lowerBoundVal, double upperBoundVal) {
        this.lowerBoundVal = lowerBoundVal;
        this.upperBoundVal = upperBoundVal;
    }
}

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

private static class TickResult {
    final double value;
    final String label;
    final boolean zeroTickFlag;
    
    TickResult(double value, String label, boolean zeroTickFlag) {
        this.value = value;
        this.label = label;
        this.zeroTickFlag = zeroTickFlag;
    }
}

private static class TextAnchorInfo {
    final TextAnchor anchor;
    final TextAnchor rotationAnchor;
    final double angle;
    
    TextAnchorInfo(TextAnchor anchor, TextAnchor rotationAnchor, double angle) {
        this.anchor = anchor;
        this.rotationAnchor = rotationAnchor;
        this.angle = angle;
    }
}