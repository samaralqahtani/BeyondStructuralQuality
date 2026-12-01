protected List refreshTicksVertical(Graphics2D g2,
                                    Rectangle2D dataArea,
                                    RectangleEdge edge)
{
    List ticks = new java.util.ArrayList();
    
    double lowerBoundVal = getLowerBoundValue();
    double upperBoundVal = getRange().getUpperBound();
    
    int iBegCount = (int) Math.rint(switchedLog10(lowerBoundVal));
    int iEndCount = (int) Math.rint(switchedLog10(upperBoundVal));
    
    iBegCount = adjustBeginCount(iBegCount, iEndCount, lowerBoundVal);
    
    boolean zeroTickFlag = false;
    for (int i = iBegCount; i <= iEndCount; i++) {
        int jEndCount = (i == iEndCount) ? 1 : 10;
        
        for (int j = 0; j < jEndCount; j++) {
            TickInfo tickInfo = createTickInfo(i, j, lowerBoundVal, upperBoundVal, zeroTickFlag);
            zeroTickFlag = tickInfo.zeroTickFlag;
            
            if (shouldExitMethod(tickInfo.tickVal, upperBoundVal)) {
                return ticks;
            }
            
            if (tickInfo.tickVal >= lowerBoundVal - SMALL_LOG_VALUE) {
                Tick tick = createNumberTick(tickInfo, edge);
                ticks.add(tick);
            }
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

private int adjustBeginCount(int iBegCount, int iEndCount, double lowerBoundVal) {
    if (iBegCount == iEndCount && iBegCount > 0
            && Math.pow(10, iBegCount) > lowerBoundVal) {
        --iBegCount;
    }
    return iBegCount;
}

private TickInfo createTickInfo(int i, int j, double lowerBoundVal, 
                               double upperBoundVal, boolean zeroTickFlag) {
    double tickVal;
    String tickLabel = "";
    boolean newZeroTickFlag = zeroTickFlag;
    
    if (this.smallLogFlag) {
        tickVal = Math.pow(10, i) + (Math.pow(10, i) * j);
        if (j == 0) {
            tickLabel = createSmallLogTickLabel(i, tickVal);
        }
    } else {
        tickVal = calculateNonSmallLogTickValue(i, j, zeroTickFlag);
        TickLabelResult result = createNonSmallLogTickLabel(i, j, tickVal, 
                                                           lowerBoundVal, upperBoundVal, zeroTickFlag);
        tickLabel = result.label;
        newZeroTickFlag = result.zeroTickFlag;
    }
    
    return new TickInfo(tickVal, tickLabel, newZeroTickFlag);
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

private String formatTickValue(double tickVal, int i) {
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

private double calculateNonSmallLogTickValue(int i, int j, boolean zeroTickFlag) {
    if (zeroTickFlag) {
        j--;
    }
    return (i >= 0) ? Math.pow(10, i) + (Math.pow(10, i) * j)
                   : -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
}

private TickLabelResult createNonSmallLogTickLabel(int i, int j, double tickVal,
                                                  double lowerBoundVal, double upperBoundVal,
                                                  boolean zeroTickFlag) {
    String tickLabel = "";
    boolean newZeroTickFlag = zeroTickFlag;
    
    if (j == 0) {
        if (!zeroTickFlag) {
            if (i > iBegCount(i, lowerBoundVal, upperBoundVal) && 
                i < iEndCount(i, lowerBoundVal, upperBoundVal) &&
                Math.abs(tickVal - 1.0) < 0.0001) {
                return new TickLabelResult("0", true, 0.0);
            } else {
                tickLabel = createStandardTickLabel(i);
            }
        } else {
            newZeroTickFlag = false;
        }
    } else {
        newZeroTickFlag = false;
    }
    
    return new TickLabelResult(tickLabel, newZeroTickFlag, tickVal);
}

private int iBegCount(int i, double lowerBoundVal, double upperBoundVal) {
    return (int) Math.rint(switchedLog10(lowerBoundVal));
}

private int iEndCount(int i, double lowerBoundVal, double upperBoundVal) {
    return (int) Math.rint(switchedLog10(upperBoundVal));
}

private String createStandardTickLabel(int i) {
    if (this.log10TickLabelsFlag) {
        return (((i < 0) ? "-" : "") + "10^" + Math.abs(i));
    } else if (this.expTickLabelsFlag) {
        return (((i < 0) ? "-" : "") + "1e" + Math.abs(i));
    } else {
        NumberFormat format = getNumberFormatOverride();
        if (format != null) {
            return format.format(calculateTickValue(i));
        } else {
            return Long.toString((long) Math.rint(calculateTickValue(i)));
        }
    }
}

private double calculateTickValue(int i) {
    return (i >= 0) ? Math.pow(10, i) : -Math.pow(10, -i);
}

private boolean shouldExitMethod(double tickVal, double upperBoundVal) {
    return tickVal > upperBoundVal;
}

private Tick createNumberTick(TickInfo tickInfo, RectangleEdge edge) {
    TextAnchor anchor = null;
    TextAnchor rotationAnchor = null;
    double angle = 0.0;
    
    if (isVerticalTickLabels()) {
        if (edge == RectangleEdge.LEFT) {
            anchor = TextAnchor.BOTTOM_CENTER;
            rotationAnchor = TextAnchor.BOTTOM_CENTER;
            angle = -Math.PI / 2.0;
        } else {
            anchor = TextAnchor.BOTTOM_CENTER;
            rotationAnchor = TextAnchor.BOTTOM_CENTER;
            angle = Math.PI / 2.0;
        }
    } else {
        if (edge == RectangleEdge.LEFT) {
            anchor = TextAnchor.CENTER_RIGHT;
            rotationAnchor = TextAnchor.CENTER_RIGHT;
        } else {
            anchor = TextAnchor.CENTER_LEFT;
            rotationAnchor = TextAnchor.CENTER_LEFT;
        }
    }
    
    return new NumberTick(new Double(tickInfo.tickVal), tickInfo.tickLabel,
                         anchor, rotationAnchor, angle);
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

private static class TickLabelResult {
    final String label;
    final boolean zeroTickFlag;
    final double tickVal;
    
    TickLabelResult(String label, boolean zeroTickFlag, double tickVal) {
        this.label = label;
        this.zeroTickFlag = zeroTickFlag;
        this.tickVal = tickVal;
    }
}