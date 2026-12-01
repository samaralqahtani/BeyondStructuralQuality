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

    boolean zeroTickFlag = false;
    for (int i = iBegCount; i <= iEndCount; i++) {
        int jEndCount = (i == iEndCount) ? 1 : 10;
        
        for (int j = 0; j < jEndCount; j++) {
            TickGenerationResult result = generateTick(this.smallLogFlag, 
                                                       zeroTickFlag, 
                                                       i, j, iBegCount, 
                                                       iEndCount, 
                                                       lowerBoundVal, 
                                                       upperBoundVal);
            
            if (result.shouldExit()) {
                return ticks;
            }
            
            zeroTickFlag = result.isZeroTickFlag();
            
            if (result.getTickVal() >= lowerBoundVal - SMALL_LOG_VALUE) {
                TickVisualProperties visualProps = createTickVisualProperties(edge);
                ticks.add(new NumberTick(new Double(result.getTickVal()), 
                                         result.getTickLabel(),
                                         visualProps.anchor, 
                                         visualProps.rotationAnchor, 
                                         visualProps.angle));
            }
        }
    }
    return ticks;
}

private boolean shouldAdjustBounds(int iBegCount, int iEndCount, double lowerBoundVal) {
    return iBegCount == iEndCount && iBegCount > 0
            && Math.pow(10, iBegCount) > lowerBoundVal;
}

private TickVisualProperties createTickVisualProperties(RectangleEdge edge) {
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
    
    return new TickVisualProperties(anchor, rotationAnchor, angle);
}

private TickGenerationResult generateTick(boolean smallLogFlag, 
                                          boolean zeroTickFlag,
                                          int i, int j, 
                                          int iBegCount, int iEndCount,
                                          double lowerBoundVal, 
                                          double upperBoundVal) {
    double tickVal;
    String tickLabel = "";
    boolean newZeroTickFlag = zeroTickFlag;
    
    if (smallLogFlag) {
        tickVal = Math.pow(10, i) + (Math.pow(10, i) * j);
        if (j == 0) {
            tickLabel = createSmallLogTickLabel(i, tickVal);
        }
    } else {
        if (zeroTickFlag) {
            --j;
        }
        tickVal = (i >= 0) ? Math.pow(10, i) + (Math.pow(10, i) * j)
                 : -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
        
        TickLabelResult labelResult = createRegularTickLabel(j, zeroTickFlag, 
                                                             i, iBegCount, 
                                                             iEndCount, 
                                                             tickVal);
        tickLabel = labelResult.label;
        newZeroTickFlag = labelResult.zeroTickFlag;
    }

    boolean shouldExit = tickVal > upperBoundVal;
    return new TickGenerationResult(tickVal, tickLabel, newZeroTickFlag, shouldExit);
}

private String createSmallLogTickLabel(int i, double tickVal) {
    if (this.log10TickLabelsFlag) {
        return "10^" + i;
    } else if (this.expTickLabelsFlag) {
        return "1e" + i;
    } else {
        return formatTickValue(i, tickVal);
    }
}

private String formatTickValue(int i, double tickVal) {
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

private TickLabelResult createRegularTickLabel(int j, boolean zeroTickFlag,
                                               int i, int iBegCount, int iEndCount,
                                               double tickVal) {
    String tickLabel = "";
    boolean newZeroTickFlag = false;
    
    if (j == 0) {
        if (!zeroTickFlag) {
            if (i > iBegCount && i < iEndCount && Math.abs(tickVal - 1.0) < 0.0001) {
                return new TickLabelResult("0", true);
            } else {
                tickLabel = createNonZeroTickLabel(i);
            }
        }
    } else {
        newZeroTickFlag = false;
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

// Helper classes to encapsulate related data
private static class TickVisualProperties {
    final TextAnchor anchor;
    final TextAnchor rotationAnchor;
    final double angle;
    
    TickVisualProperties(TextAnchor anchor, TextAnchor rotationAnchor, double angle) {
        this.anchor = anchor;
        this.rotationAnchor = rotationAnchor;
        this.angle = angle;
    }
}

private static class TickGenerationResult {
    private final double tickVal;
    private final String tickLabel;
    private final boolean zeroTickFlag;
    private final boolean shouldExit;
    
    TickGenerationResult(double tickVal, String tickLabel, boolean zeroTickFlag, boolean shouldExit) {
        this.tickVal = tickVal;
        this.tickLabel = tickLabel;
        this.zeroTickFlag = zeroTickFlag;
        this.shouldExit = shouldExit;
    }
    
    public double getTickVal() { return tickVal; }
    public String getTickLabel() { return tickLabel; }
    public boolean isZeroTickFlag() { return zeroTickFlag; }
    public boolean shouldExit() { return shouldExit; }
}

private static class TickLabelResult {
    final String label;
    final boolean zeroTickFlag;
    
    TickLabelResult(String label, boolean zeroTickFlag) {
        this.label = label;
        this.zeroTickFlag = zeroTickFlag;
    }
}