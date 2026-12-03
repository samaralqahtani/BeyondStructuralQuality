protected List refreshTicksVertical(Graphics2D g2,
                                    Rectangle2D dataArea,
                                    RectangleEdge edge)
{
    List ticks = new java.util.ArrayList();
    
    double lowerBoundVal = getLowerBoundValue();
    double upperBoundVal = getRange().getUpperBound();
    
    int iBegCount = (int) Math.rint(switchedLog10(lowerBoundVal));
    int iEndCount = (int) Math.rint(switchedLog10(upperBoundVal));
    
    if (shouldAdjustBeginCount(iBegCount, iEndCount, lowerBoundVal)) {
        --iBegCount;
    }
    
    boolean zeroTickFlag = false;
    for (int i = iBegCount; i <= iEndCount; i++) {
        int jEndCount = (i == iEndCount) ? 1 : 10;
        
        for (int j = 0; j < jEndCount; j++) {
            TickData tickData = createTickData(i, j, zeroTickFlag, lowerBoundVal, upperBoundVal);
            if (tickData.shouldExit) {
                return ticks;
            }
            
            if (tickData.tickVal >= lowerBoundVal - SMALL_LOG_VALUE) {
                TickVisualProperties props = getTickVisualProperties(edge);
                ticks.add(new NumberTick(new Double(tickData.tickVal), tickData.tickLabel,
                        props.anchor, props.rotationAnchor, props.angle));
            }
            
            zeroTickFlag = tickData.zeroTickFlag;
        }
    }
    return ticks;
}

private double getLowerBoundValue() {
    double lowerBoundVal = getRange().getLowerBound();
    if (this.smallLogFlag && lowerBoundVal < SMALL_LOG_VALUE) {
        lowerBoundVal = SMALL_LOG_VALUE;
    }
    return lowerBoundVal;
}

private boolean shouldAdjustBeginCount(int iBegCount, int iEndCount, double lowerBoundVal) {
    return iBegCount == iEndCount && iBegCount > 0
            && Math.pow(10, iBegCount) > lowerBoundVal;
}

private TickVisualProperties getTickVisualProperties(RectangleEdge edge) {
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

private TickData createTickData(int i, int j, boolean zeroTickFlag, 
                               double lowerBoundVal, double upperBoundVal) {
    double tickVal;
    String tickLabel = "";
    boolean newZeroTickFlag = zeroTickFlag;
    boolean shouldExit = false;
    
    if (this.smallLogFlag) {
        tickVal = Math.pow(10, i) + (Math.pow(10, i) * j);
        if (j == 0) {
            tickLabel = createSmallLogTickLabel(i);
        }
    } else {
        if (zeroTickFlag) {
            j--;
        }
        tickVal = calculateNonSmallLogTickValue(i, j);
        
        if (j == 0) {
            TickLabelResult result = createNonSmallLogTickLabel(i, tickVal, zeroTickFlag, 
                                                                lowerBoundVal, upperBoundVal);
            tickLabel = result.label;
            newZeroTickFlag = result.zeroTickFlag;
        } else {
            newZeroTickFlag = false;
        }
    }
    
    if (tickVal > upperBoundVal) {
        shouldExit = true;
    }
    
    return new TickData(tickVal, tickLabel, newZeroTickFlag, shouldExit);
}

private String createSmallLogTickLabel(int i) {
    if (this.log10TickLabelsFlag) {
        return "10^" + i;
    } else if (this.expTickLabelsFlag) {
        return "1e" + i;
    } else {
        return formatTickValue(i);
    }
}

private String formatTickValue(int i) {
    double tickVal = Math.pow(10, i);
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

private double calculateNonSmallLogTickValue(int i, int j) {
    if (i >= 0) {
        return Math.pow(10, i) + (Math.pow(10, i) * j);
    } else {
        return -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
    }
}

private TickLabelResult createNonSmallLogTickLabel(int i, double tickVal, 
                                                   boolean zeroTickFlag,
                                                   double lowerBoundVal, double upperBoundVal) {
    String tickLabel = "";
    boolean newZeroTickFlag = zeroTickFlag;
    
    if (!zeroTickFlag) {
        if (i > Math.rint(switchedLog10(lowerBoundVal)) && i < Math.rint(switchedLog10(upperBoundVal))
                && Math.abs(tickVal - 1.0) < 0.0001) {
            tickLabel = "0";
            newZeroTickFlag = true;
        } else {
            tickLabel = createRegularTickLabel(i);
        }
    }
    
    return new TickLabelResult(tickLabel, newZeroTickFlag);
}

private String createRegularTickLabel(int i) {
    if (this.log10TickLabelsFlag) {
        return (((i < 0) ? "-" : "") + "10^" + Math.abs(i));
    } else if (this.expTickLabelsFlag) {
        return (((i < 0) ? "-" : "") + "1e" + Math.abs(i));
    } else {
        NumberFormat format = getNumberFormatOverride();
        if (format != null) {
            return format.format(Math.pow(10, i));
        } else {
            return Long.toString((long) Math.rint(Math.pow(10, i)));
        }
    }
}

// Helper classes to encapsulate data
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

private static class TickData {
    final double tickVal;
    final String tickLabel;
    final boolean zeroTickFlag;
    final boolean shouldExit;
    
    TickData(double tickVal, String tickLabel, boolean zeroTickFlag, boolean shouldExit) {
        this.tickVal = tickVal;
        this.tickLabel = tickLabel;
        this.zeroTickFlag = zeroTickFlag;
        this.shouldExit = shouldExit;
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