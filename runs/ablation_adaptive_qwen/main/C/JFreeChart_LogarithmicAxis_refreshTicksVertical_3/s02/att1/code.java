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
            TickInfo tickInfo = createTickInfo(i, j, zeroTickFlag, lowerBoundVal, upperBoundVal);
            if (tickInfo.shouldExit) {
                return ticks;
            }
            
            zeroTickFlag = tickInfo.zeroTickFlag;
            
            if (tickInfo.tickVal >= lowerBoundVal - SMALL_LOG_VALUE) {
                TickTextStyle style = createTickTextStyle(edge);
                ticks.add(new NumberTick(new Double(tickInfo.tickVal), 
                                       tickInfo.tickLabel,
                                       style.anchor, 
                                       style.rotationAnchor, 
                                       style.angle));
            }
        }
    }
    return ticks;
}

private boolean shouldAdjustBounds(int iBegCount, int iEndCount, double lowerBoundVal) {
    return iBegCount == iEndCount && iBegCount > 0 
           && Math.pow(10, iBegCount) > lowerBoundVal;
}

private TickInfo createTickInfo(int i, int j, boolean zeroTickFlag, 
                               double lowerBoundVal, double upperBoundVal) {
    double tickVal;
    String tickLabel = "";
    boolean newZeroTickFlag = zeroTickFlag;
    boolean shouldExit = false;
    
    if (this.smallLogFlag) {
        tickVal = Math.pow(10, i) + (Math.pow(10, i) * j);
        if (j == 0) {
            tickLabel = createSmallLogTickLabel(i, tickVal);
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
        }
    }
    
    if (tickVal > upperBoundVal) {
        shouldExit = true;
    }
    
    return new TickInfo(tickVal, tickLabel, newZeroTickFlag, shouldExit);
}

private String createSmallLogTickLabel(int i, double tickVal) {
    if (this.log10TickLabelsFlag) {
        return "10^" + i;
    } else if (this.expTickLabelsFlag) {
        return "1e" + i;
    } else {
        return formatTickValue(tickVal, i);
    }
}

private TickLabelResult createNonSmallLogTickLabel(int i, double tickVal, boolean zeroTickFlag,
                                                  double lowerBoundVal, double upperBoundVal) {
    String label = "";
    boolean newZeroTickFlag = false;
    
    if (!zeroTickFlag) {
        if (i > iBegCount && i < iEndCount && Math.abs(tickVal - 1.0) < 0.0001) {
            label = "0";
            newZeroTickFlag = true;
        } else {
            label = createRegularTickLabel(i, tickVal);
        }
    }
    
    return new TickLabelResult(label, newZeroTickFlag);
}

private String createRegularTickLabel(int i, double tickVal) {
    if (this.log10TickLabelsFlag) {
        return (((i < 0) ? "-" : "") + "10^" + Math.abs(i));
    } else if (this.expTickLabelsFlag) {
        return (((i < 0) ? "-" : "") + "1e" + Math.abs(i));
    } else {
        return formatTickValue(tickVal, i);
    }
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

private double calculateNonSmallLogTickValue(int i, int j) {
    if (i >= 0) {
        return Math.pow(10, i) + (Math.pow(10, i) * j);
    } else {
        return -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
    }
}

private TickTextStyle createTickTextStyle(RectangleEdge edge) {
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
    
    return new TickTextStyle(anchor, rotationAnchor, angle);
}

private static class TickInfo {
    final double tickVal;
    final String tickLabel;
    final boolean zeroTickFlag;
    final boolean shouldExit;
    
    TickInfo(double tickVal, String tickLabel, boolean zeroTickFlag, boolean shouldExit) {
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

private static class TickTextStyle {
    final TextAnchor anchor;
    final TextAnchor rotationAnchor;
    final double angle;
    
    TickTextStyle(TextAnchor anchor, TextAnchor rotationAnchor, double angle) {
        this.anchor = anchor;
        this.rotationAnchor = rotationAnchor;
        this.angle = angle;
    }
}