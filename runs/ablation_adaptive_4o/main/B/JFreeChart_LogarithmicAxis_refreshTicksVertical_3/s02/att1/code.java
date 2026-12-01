protected List refreshTicksVertical(Graphics2D g2, Rectangle2D dataArea, RectangleEdge edge) {
    List ticks = new java.util.ArrayList();
    double lowerBoundVal = adjustLowerBound(getRange().getLowerBound());
    double upperBoundVal = getRange().getUpperBound();

    int iBegCount = (int) Math.rint(switchedLog10(lowerBoundVal));
    int iEndCount = (int) Math.rint(switchedLog10(upperBoundVal));
    iBegCount = adjustSinglePowerTick(iBegCount, iEndCount, lowerBoundVal);

    for (int i = iBegCount; i <= iEndCount; i++) {
        int jEndCount = (i == iEndCount) ? 1 : 10;

        for (int j = 0; j < jEndCount; j++) {
            double tickVal = calculateTickValue(i, j);
            String tickLabel = generateTickLabel(i, j, tickVal);

            if (tickVal > upperBoundVal) {
                return ticks;
            }

            if (tickVal >= lowerBoundVal - SMALL_LOG_VALUE) {
                ticks.add(createTick(tickVal, tickLabel, edge));
            }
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

private int adjustSinglePowerTick(int iBegCount, int iEndCount, double lowerBoundVal) {
    if (iBegCount == iEndCount && iBegCount > 0 && Math.pow(10, iBegCount) > lowerBoundVal) {
        return iBegCount - 1;
    }
    return iBegCount;
}

private double calculateTickValue(int i, int j) {
    if (this.smallLogFlag) {
        return Math.pow(10, i) + (Math.pow(10, i) * j);
    } else {
        return (i >= 0) ? Math.pow(10, i) + (Math.pow(10, i) * j)
                        : -(Math.pow(10, -i) - (Math.pow(10, -i - 1) * j));
    }
}

private String generateTickLabel(int i, int j, double tickVal) {
    if (j != 0) {
        return ""; // No label for non-primary ticks
    }

    if (this.smallLogFlag) {
        return createSmallLogTickLabel(i, tickVal);
    } else {
        return createStandardTickLabel(i, tickVal);
    }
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

private String createStandardTickLabel(int i, double tickVal) {
    if (this.log10TickLabelsFlag) {
        return ((i < 0) ? "-" : "") + "10^" + Math.abs(i);
    } else if (this.expTickLabelsFlag) {
        return ((i < 0) ? "-" : "") + "1e" + Math.abs(i);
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

private NumberTick createTick(double tickVal, String tickLabel, RectangleEdge edge) {
    TextAnchor anchor;
    TextAnchor rotationAnchor;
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

    return new NumberTick(tickVal, tickLabel, anchor, rotationAnchor, angle);
}