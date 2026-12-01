protected List refreshTicksVertical(Graphics2D g2,
                                    Rectangle2D dataArea,
                                    RectangleEdge edge)
{
    List ticks = new java.util.ArrayList();
    
    // Get bounds and adjust for small log values
    double lowerBoundVal = getRange().getLowerBound();
    double upperBoundVal = getRange().getUpperBound();
    
    if (this.smallLogFlag && lowerBoundVal < SMALL_LOG_VALUE) {
        lowerBoundVal = SMALL_LOG_VALUE;
    }

    // Calculate tick ranges
    int iBegCount = (int) Math.rint(switchedLog10(lowerBoundVal));
    int iEndCount = (int) Math.rint(switchedLog10(upperBoundVal));

    // Adjust for single power of 10 case
    if (iBegCount == iEndCount && iBegCount > 0
            && Math.pow(10, iBegCount) > lowerBoundVal) {
        --iBegCount;
    }

    boolean zeroTickFlag = false;
    
    // Generate ticks
    for (int i = iBegCount; i <= iEndCount; i++) {
        int jEndCount = (i == iEndCount) ? 1 : 10;
        
        for (int j = 0; j < jEndCount; j++) {
            TickGenerationResult result = generateTickValueAndLabel(
                i, j, lowerBoundVal, upperBoundVal, zeroTickFlag);
            
            if (result.tickVal > upperBoundVal) {
                return ticks;
            }
            
            zeroTickFlag = result.zeroTickFlag;
            
            if (result.tickVal >= lowerBoundVal - SMALL_LOG_VALUE) {
                addTickToList(ticks, result.tickVal, result.tickLabel, edge);
            }
        }
    }
    
    return ticks;
}

private TickGenerationResult generateTickValueAndLabel(int i, int j, 
                                                      double lowerBoundVal, 
                                                      double upperBoundVal, 
                                                      boolean zeroTickFlag) {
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
            if (!zeroTickFlag && i > iBegCount && i < iEndCount 
                    && Math.abs(tickVal - 1.0) < 0.0001) {
                tickVal = 0.0;
                newZeroTickFlag = true;
                tickLabel = "0";
            } else if (zeroTickFlag) {
                tickLabel = "";
                newZeroTickFlag = false;
            } else {
                tickLabel = createRegularTickLabel(i, tickVal);
            }
        } else {
            tickLabel = "";
            newZeroTickFlag = false;
        }
    }
    
    return new TickGenerationResult(tickVal, tickLabel, newZeroTickFlag);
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
    } else if (this.smallLogFlag && i < 0) {
        this.numberFormatterObj.setMaximumFractionDigits(-i);
        return this.numberFormatterObj.format(tickVal);
    } else {
        return Long.toString((long) Math.rint(tickVal));
    }
}

private void addTickToList(List ticks, double tickVal, String tickLabel, 
                          RectangleEdge edge) {
    TextAnchor anchor;
    TextAnchor rotationAnchor;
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
    
    ticks.add(new NumberTick(new Double(tickVal), tickLabel, 
                            anchor, rotationAnchor, angle));
}

private static class TickGenerationResult {
    final double tickVal;
    final String tickLabel;
    final boolean zeroTickFlag;
    
    TickGenerationResult(double tickVal, String tickLabel, boolean zeroTickFlag) {
        this.tickVal = tickVal;
        this.tickLabel = tickLabel;
        this.zeroTickFlag = zeroTickFlag;
    }
}