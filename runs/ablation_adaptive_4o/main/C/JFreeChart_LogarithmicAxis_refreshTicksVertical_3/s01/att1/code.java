protected List refreshTicksVertical(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    List ticks = new java.util.ArrayList();

    double lowerBoundVal = adjustLowerBound(getRange().getLowerBound());
    double upperBoundVal = getRange().getUpperBound();

    int iBegCount = (int) Math.rint(switchedLog10(lowerBoundVal));
    int iEndCount = (int) Math.rint(switchedLog10(upperBoundVal));

    if (shouldDecrementBeginCount(iBegCount, iEndCount, lowerBoundVal)) {
        iBegCount--;
    }

    boolean zeroTickFlag = false;
    for (int i = iBegCount; i <= iEndCount; i++) {
        int jEndCount = (i == iEndCount) ? 1 : 10;

        for (int j = 0; j < jEndCount; j++) {
            double tickVal = calculateTickValue(i, j, zeroTickFlag);
            String tickLabel = generateTickLabel(i, j, tickVal, zeroTickFlag);

            if (tickVal > upperBoundVal) {
                return ticks;
            }

            if (tickVal >= lowerBoundVal - SMALL_LOG_VALUE) {
                ticks.add(createTick(tickVal, tickLabel, edge));
            }

            zeroTickFlag = updateZeroTickFlag(zeroTickFlag, tickVal);
        }
    }
    return ticks;
}

private double adjustLowerBound(double lowerBoundVal) {
    if (this.smallLogFlag && lowerBoundVal < SMALL_LOG_VALUE) {
        return SMALL_LOG_VALUE;
    }
    return lowerBoundVal;
}

private boolean shouldDecrementBeginCount(int iBegCount, int iEndCount, double lowerBoundVal) {
    return iBegCount == iEndCount && iBegCount > 0 && Math.pow(10, iBegCount) > lowerBoundVal;
}

private double calculateTickValue(int i, int j, boolean zeroTickFlag) {
    if (this.smallLogFlag) {
        return Math.pow(10, i) + (Math.pow(10, i) * j);
    }
    if (zeroTickFlag) {
        j--;
    }
    return (i >= 0) ? Math.pow(10, i) + (Math.pow(10, i) * j)
                    : -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
}

private String generateTickLabel(int i, int j, double tickVal, boolean zeroTickFlag) {
    if (this.smallLogFlag) {
        return generateSmallLogTickLabel(i, j, tickVal);
    }
    return generateRegularTickLabel(i, j, tickVal, zeroTickFlag);
}

private String generateSmallLogTickLabel(int i, int j, double tickVal) {
    if (j == 0) {
        if (this.log10TickLabelsFlag) {
            return "10^" + i;
        } else if (this.expTickLabelsFlag) {
            return "1e" + i;
        } else {
            return formatTickValue(i, tickVal);
        }
    }
    return "";
}

private String generateRegularTickLabel(int i, int j, double tickVal, boolean zeroTickFlag) {
    if (j == 0) {
        if (!zeroTickFlag && isZeroTick(i, tickVal)) {
            return "0";
        }
        if (this.log10TickLabelsFlag) {
            return ((i < 0) ? "-" : "") + "10^" + Math.abs(i);
        } else if (this.expTickLabelsFlag) {
            return ((i < 0) ? "-" : "") + "1e" + Math.abs(i);
        } else {
            return formatTickValue(i, tickVal);
        }
    }
    return "";
}

private boolean isZeroTick(int i, double tickVal) {
    return i > 0 && Math.abs(tickVal - 1.0) < 0.0001;
}

private String formatTickValue(int i, double tickVal) {
    NumberFormat format = getNumberFormatOverride();
    if (format != null) {
        return format.format(tickVal);
    }
    if (i >= 0) {
        return Long.toString((long) Math.rint(tickVal));
    }
    this.numberFormatterObj.setMaximumFractionDigits(-i);
    return this.numberFormatterObj.format(tickVal);
}

private boolean updateZeroTickFlag(boolean zeroTickFlag, double tickVal) {
    if (zeroTickFlag && tickVal == 0.0) {
        return false;
    }
    return zeroTickFlag;
}

private NumberTick createTick(double tickVal, String tickLabel, RectangleEdge edge) {
    TextAnchor anchor = determineAnchor(edge);
    TextAnchor rotationAnchor = anchor;
    double angle = determineAngle(edge);

    return new NumberTick(new Double(tickVal), tickLabel, anchor, rotationAnchor, angle);
}

private TextAnchor determineAnchor(RectangleEdge edge) {
    if (isVerticalTickLabels()) {
        return (edge == RectangleEdge.LEFT) ? TextAnchor.BOTTOM_CENTER : TextAnchor.BOTTOM_CENTER;
    }
    return (edge == RectangleEdge.LEFT) ? TextAnchor.CENTER_RIGHT : TextAnchor.CENTER_LEFT;
}

private double determineAngle(RectangleEdge edge) {
    if (isVerticalTickLabels()) {
        return (edge == RectangleEdge.LEFT) ? -Math.PI / 2.0 : Math.PI / 2.0;
    }
    return 0.0;
}