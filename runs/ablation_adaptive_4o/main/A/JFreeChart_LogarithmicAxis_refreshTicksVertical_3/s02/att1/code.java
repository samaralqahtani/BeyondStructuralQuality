protected List<NumberTick> refreshTicksVertical(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    List<NumberTick> ticks = new ArrayList<>();
    double lowerBoundVal = adjustLowerBound(getRange().getLowerBound());
    double upperBoundVal = getRange().getUpperBound();
    int iBegCount = (int) Math.rint(switchedLog10(lowerBoundVal));
    int iEndCount = (int) Math.rint(switchedLog10(upperBoundVal));

    if (shouldDecrementBeginCount(iBegCount, upperBoundVal, lowerBoundVal)) {
        iBegCount--;
    }

    boolean zeroTickFlag = false;
    for (int i = iBegCount; i <= iEndCount; i++) {
        int jEndCount = (i == iEndCount) ? 1 : 10;

        for (int j = 0; j < jEndCount; j++) {
            double tickVal = calculateTickValue(i, j, zeroTickFlag);
            if (tickVal > upperBoundVal) {
                return ticks;
            }

            if (tickVal >= lowerBoundVal - SMALL_LOG_VALUE) {
                String tickLabel = generateTickLabel(i, j, tickVal, zeroTickFlag);
                zeroTickFlag = updateZeroTickFlag(i, j, tickVal, zeroTickFlag);

                TextAnchor[] anchors = determineTickAnchors(edge);
                ticks.add(new NumberTick(tickVal, tickLabel, anchors[0], anchors[1], anchors[2]));
            }
        }
    }
    return ticks;
}

private double adjustLowerBound(double lowerBoundVal) {
    return (this.smallLogFlag && lowerBoundVal < SMALL_LOG_VALUE) ? SMALL_LOG_VALUE : lowerBoundVal;
}

private boolean shouldDecrementBeginCount(int iBegCount, double upperBoundVal, double lowerBoundVal) {
    return iBegCount == (int) Math.rint(switchedLog10(upperBoundVal)) && iBegCount > 0
            && Math.pow(10, iBegCount) > lowerBoundVal;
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

private String generateTickLabel(int i, int j, double tickVal, boolean zeroTickFlag) {
    if (this.smallLogFlag) {
        return generateSmallLogTickLabel(i, j, tickVal);
    } else {
        return generateRegularTickLabel(i, j, tickVal, zeroTickFlag);
    }
}

private String generateSmallLogTickLabel(int i, int j, double tickVal) {
    if (j == 0) {
        if (this.log10TickLabelsFlag) {
            return "10^" + i;
        } else if (this.expTickLabelsFlag) {
            return "1e" + i;
        } else {
            return formatTickValue(tickVal, i);
        }
    }
    return "";
}

private String generateRegularTickLabel(int i, int j, double tickVal, boolean zeroTickFlag) {
    if (j == 0) {
        if (!zeroTickFlag && shouldGenerateZeroTick(i, tickVal)) {
            return "0";
        } else if (this.log10TickLabelsFlag) {
            return ((i < 0) ? "-" : "") + "10^" + Math.abs(i);
        } else if (this.expTickLabelsFlag) {
            return ((i < 0) ? "-" : "") + "1e" + Math.abs(i);
        } else {
            return formatTickValue(tickVal, i);
        }
    }
    return "";
}

private boolean shouldGenerateZeroTick(int i, double tickVal) {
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

private boolean updateZeroTickFlag(int i, int j, double tickVal, boolean zeroTickFlag) {
    if (j == 0 && !zeroTickFlag && shouldGenerateZeroTick(i, tickVal)) {
        return true;
    }
    return false;
}

private TextAnchor[] determineTickAnchors(RectangleEdge edge) {
    TextAnchor anchor, rotationAnchor;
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
    return new TextAnchor[]{anchor, rotationAnchor, angle};
}