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
            String tickLabel = createTickLabel(i, j, tickVal, zeroTickFlag);

            if (tickVal > upperBoundVal) {
                return ticks;
            }

            if (tickVal >= lowerBoundVal - SMALL_LOG_VALUE) {
                ticks.add(createNumberTick(tickVal, tickLabel, edge));
            }

            zeroTickFlag = updateZeroTickFlag(zeroTickFlag, i, j, tickVal);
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
    } else {
        if (zeroTickFlag) {
            j--;
        }
        return (i >= 0) ? Math.pow(10, i) + (Math.pow(10, i) * j)
                : -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
    }
}

private String createTickLabel(int i, int j, double tickVal, boolean zeroTickFlag) {
    if (j == 0) {
        if (this.smallLogFlag) {
            return createSmallLogTickLabel(i, tickVal);
        } else {
            return createRegularTickLabel(i, tickVal, zeroTickFlag);
        }
    }
    return "";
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

private String createRegularTickLabel(int i, double tickVal, boolean zeroTickFlag) {
    if (!zeroTickFlag && isZeroTick(i, tickVal)) {
        return "0";
    } else if (this.log10TickLabelsFlag) {
        return ((i < 0) ? "-" : "") + "10^" + Math.abs(i);
    } else if (this.expTickLabelsFlag) {
        return ((i < 0) ? "-" : "") + "1e" + Math.abs(i);
    } else {
        return formatTickValue(tickVal, i);
    }
}

private boolean isZeroTick(int i, double tickVal) {
    return i > 0 && Math.abs(tickVal - 1.0) < 0.0001;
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

private boolean updateZeroTickFlag(boolean zeroTickFlag, int i, int j, double tickVal) {
    if (j == 0 && !zeroTickFlag && isZeroTick(i, tickVal)) {
        return true;
    }
    return false;
}

private NumberTick createNumberTick(double tickVal, String tickLabel, RectangleEdge edge) {
    TextAnchor anchor = determineAnchor(edge);
    TextAnchor rotationAnchor = anchor;
    double angle = determineAngle(edge);

    return new NumberTick(new Double(tickVal), tickLabel, anchor, rotationAnchor, angle);
}

private TextAnchor determineAnchor(RectangleEdge edge) {
    if (isVerticalTickLabels()) {
        return (edge == RectangleEdge.LEFT) ? TextAnchor.BOTTOM_CENTER : TextAnchor.BOTTOM_CENTER;
    } else {
        return (edge == RectangleEdge.LEFT) ? TextAnchor.CENTER_RIGHT : TextAnchor.CENTER_LEFT;
    }
}

private double determineAngle(RectangleEdge edge) {
    if (isVerticalTickLabels()) {
        return (edge == RectangleEdge.LEFT) ? -Math.PI / 2.0 : Math.PI / 2.0;
    }
    return 0.0;
}