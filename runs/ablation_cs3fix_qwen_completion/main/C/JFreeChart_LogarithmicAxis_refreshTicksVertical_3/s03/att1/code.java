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

    // Calculate log10 bounds and round to integers
    int iBegCount = (int) Math.rint(switchedLog10(lowerBoundVal));
    int iEndCount = (int) Math.rint(switchedLog10(upperBoundVal));

    // Adjust for single power of 10 case
    if (iBegCount == iEndCount && iBegCount > 0
            && Math.pow(10, iBegCount) > lowerBoundVal) {
        --iBegCount;
    }

    boolean zeroTickFlag = false;
    TextAnchor anchor = null;
    TextAnchor rotationAnchor = null;
    double angle = 0.0;
    
    // Pre-calculate text anchors
    if (isVerticalTickLabels()) {
        anchor = TextAnchor.BOTTOM_CENTER;
        rotationAnchor = TextAnchor.BOTTOM_CENTER;
        angle = (edge == RectangleEdge.LEFT) ? -Math.PI / 2.0 : Math.PI / 2.0;
    } else {
        anchor = (edge == RectangleEdge.LEFT) ? 
                  TextAnchor.CENTER_RIGHT : TextAnchor.CENTER_LEFT;
        rotationAnchor = anchor;
    }

    for (int i = iBegCount; i <= iEndCount; i++) {
        int jEndCount = (i == iEndCount) ? 1 : 10;

        for (int j = 0; j < jEndCount; j++) {
            double tickVal;
            String tickLabel = "";
            
            if (this.smallLogFlag) {
                tickVal = Math.pow(10, i) + (Math.pow(10, i) * j);
                if (j == 0) {
                    tickLabel = createSmallLogTickLabel(i);
                }
            } else {
                if (zeroTickFlag) {
                    --j;
                }
                
                tickVal = calculateNonSmallLogTickValue(i, j);
                
                if (j == 0) {
                    if (!zeroTickFlag) {
                        if (i > iBegCount && i < iEndCount
                                && Math.abs(tickVal - 1.0) < 0.0001) {
                            tickVal = 0.0;
                            zeroTickFlag = true;
                            tickLabel = "0";
                        } else {
                            tickLabel = createRegularTickLabel(i);
                        }
                    } else {
                        zeroTickFlag = false;
                    }
                }
            }

            if (tickVal > upperBoundVal) {
                return ticks;
            }

            if (tickVal >= lowerBoundVal - SMALL_LOG_VALUE) {
                ticks.add(new NumberTick(new Double(tickVal), tickLabel,
                        anchor, rotationAnchor, angle));
            }
        }
    }
    
    return ticks;
}

private String createSmallLogTickLabel(int i) {
    if (this.log10TickLabelsFlag) {
        return "10^" + i;
    } else if (this.expTickLabelsFlag) {
        return "1e" + i;
    } else if (i >= 0) {
        NumberFormat format = getNumberFormatOverride();
        if (format != null) {
            return format.format(Math.pow(10, i));
        } else {
            return Long.toString((long) Math.rint(Math.pow(10, i)));
        }
    } else {
        this.numberFormatterObj.setMaximumFractionDigits(-i);
        return this.numberFormatterObj.format(Math.pow(10, i));
    }
}

private double calculateNonSmallLogTickValue(int i, int j) {
    if (i >= 0) {
        return Math.pow(10, i) + (Math.pow(10, i) * j);
    } else {
        return -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
    }
}

private String createRegularTickLabel(int i) {
    if (this.log10TickLabelsFlag) {
        return (((i < 0) ? "-" : "") + "10^" + Math.abs(i));
    } else if (this.expTickLabelsFlag) {
        return (((i < 0) ? "-" : "") + "1e" + Math.abs(i));
    } else {
        double tickVal = (i >= 0) ? Math.pow(10, i) : -Math.pow(10, -i);
        NumberFormat format = getNumberFormatOverride();
        if (format != null) {
            return format.format(tickVal);
        } else {
            return Long.toString((long) Math.rint(tickVal));
        }
    }
}